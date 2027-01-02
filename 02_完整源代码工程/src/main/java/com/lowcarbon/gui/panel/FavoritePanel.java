package com.lowcarbon.gui.panel;

import com.lowcarbon.entity.Category;
import com.lowcarbon.entity.Item;
import com.lowcarbon.entity.TradeType;
import com.lowcarbon.entity.User;
import com.lowcarbon.exception.BusinessException;
import com.lowcarbon.gui.MainFrame;
import com.lowcarbon.service.FavoriteService;
import com.lowcarbon.service.ItemService;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * "我的收藏"面板（S-05 收藏物品）。
 * <p>
 * 表格展示当前用户收藏的全部物品（含已下架 / 已成交物品），
 * 支持刷新、取消收藏、查看详情。
 *
 * @author lowcarbon-team
 * @since 2027-01-01
 */
public class FavoritePanel extends JPanel {

    private static final Logger LOGGER = Logger.getLogger(FavoritePanel.class.getName());

    /** 表格列名。 */
    private static final String[] COLUMNS = {
            "ID", "名称", "分类", "价格(元)", "交易类型", "状态", "标签", "发布时间"
    };

    private boolean busy;
    private int refreshVersion;
    private final MainFrame mainFrame;
    private final FavoriteService favoriteService;
    private final ItemService itemService;

    private final JTable itemTable;
    private final DefaultTableModel tableModel;
    private final JLabel countLabel;
    private final JButton refreshButton;
    private final JButton removeButton;
    private final JButton detailButton;

    /** 当前表格数据对应的物品列表（行索引与表格行一致）。 */
    private List<Item> currentItems = new ArrayList<>();

    /** 当前分类缓存（categoryId → 分类名称）。 */
    private Map<Long, String> categoryNames = new HashMap<>();

    /**
     * 构造"我的收藏"面板。
     *
     * @param mainFrame 主窗口引用
     */
    public FavoritePanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.favoriteService = new FavoriteService();
        this.itemService = new ItemService();

