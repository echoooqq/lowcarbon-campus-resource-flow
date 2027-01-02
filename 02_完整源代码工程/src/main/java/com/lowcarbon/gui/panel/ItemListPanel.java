package com.lowcarbon.gui.panel;

import com.lowcarbon.entity.*;
import com.lowcarbon.gui.MainFrame;
import com.lowcarbon.gui.ui.*;
import com.lowcarbon.service.*;
import com.lowcarbon.util.Validator;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 物品卡片大厅，支持组合筛选、排序、分页、收藏及流转入口。
 * 数据库和图片读取均在后台完成，版本号和登录会话阻止过期请求覆盖新页面。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class ItemListPanel extends JPanel {
    private static final Logger LOGGER = Logger.getLogger(ItemListPanel.class.getName());
    private static final int PAGE_SIZE = 6;
    private final MainFrame mainFrame;
    private final ItemService itemService = new ItemService();
    private final UserService userService = new UserService();
    private final FavoriteService favoriteService = new FavoriteService();
    private final ImageStorageService imageService = new ImageStorageService();
    private final JTextField keywordField = new HintTextField("搜索物品名称、描述或标签…", 20);
    private final JTextField minPriceField = new HintTextField("最低", 3);
    private final JTextField maxPriceField = new HintTextField("最高", 3);
    private final JComboBox<String> tradeCombo = new JComboBox<>(new String[]{"全部交易", "出售", "捐赠", "借用"});
    private final JComboBox<String> sortCombo = new JComboBox<>(new String[]{"最新发布", "价格从低到高", "价格从高到低"});
    private final JButton searchButton = CampusTheme.primary(new JButton("搜索"));
    private final JButton resetButton = new JButton("重置");
    private final JLabel countLabel = new JLabel("正在查找好物…");
    private final JPanel categoryChips = transparent(new FlowLayout(FlowLayout.LEFT, 4, 0));
    private final ItemCardGrid cardGrid = new ItemCardGrid();
    private final JPanel body = transparent(new CardLayout());
    private final JPanel statePanel = transparent(new GridBagLayout());
    private final JPanel pager = transparent(new FlowLayout(FlowLayout.RIGHT, 5, 0));
    private final JScrollPane scroll = new JScrollPane(cardGrid);
    private final List<JButton> categoryButtons = new ArrayList<>();
    private List<Item> currentItems = List.of();
    private Map<Long, User> publishers = Map.of();
    private Map<Long, String> categoryNames = Map.of();
    private Set<Long> favorites = new HashSet<>();
    private Long selectedCategory;
    private int pageIndex;
    private int searchVersion;
    private int categoryVersion;
    private boolean busy;
    private boolean updatingFilters;

    /** 创建大厅。 @param mainFrame 主窗口 */
    public ItemListPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(20, 28, 18, 28));
        JPanel top = transparent(new BorderLayout(0, 16));
        JPanel heading = CampusTheme.heading("发现校园好物", "让用不到的，遇见刚好需要的。");
        heading.setPreferredSize(new Dimension(500, 60));
        JPanel titleRow = transparent(new BorderLayout());
        titleRow.add(heading, BorderLayout.CENTER);
        JButton publish = CampusTheme.primary(new JButton("发布闲置"));
        publish.setIcon(new CampusIcon(CampusIcon.Kind.PLUS, 17, Color.WHITE));
        publish.setPreferredSize(new Dimension(128, 42));
        publish.addActionListener(e -> mainFrame.showItemPublish());
        JPanel publishWrap = transparent(new FlowLayout(FlowLayout.RIGHT, 0, 9));
        publishWrap.add(publish);
        titleRow.add(publishWrap, BorderLayout.EAST);
        top.add(titleRow, BorderLayout.NORTH);
        top.add(buildFilters(), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(28);
        scroll.getViewport().setBackground(CampusTheme.BACKGROUND);
        scroll.setOpaque(false);
        body.add(scroll, "cards");
        body.add(statePanel, "state");
        add(body, BorderLayout.CENTER);
        JPanel footer = transparent(new BorderLayout());
        footer.setPreferredSize(new Dimension(500, 34));
        countLabel.setFont(CampusTheme.font(Font.PLAIN, 12));
        countLabel.setForeground(CampusTheme.MUTED);
        footer.add(countLabel, BorderLayout.CENTER);
        footer.add(pager, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        searchButton.addActionListener(e -> doSearch());
        resetButton.addActionListener(e -> doReset());
        for (JTextField field : new JTextField[]{keywordField, minPriceField, maxPriceField}) {
            field.addActionListener(e -> doSearch());
        }
        tradeCombo.addActionListener(e -> { if (!updatingFilters) doSearch(); });
        sortCombo.addActionListener(e -> { if (!updatingFilters) doSearch(); });
        loadCategories();
        showState("正在查找好物…", "正在加载校园里的闲置物品", null);
    }

    private JPanel buildFilters() {
        JPanel panel = new RoundedPanel(12);
        panel.setLayout(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));
        JPanel first = transparent(new BorderLayout(10, 0));
        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchButton.setIcon(new CampusIcon(CampusIcon.Kind.SEARCH, 16, Color.WHITE));
        resetButton.setIcon(new CampusIcon(CampusIcon.Kind.RESET, 16, CampusTheme.MUTED));
        searchButton.setPreferredSize(new Dimension(82, 38));
        resetButton.setPreferredSize(new Dimension(82, 38));
        resetButton.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        actions.add(searchButton);
        actions.add(resetButton);
        keywordField.setPreferredSize(new Dimension(200, 38));
        first.add(keywordField, BorderLayout.CENTER);
        first.add(actions, BorderLayout.EAST);
        panel.add(first, BorderLayout.NORTH);
        JPanel second = transparent(new WrapLayout(8));
        categoryChips.setName("category-chips");
        second.add(categoryChips);
        JPanel price = transparent(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JLabel label = new JLabel("价格 ¥");
        label.setForeground(CampusTheme.MUTED);
        price.add(label);
        minPriceField.setPreferredSize(new Dimension(62, 32));
        maxPriceField.setPreferredSize(new Dimension(62, 32));
        minPriceField.setToolTipText("最低价格，留空不限；回车应用筛选");
        maxPriceField.setToolTipText("最高价格，留空不限；回车应用筛选");
        price.add(minPriceField);
        price.add(new JLabel("—"));
        price.add(maxPriceField);
        second.add(price);
        tradeCombo.setPreferredSize(new Dimension(106, 32));
        sortCombo.setPreferredSize(new Dimension(144, 32));
        tradeCombo.setToolTipText("按交易类型筛选");
        sortCombo.setToolTipText("排序方式");
        second.add(tradeCombo);
        second.add(sortCombo);
        second.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { panel.revalidate(); }
        });
        panel.add(second, BorderLayout.CENTER);
        return panel;
    }

    /** 按当前条件刷新物品。 */
    public void refresh() { doSearch(); }

    /** 管理员维护分类后重新加载分类按钮。 */
    public void refreshCategories() { loadCategories(); }

    private void loadCategories() {
        int version = ++categoryVersion;
        new SwingWorker<List<Category>, Void>() {
            @Override protected List<Category> doInBackground() { return itemService.listAllCategories(); }
            @Override protected void done() {
                if (version != categoryVersion) return;
                try {
                    List<Category> categories = get();
                    categoryChips.removeAll();
                    categoryButtons.clear();
                    addCategory(null, "全部");
                    boolean found = selectedCategory == null;
                    for (Category c : categories) {
                        addCategory(c.getCategoryId(), c.getName());
                        found |= Objects.equals(selectedCategory, c.getCategoryId());
                    }
                    if (!found) { selectedCategory = null; doSearch(); }
                    updateCategorySelection();
                    categoryChips.revalidate();
                    categoryChips.repaint();
                } catch (Exception e) { LOGGER.log(Level.WARNING, "加载分类失败", e); }
            }
        }.execute();
    }

    private void addCategory(Long id, String name) {
        JButton button = new JButton(name);
        button.putClientProperty("campus.chip", true);
        button.putClientProperty("category.id", id);
        button.setFont(CampusTheme.font(Font.PLAIN, 12));
        button.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
        button.addActionListener(e -> { selectedCategory = id; updateCategorySelection(); doSearch(); });
        categoryButtons.add(button);
        categoryChips.add(button);
    }

    private void updateCategorySelection() {
        for (JButton button : categoryButtons) {
            boolean selected = Objects.equals(selectedCategory, button.getClientProperty("category.id"));
            button.putClientProperty("campus.selected", selected);
            button.getAccessibleContext().setAccessibleDescription(selected ? "已选择" : "未选择");
            button.repaint();
        }
    }

    private void doSearch() {
        User session = mainFrame.getCurrentUser();
        if (session == null) return;
        Double min = parsePrice(minPriceField.getText().trim(), "最低价格");
        Double max = parsePrice(maxPriceField.getText().trim(), "最高价格");
        if (min == null || max == null) return;
        if (min >= 0 && max >= 0 && min > max) { warn("最低价格不能大于最高价格"); return; }
        String keyword = keywordField.getText().trim();
        if (Validator.containsDangerousChars(keyword)) { warn("关键词包含非法字符"); return; }
        Long category = selectedCategory;
        int trade = tradeCombo.getSelectedIndex();
        int sort = sortCombo.getSelectedIndex();
        int version = ++searchVersion;
        setBusy(true);
        new SwingWorker<SearchData, Void>() {
            @Override protected SearchData doInBackground() {
                List<Item> items = new ArrayList<>(itemService.searchOnSale(
                        keyword.isEmpty() ? null : keyword, category, min, max));
                TradeType type = switch (trade) {
                    case 1 -> TradeType.SELL; case 2 -> TradeType.DONATE; case 3 -> TradeType.BORROW;
                    default -> null;
                };
                if (type != null) items.removeIf(i -> i.getTradeType() != type);
                Comparator<Item> comparator = Comparator.comparingLong(Item::getPublishTime).reversed()
                        .thenComparing(Item::getItemId, Comparator.reverseOrder());
                if (sort == 1) comparator = Comparator.comparingDouble(Item::getPrice).thenComparing(comparator);
                if (sort == 2) comparator = Comparator.comparingDouble(Item::getPrice).reversed()
                        .thenComparing(comparator);
                items.sort(comparator);
                Map<Long, User> users = new HashMap<>();
                Map<Long, String> names = new HashMap<>();
                for (Category c : itemService.listAllCategories()) names.put(c.getCategoryId(), c.getName());
                Set<Long> saved = new HashSet<>();
                for (Item item : favoriteService.listFavorites(session.getUserId())) saved.add(item.getItemId());
                // 仅准备当前六张卡片的发布者与缩略图，避免大量解码占用内存。
                List<ItemViewData> entries = preparePage(items, 0, users, names, saved);
                return new SearchData(items, users, names, saved, entries);
            }
            @Override protected void done() {
                if (!isCurrent(version, session)) return;
                try {
                    SearchData data = get();
                    currentItems = data.items();
                    publishers = data.users();
                    categoryNames = data.categories();
                    favorites = data.saved();
                    pageIndex = 0;
                    displayPage(data.entries());
                } catch (Exception e) { searchFailed(e); }
                finally { busy = false; searchButton.setEnabled(true); }
            }
        }.execute();
    }

    private List<ItemViewData> preparePage(List<Item> items, int page, Map<Long, User> users,
            Map<Long, String> names, Set<Long> saved) {
        List<ItemViewData> result = new ArrayList<>();
        int end = Math.min(items.size(), (page + 1) * PAGE_SIZE);
        for (int i = page * PAGE_SIZE; i < end; i++) {
            Item item = items.get(i);
            User publisher = users.computeIfAbsent(item.getPublisherId(), userService::findById);
            result.add(new ItemViewData(item, publisher, names.getOrDefault(item.getCategoryId(), "其他"),
                    readPhoto(item), saved.contains(item.getItemId())));
        }
        return result;
    }

    private BufferedImage readPhoto(Item item) {
        try {
            File file = imageService.resolveImageFile(imageService.findByItemId(item.getItemId()));
            if (file == null) return null;
            try (ImageInputStream input = ImageIO.createImageInputStream(file)) {
                if (input == null) return null;
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) return null;
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input);
                    long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                    if (pixels > ImageStorageService.MAX_PIXELS) return null;
                    var parameters = reader.getDefaultReadParam();
                    int sample = Math.max(1, Math.max(reader.getWidth(0), reader.getHeight(0)) / 800);
                    parameters.setSourceSubsampling(sample, sample, 0, 0);
                    return reader.read(0, parameters);
                } finally { reader.dispose(); }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "读取物品照片失败，物品 " + item.getItemId(), e);
            return null;
        }
    }

    private void loadPage(int page) {
        User session = mainFrame.getCurrentUser();
        if (session == null || busy || page < 0 || page * PAGE_SIZE >= currentItems.size()) return;
        int version = ++searchVersion;
        List<Item> items = currentItems;
        Map<Long, User> users = new HashMap<>(publishers);
        Map<Long, String> names = categoryNames;
        Set<Long> saved = new HashSet<>(favorites);
        setBusy(true);
        new SwingWorker<List<ItemViewData>, Void>() {
            @Override protected List<ItemViewData> doInBackground() {
                return preparePage(items, page, users, names, saved);
            }
            @Override protected void done() {
                if (!isCurrent(version, session)) return;
                try {
                    List<ItemViewData> entries = get();
                    pageIndex = page;
                    publishers = users;
                    displayPage(entries);
                } catch (Exception e) { searchFailed(e); }
                finally { busy = false; searchButton.setEnabled(true); }
            }
        }.execute();
    }

    private void displayPage(List<ItemViewData> entries) {
        cardGrid.removeAll();
        for (ItemViewData entry : entries) cardGrid.add(new ItemCard(entry, this::showDetail, this::toggleFavorite));
        cardGrid.revalidate();
        cardGrid.repaint();
        if (currentItems.isEmpty()) showState("暂时没有找到好物", "换个关键词，或重置筛选再看看。", "重置筛选");
        else ((CardLayout) body.getLayout()).show(body, "cards");
        scroll.getVerticalScrollBar().setValue(0);
        countLabel.setText("共 " + currentItems.size() + " 件好物 · 每页 " + PAGE_SIZE + " 件");
        rebuildPager();
    }

    private void rebuildPager() {
        pager.removeAll();
        int pages = Math.max(1, (currentItems.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        pageButton("‹", pageIndex - 1, pageIndex > 0, false);
        int start = Math.max(0, Math.min(pageIndex - 2, pages - 5));
        for (int i = start; i < Math.min(pages, start + 5); i++) pageButton("" + (i + 1), i, true, i == pageIndex);
        pageButton("›", pageIndex + 1, pageIndex < pages - 1, false);
        JLabel total = new JLabel("共 " + pages + " 页");
        total.setFont(CampusTheme.font(Font.PLAIN, 12));
        total.setForeground(CampusTheme.MUTED);
        pager.add(total);
        pager.revalidate();
        pager.repaint();
    }

    private void pageButton(String text, int page, boolean enabled, boolean selected) {
        JButton button = new JButton(text);
        button.setName("page-" + (page + 1));
        button.setPreferredSize(new Dimension(32, 32));
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setEnabled(enabled);
        button.setToolTipText("第 " + (page + 1) + " 页");
        if (selected) CampusTheme.primary(button);
        button.addActionListener(e -> loadPage(page));
        pager.add(button);
    }

    private void toggleFavorite(ItemViewData entry) {
        User session = mainFrame.getCurrentUser();
        if (session == null || busy) return;
        int version = searchVersion;
        boolean value = !entry.favorited();
        busy = true;
        setCardsEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                if (value) favoriteService.addFavorite(session.getUserId(), entry.item().getItemId());
                else favoriteService.removeFavorite(session.getUserId(), entry.item().getItemId());
                return null;
            }
            @Override protected void done() {
                if (mainFrame.getCurrentUser() != session) return;
                try {
                    get();
                    if (version != searchVersion) { doSearch(); return; }
                    if (value) favorites.add(entry.item().getItemId()); else favorites.remove(entry.item().getItemId());
                    for (Component component : cardGrid.getComponents()) {
                        ItemCard card = (ItemCard) component;
                        if (card.getEntry().item().getItemId().equals(entry.item().getItemId())) {
                            card.updateFavorite(value);
                        }
                    }
                } catch (Exception e) { if (version == searchVersion) report("更新收藏失败", e); }
                finally { if (version == searchVersion) { busy = false; setCardsEnabled(true); } }
            }
        }.execute();
    }

    private void showDetail(ItemViewData entry) {
        if (busy || mainFrame.getCurrentUser() == null) return;
        Item item = entry.item();
        JDialog dialog = new JDialog(mainFrame, "物品详情", true);
        dialog.setName("item-detail-" + item.getItemId());
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        JPanel photo = new RoundedPanel(12);
        photo.setLayout(new BorderLayout());
        photo.add(new ItemPhoto(entry.image()), BorderLayout.CENTER);
        photo.setPreferredSize(new Dimension(520, 220));
        content.add(photo, BorderLayout.NORTH);
        JPanel info = transparent(new BorderLayout(0, 10));
        JLabel title = new JLabel(item.getName());
        title.setFont(CampusTheme.font(Font.BOLD, 22));
        title.setToolTipText(item.getName());
        info.add(title, BorderLayout.NORTH);
        JTextArea description = new JTextArea();
        description.setEditable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setText("价格：" + (item.getTradeType() == TradeType.DONATE ? "免费赠送" : "¥" + item.getPrice())
                + "    分类：" + entry.category() + "    方式：" + tradeLabel(item.getTradeType())
                + "\n发布者：" + (entry.publisher() == null ? "校园用户" : entry.publisher().getUsername()
                + "    信用 " + entry.publisher().getCreditScore())
                + "\n发布时间：" + new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(item.getPublishTime()))
                + "\n标签：" + Objects.toString(item.getTagsStr(), "无")
                + "\n\n" + Objects.toString(item.getDescription(), "发布者暂未填写描述"));
        description.setCaretPosition(0);
        info.add(new JScrollPane(description), BorderLayout.CENTER);
        content.add(info, BorderLayout.CENTER);
        JPanel actions = transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton close = new JButton("返回大厅");
        close.addActionListener(e -> dialog.dispose());
        JButton initiate = CampusTheme.primary(new JButton("发起流转意向"));
        initiate.setName("detail-initiate");
        boolean own = item.getPublisherId().equals(mainFrame.getCurrentUser().getUserId());
        initiate.setEnabled(!own);
        if (own) initiate.setToolTipText("这是你发布的物品，可在“我的物品”中管理");
        initiate.addActionListener(e -> { dialog.dispose(); mainFrame.initiateTransaction(item); });
        JButton viewPhoto = new JButton("查看完整图片");
        viewPhoto.setEnabled(entry.image() != null);
        viewPhoto.addActionListener(e -> showPhoto(dialog, entry));
        actions.add(viewPhoto);
        actions.add(close);
        actions.add(initiate);
        content.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.setSize(600, 660);
        dialog.setLocationRelativeTo(mainFrame);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setVisible(true);
    }

    private void showPhoto(JDialog parent, ItemViewData entry) {
        BufferedImage image = entry.image();
        if (image == null) return;
        double scale = Math.min(1, Math.min(700.0 / image.getWidth(), 470.0 / image.getHeight()));
        Image scaled = image.getScaledInstance((int) (image.getWidth() * scale),
                (int) (image.getHeight() * scale), Image.SCALE_SMOOTH);
        JOptionPane.showMessageDialog(parent, new JLabel(new ImageIcon(scaled)),
                "物品图片", JOptionPane.PLAIN_MESSAGE);
    }

    private void doReset() {
        updatingFilters = true;
        keywordField.setText("");
        minPriceField.setText("");
        maxPriceField.setText("");
        selectedCategory = null;
        tradeCombo.setSelectedIndex(0);
        sortCombo.setSelectedIndex(0);
        updatingFilters = false;
        updateCategorySelection();
        doSearch();
    }

    private void setBusy(boolean value) {
        busy = value;
        searchButton.setEnabled(!value);
        setCardsEnabled(!value);
        for (Component c : pager.getComponents()) c.setEnabled(!value);
        if (value) {
            countLabel.setText("正在查找好物…");
            showState("正在查找好物…", "稍等一下，好物马上呈现", null);
        }
    }

    private void setCardsEnabled(boolean value) {
        for (Component component : cardGrid.getComponents()) ((ItemCard) component).setInteractive(value);
    }

    private boolean isCurrent(int version, User session) {
        return version == searchVersion && mainFrame.getCurrentUser() == session;
    }

    private void showState(String title, String hint, String action) {
        statePanel.removeAll();
        JPanel stack = transparent(new GridLayout(0, 1, 0, 12));
        JLabel icon = new JLabel(new CampusIcon(CampusIcon.Kind.BOX, 38, CampusTheme.GREEN));
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        stack.add(icon);
        JLabel label = new JLabel(title, SwingConstants.CENTER);
        label.setFont(CampusTheme.font(Font.BOLD, 19));
        stack.add(label);
        JLabel subtitle = new JLabel(hint, SwingConstants.CENTER);
        subtitle.setForeground(CampusTheme.MUTED);
        stack.add(subtitle);
        if (action != null) {
            JButton button = new JButton(action);
            button.addActionListener(e -> { if ("重置筛选".equals(action)) doReset(); else doSearch(); });
            stack.add(button);
        }
        statePanel.add(stack);
        ((CardLayout) body.getLayout()).show(body, "state");
        statePanel.revalidate();
        statePanel.repaint();
    }

    private void searchFailed(Exception e) {
        currentItems = List.of();
        cardGrid.removeAll();
        pager.removeAll();
        countLabel.setText("加载失败，请重试");
        showState("好物暂时未能加载", "请稍后重试，或检查本地数据库是否可用。", "重新加载");
        LOGGER.log(Level.WARNING, "查询物品失败", e);
    }

    private Double parsePrice(String text, String label) {
        if (text.isEmpty()) return -1.0;
        try {
            double value = Double.parseDouble(text);
            String error = Validator.validatePrice(value);
            if (error != null) { warn(label + "：" + error); return null; }
            return value;
        } catch (NumberFormatException e) { warn(label + "必须是数字"); return null; }
    }

    private void warn(String text) {
        JOptionPane.showMessageDialog(this, text, "输入错误", JOptionPane.WARNING_MESSAGE);
    }

    private void report(String title, Exception e) {
        LOGGER.log(Level.WARNING, title, e);
        Throwable cause = e.getCause() == null ? e : e.getCause();
        JOptionPane.showMessageDialog(this, cause.getMessage(), title, JOptionPane.WARNING_MESSAGE);
    }

    private static String tradeLabel(TradeType type) {
        return switch (type) { case SELL -> "出售"; case DONATE -> "捐赠"; case BORROW -> "借用"; };
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private record SearchData(List<Item> items, Map<Long, User> users, Map<Long, String> categories,
            Set<Long> saved, List<ItemViewData> entries) { }
}