        setLayout(new BorderLayout(5, 5));


        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        itemTable = new com.lowcarbon.gui.ui.CampusTable(tableModel);
        itemTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        itemTable.setRowHeight(44);
        itemTable.getColumnModel().getColumn(0).setPreferredWidth(40);
        itemTable.getColumnModel().getColumn(1).setPreferredWidth(140);
        add(new JScrollPane(itemTable), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        refreshButton = new JButton("刷新");
        removeButton = new JButton("取消收藏");
        detailButton = new JButton("查看详情");
        countLabel = new JLabel("共 0 条");
        bottomPanel.add(refreshButton);
        bottomPanel.add(removeButton);
        bottomPanel.add(detailButton);
        bottomPanel.add(countLabel);
        add(bottomPanel, BorderLayout.SOUTH);

        itemTable.getSelectionModel().addListSelectionListener(e -> updateSelectionActions());
        updateSelectionActions();
        refreshButton.addActionListener(e -> refresh());
        removeButton.addActionListener(e -> removeSelected());
        detailButton.addActionListener(e -> showSelectedDetail());
        itemTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showSelectedDetail();
                }
            }
        });
    }

    // ==================== 刷新 ====================

    /**
     * 刷新收藏列表。供外部（MainFrame 导航到此面板时）调用。
     */
    public void refresh() {
        User currentUser = mainFrame.getCurrentUser();
        if (currentUser == null) {
            return;
        }
        final Long userId = currentUser.getUserId();
        final int version = ++refreshVersion;
        busy = true;
        updateSelectionActions();
        countLabel.setText("正在加载…");
        refreshButton.setEnabled(false);
        new SwingWorker<FavoritesData, Void>() {
            @Override
            protected FavoritesData doInBackground() {
                List<Item> items = favoriteService.listFavorites(userId);
                Map<Long, String> names = new HashMap<>();
                for (Category c : itemService.listAllCategories()) {
                    names.put(c.getCategoryId(), c.getName());
                }
                return new FavoritesData(items, names);
            }

            @Override
            protected void done() {
                if (version != refreshVersion || mainFrame.getCurrentUser() != currentUser) return;
                busy = false;
                refreshButton.setEnabled(true);
                try {
                    FavoritesData data = get();
                    categoryNames = data.categoryNames;
                    fillTable(data.items);
                } catch (Exception e) {
                    handleException("查询收藏列表失败", e);
                }
            }
        }.execute();
    }

    private void fillTable(List<Item> items) {
        currentItems = items;
        tableModel.setRowCount(0);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        for (Item item : items) {
            tableModel.addRow(new Object[]{
                    item.getItemId(),
                    item.getName(),
                    categoryNames.getOrDefault(item.getCategoryId(), "未知"),
                    String.format("%.2f", item.getPrice()),
                    tradeTypeLabel(item.getTradeType()),
                    item.getStatus().getLabel(),
                    item.getTagsStr() == null ? "" : item.getTagsStr(),
                    sdf.format(new Date(item.getPublishTime()))
            });
        }
        countLabel.setText("共 " + items.size() + " 条");
        updateSelectionActions();
    }

    // ==================== 操作 ====================

    private void removeSelected() {
        int row = itemTable.getSelectedRow();
        if (row < 0 || row >= currentItems.size()) {
            JOptionPane.showMessageDialog(this, "请先选择一条收藏记录",
                    "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        User currentUser = mainFrame.getCurrentUser();
        if (currentUser == null) {
            return;
        }
        final Item item = currentItems.get(row);
        final Long userId = currentUser.getUserId();
        int confirm = JOptionPane.showConfirmDialog(this,
                "确定取消收藏「" + item.getName() + "」吗？",
                "取消收藏", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        removeButton.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                favoriteService.removeFavorite(userId, item.getItemId());
                return null;
            }

            @Override
            protected void done() {
                removeButton.setEnabled(true);
                try {
                    get();
                    JOptionPane.showMessageDialog(FavoritePanel.this, "已取消收藏",
                            "成功", JOptionPane.INFORMATION_MESSAGE);
                    refresh();
                } catch (Exception e) {
                    handleException("取消收藏失败", e);
                }
            }
        }.execute();
    }

    private void showSelectedDetail() {
        int row = itemTable.getSelectedRow();
        if (row < 0 || row >= currentItems.size()) {
            JOptionPane.showMessageDialog(this, "请先选择一条收藏记录",
                    "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Item item = currentItems.get(row);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        JTextArea area = new JTextArea(12, 42);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setText(
                "物品编号：" + item.getItemId() + "\n"
                + "名　　称：" + item.getName() + "\n"
                + "分　　类：" + categoryNames.getOrDefault(item.getCategoryId(), "未知") + "\n"
                + "价　　格：" + String.format("%.2f", item.getPrice()) + " 元\n"
                + "交易类型：" + tradeTypeLabel(item.getTradeType()) + "\n"
                + "状　　态：" + item.getStatus().getLabel() + "\n"
                + "标　　签：" + (item.getTagsStr() == null ? "无" : item.getTagsStr()) + "\n"
                + "发布时间：" + sdf.format(new Date(item.getPublishTime())) + "\n"
                + "------------------------------\n"
                + "详细描述：\n" + (item.getDescription() == null ? "（无）" : item.getDescription()));
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
                "物品详情 - " + item.getName(), JOptionPane.INFORMATION_MESSAGE);
    }

    // ==================== 辅助 ====================

    private void updateSelectionActions() {
        int row = itemTable.getSelectedRow();
        boolean selected = !busy && row >= 0 && row < currentItems.size();
        detailButton.setEnabled(selected);
        removeButton.setEnabled(selected);
    }

    private void handleException(String title, Exception e) {
        Throwable cause = e.getCause() != null ? e.getCause() : e;
        if (cause instanceof BusinessException) {
            JOptionPane.showMessageDialog(this, cause.getMessage(),
                    title, JOptionPane.WARNING_MESSAGE);
        } else {
            LOGGER.log(Level.SEVERE, title, e);
            JOptionPane.showMessageDialog(this, "系统异常，请稍后再试",
                    "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String tradeTypeLabel(TradeType type) {
        if (type == null) {
            return "未知";
        }
        return switch (type) {
            case SELL   -> "出售";
            case DONATE -> "捐赠";
            case BORROW -> "借用";
        };
    }

    /** 一次刷新的结果（收藏物品 + 分类名称缓存）。 */
    private static final class FavoritesData {
        final List<Item> items;
        final Map<Long, String> categoryNames;

        FavoritesData(List<Item> items, Map<Long, String> categoryNames) {
            this.items = items;
            this.categoryNames = categoryNames;
        }
    }
}
