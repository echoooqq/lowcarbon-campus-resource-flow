package com.lowcarbon.gui.panel;

import com.lowcarbon.entity.Category;
import com.lowcarbon.entity.Item;
import com.lowcarbon.entity.ItemImage;
import com.lowcarbon.entity.ItemStatus;
import com.lowcarbon.entity.TradeType;
import com.lowcarbon.entity.User;
import com.lowcarbon.exception.BusinessException;
import com.lowcarbon.gui.MainFrame;
import com.lowcarbon.service.ImageStorageService;
import com.lowcarbon.service.ItemService;
import com.lowcarbon.util.Validator;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.filechooser.FileSystemView;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 物品发布 / 编辑面板。
 * <p>
 * 两种使用场景：
 * <ul>
 *   <li><b>新建</b>：{@link #ItemPublishPanel(MainFrame)} 无参，底部按钮显示"发布物品"；
 *       成功后自动清空表单，触发物品管理面板刷新。</li>
 *   <li><b>编辑</b>：调用 {@link #editItem(Item)} 传入已有物品；表单预填，
 *       底部按钮显示"保存修改"，仅允许修改未成交/未下架的物品。</li>
 * </ul>
 * <p>
 * 物品状态由用户直接选择（在售 / 已下架）；已预订 / 已成交由流转流程产生，不在此处选择。
 * 可选上传一张物品图片（JPG / PNG / BMP，≤ 5MB，保存时由 ImageStorageService 自动压缩）。
 * 说明：Service 层通过 {@code operatorId} 严格校验权限，GUI 层不做越权假设。
 *
 * @author lowcarbon-team
 * @since 2026-11-09
 */
public class ItemPublishPanel extends JPanel {

    private static final Logger LOGGER = Logger.getLogger(ItemPublishPanel.class.getName());

    /** 图片预览框尺寸。 */
    private static final int PREVIEW_WIDTH = 120;
    private static final int PREVIEW_HEIGHT = 90;

    private final MainFrame mainFrame;
    private final ItemService itemService;
    private final ImageStorageService imageService;

    // 表单字段
    private final JTextField nameField;
    private final JComboBox<Category> categoryCombo;
    private final JTextField priceField;
    private final JComboBox<TradeType> tradeTypeCombo;
    private final JComboBox<ItemStatus> statusCombo;
    private final JTextField tagsField;
    private final JTextArea descArea;

    // 图片字段
    private final JTextField imageField;
    private final JButton chooseImageButton;
    private final JButton removeImageButton;
    private final JLabel imagePreviewLabel;

    private final JButton submitButton;
    private final JButton cancelButton;

    /** 编辑模式下当前编辑的物品；新建模式为 null。 */
    private Item editingItem;

    /** 新建选择、尚未上传的本地图片文件；null 表示未选择新图片。 */
    private File selectedImageFile;

    /** 编辑模式下用户是否点击了"移除图片"。 */
    private boolean imageRemoved;

    /** 编辑模式下该物品已有的图片记录；无图为 null。 */
    private ItemImage existingImage;

    /** 分类下拉框模型（{@code categoryId} 为 null 的哨兵项已在面板初始化时移除）。 */
    private DefaultComboBoxModel<Category> categoryModel;
    private int categoryVersion;

    /**
     * 构造发布面板（新建模式）。
     *
     * @param mainFrame 主窗口引用
     */
    public ItemPublishPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.itemService = new ItemService();
        this.imageService = new ImageStorageService();

        setLayout(new BorderLayout(0, 10));


        JPanel formPanel = com.lowcarbon.gui.ui.CampusTheme.card();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(formPanel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        add(scroll, BorderLayout.CENTER);
        JPanel columns = new JPanel(new java.awt.GridLayout(1, 2, 24, 0));
        columns.setOpaque(false);
        columns.setAlignmentX(LEFT_ALIGNMENT);
        columns.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        nameField = createRow(left, "物品名称 *");
        categoryCombo = createCategoryCombo(left);
        tagsField = createRow(left, "标签 · 逗号分隔，可选");
        priceField = createRow(right, "价格（元）· 0 表示免费");
        tradeTypeCombo = createTradeTypeCombo(right);
        statusCombo = createStatusCombo(right);
        columns.add(left);
        columns.add(right);
        formPanel.add(columns);
        formPanel.add(Box.createVerticalStrut(16));

        // 图片：选择 / 移除按钮 + 文件名 + 缩略预览
        JLabel imageLabel = new JLabel("物品图片（可选，JPG / PNG / BMP，不超过 5MB，保存时自动压缩）");
        imageLabel.setAlignmentX(LEFT_ALIGNMENT);
        formPanel.add(imageLabel);
        JPanel imagePanel = new JPanel(new BorderLayout(8, 0));
        imagePanel.setAlignmentX(LEFT_ALIGNMENT);
        imagePanel.setOpaque(false);
        imagePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, PREVIEW_HEIGHT + 8));
        JPanel imageButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chooseImageButton = new JButton("选择图片");
        removeImageButton = new JButton("移除图片");
        imageButtonPanel.setOpaque(false);
        imageButtonPanel.add(chooseImageButton);
        imageButtonPanel.add(removeImageButton);
        imagePanel.add(imageButtonPanel, BorderLayout.WEST);
        imageField = new JTextField();
        imageField.setEditable(false);
        JPanel fileNamePanel = new JPanel(new java.awt.GridBagLayout());
        fileNamePanel.setOpaque(false);
        java.awt.GridBagConstraints fileConstraints = new java.awt.GridBagConstraints();
        fileConstraints.weightx = 1;
        fileConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        fileNamePanel.add(imageField, fileConstraints);
        imagePanel.add(fileNamePanel, BorderLayout.CENTER);
        imagePreviewLabel = new JLabel("未选择图片");
        imagePreviewLabel.setPreferredSize(new Dimension(PREVIEW_WIDTH + 8, PREVIEW_HEIGHT + 4));
        imagePreviewLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imagePanel.add(imagePreviewLabel, BorderLayout.EAST);
        formPanel.add(imagePanel);
        formPanel.add(Box.createVerticalStrut(6));

        // 描述：多行
        JLabel descLabel = new JLabel("详细描述（可选，500 字以内）");
        descLabel.setAlignmentX(LEFT_ALIGNMENT);
        formPanel.add(descLabel);
        descArea = new JTextArea(5, 40);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        javax.swing.JScrollPane descriptionScroll = new javax.swing.JScrollPane(descArea);
        descriptionScroll.setAlignmentX(LEFT_ALIGNMENT);
        descriptionScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        descriptionScroll.setPreferredSize(new Dimension(500, 110));
        formPanel.add(descriptionScroll);

        formPanel.add(Box.createVerticalStrut(12));

        // 底部按钮
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        submitButton = com.lowcarbon.gui.ui.CampusTheme.primary(new JButton("发布物品"));
        cancelButton = new JButton("清空");
        buttonPanel.add(submitButton);
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);

        submitButton.addActionListener(e -> doSubmit());
        cancelButton.addActionListener(e -> clearForm());
        chooseImageButton.addActionListener(e -> chooseImage());
        removeImageButton.addActionListener(e -> removeImage());

        // 初始化分类下拉框（Service 异步加载）
        loadCategories();
    }

    // ==================== 编辑模式 ====================

    /**
     * 进入编辑模式：预填表单，按钮改为"保存修改"。
     *
     * @param item 待编辑物品；若物品状态为 RESERVED/SOLD 则抛出异常（防御）
     */
    public void editItem(Item item) {
        if (item == null) {
            clearForm();
            return;
        }
        if (item.getStatus() == ItemStatus.RESERVED || item.getStatus() == ItemStatus.SOLD) {
            JOptionPane.showMessageDialog(this,
                    "流转中的物品（已预订 / 已成交）不允许修改",
                    "无法编辑", JOptionPane.WARNING_MESSAGE);
            return;
        }
        editingItem = item;
        nameField.setText(item.getName());
        selectCategory(item.getCategoryId());
        priceField.setText(String.format("%.2f", item.getPrice()));
        tradeTypeCombo.setSelectedItem(item.getTradeType() == null ? TradeType.SELL : item.getTradeType());
        statusCombo.setSelectedItem(item.getStatus() == null ? ItemStatus.ON_SALE : item.getStatus());
        tagsField.setText(item.getTagsStr() == null ? "" : item.getTagsStr());
        descArea.setText(item.getDescription() == null ? "" : item.getDescription());
        descArea.setCaretPosition(0);
        loadExistingImage(item);
        submitButton.setText("保存修改");
    }

    /** 打开全新的发布表单，避免沿用上次编辑内容。 */
    public void startNewItem() {
        clearForm();
    }

    /**
     * 从编辑模式退出，恢复新建模式。
     */
    public void exitEditMode() {
        editingItem = null;
        submitButton.setText("发布物品");
        resetImageState();
    }

    // ==================== 图片选择 / 移除 ====================

    /**
     * 选择本地图片并显示缩略预览（实际校验与压缩在保存时由 Service 完成）。
     */
    private void chooseImage() {
        JFileChooser chooser = new JFileChooser(FileSystemView.getFileSystemView().getHomeDirectory());
        chooser.setDialogTitle("选择物品图片");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "图片文件 (*.jpg, *.jpeg, *.png, *.bmp)", "jpg", "jpeg", "png", "bmp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (file == null || !file.isFile()) {
            return;
        }
        ImageIcon preview = loadPreview(file);
        if (preview == null) {
            JOptionPane.showMessageDialog(this, "无法解析该文件，请确认是有效的图片",
                    "输入错误", JOptionPane.WARNING_MESSAGE);
            return;
        }
        selectedImageFile = file;
        imageRemoved = false;
        imageField.setText(file.getName());
        imagePreviewLabel.setText(null);
        imagePreviewLabel.setIcon(preview);
    }

    /**
     * 移除当前图片：新建模式仅清空选择；编辑模式标记为待删除已有图片。
     */
    private void removeImage() {
        selectedImageFile = null;
        imageRemoved = editingItem != null && existingImage != null;
        imageField.setText("");
        imagePreviewLabel.setIcon(null);
        imagePreviewLabel.setText("未选择图片");
    }

    /**
     * 编辑模式预填已有图片。
     */
    private void loadExistingImage(Item item) {
        resetImageState();
        try {
            existingImage = imageService.findByItemId(item.getItemId());
        } catch (BusinessException e) {
            LOGGER.log(Level.WARNING, "加载物品图片失败: itemId=" + item.getItemId(), e);
            return;
        }
        if (existingImage == null) {
            return;
        }
        imageField.setText(existingImage.getOriginalName() == null
                ? existingImage.getFilePath() : existingImage.getOriginalName());
        File file = imageService.resolveImageFile(existingImage);
        if (file != null) {
            ImageIcon preview = loadPreview(file);
            if (preview != null) {
                imagePreviewLabel.setText(null);
                imagePreviewLabel.setIcon(preview);
            }
        }
    }

    private void resetImageState() {
        selectedImageFile = null;
        imageRemoved = false;
        existingImage = null;
        if (imageField != null) {
            imageField.setText("");
            imagePreviewLabel.setIcon(null);
            imagePreviewLabel.setText("未选择图片");
        }
    }

    /**
     * 读取本地图片并等比缩放到预览框大小；无法解析返回 null。
     */
    private static ImageIcon loadPreview(File file) {
        try {
            BufferedImage img = ImageIO.read(file);
            if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) {
                return null;
            }
            double scale = Math.min((double) PREVIEW_WIDTH / img.getWidth(),
                    (double) PREVIEW_HEIGHT / img.getHeight());
            scale = Math.min(scale, 1.0);
            int w = Math.max(1, (int) Math.round(img.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(img.getHeight() * scale));
            return new ImageIcon(img.getScaledInstance(w, h, Image.SCALE_SMOOTH));
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "读取图片预览失败: " + file.getAbsolutePath(), e);
            return null;
        }
    }

    // ==================== 提交（发布 / 保存修改） ====================

    private void doSubmit() {
        User currentUser = mainFrame.getCurrentUser();
        if (currentUser == null) {
            JOptionPane.showMessageDialog(this, "请先登录",
                    "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // --- 事件层参数预校验 ---
        String name = nameField.getText().trim();
        String err = Validator.validateItemName(name);
        if (err != null) {
            JOptionPane.showMessageDialog(this, err, "输入错误", JOptionPane.WARNING_MESSAGE);
            nameField.requestFocus();
            return;
        }

        Category selected = (Category) categoryCombo.getSelectedItem();
        if (selected == null || selected.getCategoryId() == null) {
            JOptionPane.showMessageDialog(this, "请选择物品分类",
                    "输入错误", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Long categoryId = selected.getCategoryId();

        double price = parsePrice(priceField.getText().trim());
        if (price == Double.MIN_VALUE) {
            return; // parsePrice 已弹窗
        }

        final TradeType tradeType;
        TradeType picked = (TradeType) tradeTypeCombo.getSelectedItem();
        tradeType = (picked == null) ? TradeType.SELL : picked;

        final ItemStatus status;
        ItemStatus pickedStatus = (ItemStatus) statusCombo.getSelectedItem();
        status = (pickedStatus == null) ? ItemStatus.ON_SALE : pickedStatus;

        final String tags;
        String tagsRaw = tagsField.getText().trim();
        tags = tagsRaw.isEmpty() ? null : tagsRaw;

        final String description;
        String descRaw = descArea.getText().trim();
        description = descRaw.isEmpty() ? null : descRaw;
        err = Validator.validateItemDescription(description);
        if (err != null) {
            JOptionPane.showMessageDialog(this, "详细描述：" + err,
                    "输入错误", JOptionPane.WARNING_MESSAGE);
            descArea.requestFocus();
            return;
        }

        // --- 异步提交 ---
        if (!submitButton.isEnabled()) return;
        boolean isEdit = editingItem != null;
        final Long editingId = isEdit ? editingItem.getItemId() : null;
        submitButton.setEnabled(false);
        cancelButton.setEnabled(false);
        final boolean finalIsEdit = isEdit;
        final File imageToSave = selectedImageFile;
        final boolean removeExistingImage = isEdit && imageRemoved;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                Long itemId;
                if (finalIsEdit) {
                    itemId = editingId;
                    itemService.update(itemId, currentUser.getUserId(),
                            name, categoryId, description, price, tags, status);
                } else {
                    Item created = itemService.publish(currentUser.getUserId(), name, categoryId,
                            description, price, tradeType, tags, status);
                    itemId = created.getItemId();
                }
                if (imageToSave != null) {
                    imageService.saveItemImage(itemId, currentUser.getUserId(), imageToSave);
                } else if (removeExistingImage) {
                    imageService.deleteItemImage(itemId, currentUser.getUserId());
                }
                return null;
            }

            @Override
            protected void done() {
                submitButton.setEnabled(true);
                cancelButton.setEnabled(true);
                if (mainFrame.getCurrentUser() != currentUser) return;
                try {
                    get();
                    String msg = finalIsEdit ? "物品修改成功" : "物品发布成功";
                    JOptionPane.showMessageDialog(ItemPublishPanel.this, msg,
                            "成功", JOptionPane.INFORMATION_MESSAGE);
                    clearForm();
                    mainFrame.showItemManage();
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    if (cause instanceof BusinessException) {
                        JOptionPane.showMessageDialog(ItemPublishPanel.this, cause.getMessage(),
                                "操作失败", JOptionPane.WARNING_MESSAGE);
                    } else {
                        LOGGER.log(Level.SEVERE, "物品提交发生未知异常", e);
                        JOptionPane.showMessageDialog(ItemPublishPanel.this,
                                "系统异常，请稍后再试",
                                "错误", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        }.execute();
    }

    // ==================== 辅助 UI 构建 ====================

    /**
     * 在指定面板中追加一行"标签 + 输入框"并返回输入框。
     */
    private JTextField createRow(JPanel container, String labelText) {
        JLabel label = new JLabel(labelText);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        JTextField field = new JTextField();
        field.setAlignmentX(LEFT_ALIGNMENT);
        field.setPreferredSize(new Dimension(200, 38));
        field.setMinimumSize(new Dimension(100, 38));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        container.add(label);
        container.add(field);
        container.add(Box.createVerticalStrut(12));
        return field;
    }

    private JComboBox<Category> createCategoryCombo(JPanel container) {
        JLabel label = new JLabel("物品分类 *");
        label.setAlignmentX(LEFT_ALIGNMENT);
        JComboBox<Category> combo = new JComboBox<>();
        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setText(value instanceof Category c ? c.getName() : "请选择分类");
                return this;
            }
        });
        combo.setAlignmentX(LEFT_ALIGNMENT);
        combo.setPreferredSize(new Dimension(200, 38));
        combo.setMinimumSize(new Dimension(100, 38));
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        container.add(label);
        container.add(combo);
        container.add(Box.createVerticalStrut(12));
        categoryModel = (DefaultComboBoxModel<Category>) combo.getModel();
        return combo;
    }

    private JComboBox<TradeType> createTradeTypeCombo(JPanel container) {
        JLabel label = new JLabel("交易类型 *");
        label.setAlignmentX(LEFT_ALIGNMENT);
        JComboBox<TradeType> combo = new JComboBox<>(TradeType.values());
        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setText(value instanceof TradeType type ? tradeTypeLabel(type) : "");
                return this;
            }
        });
        combo.setSelectedItem(TradeType.SELL);
        combo.setAlignmentX(LEFT_ALIGNMENT);
        combo.setPreferredSize(new Dimension(200, 38));
        combo.setMinimumSize(new Dimension(100, 38));
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        container.add(label);
        container.add(combo);
        container.add(Box.createVerticalStrut(12));
        return combo;
    }

    private JComboBox<ItemStatus> createStatusCombo(JPanel container) {
        JLabel label = new JLabel("物品状态 *");
        label.setAlignmentX(LEFT_ALIGNMENT);
        ItemStatus[] selectable = Arrays.stream(ItemStatus.values())
                .filter(ItemStatus::isUserSelectable)
                .toArray(ItemStatus[]::new);
        JComboBox<ItemStatus> combo = new JComboBox<>(selectable);
        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setText(value instanceof ItemStatus status ? status.getLabel() : "");
                return this;
            }
        });
        combo.setSelectedItem(ItemStatus.ON_SALE);
        combo.setAlignmentX(LEFT_ALIGNMENT);
        combo.setPreferredSize(new Dimension(200, 38));
        combo.setMinimumSize(new Dimension(100, 38));
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        container.add(label);
        container.add(combo);
        container.add(Box.createVerticalStrut(12));
        return combo;
    }

    /**
     * 重新加载分类下拉框（管理员维护分类后，进入发布面板时调用）。
     */
    public void refreshCategories() {
        loadCategories();
    }

    /**
     * 异步加载分类下拉框。
     */
    private void loadCategories() {
        final int version = ++categoryVersion;
        new SwingWorker<List<Category>, Void>() {
            @Override
            protected List<Category> doInBackground() {
                return itemService.listAllCategories();
            }

            @Override
            protected void done() {
                try {
                    if (version != categoryVersion) return;
                    Category selected = (Category) categoryCombo.getSelectedItem();
                    Long selectedId = editingItem != null ? editingItem.getCategoryId()
                            : selected == null ? null : selected.getCategoryId();
                    List<Category> categories = get();
                    categoryModel.removeAllElements();
                    for (Category c : categories) categoryModel.addElement(c);
                    selectCategory(selectedId);
                } catch (Exception e) {
                    LOGGER.log(Level.WARNING, "加载分类列表失败", e);
                }
            }
        }.execute();
    }

    /**
     * 在下拉框中选中指定分类 ID（编辑模式预填时使用）。
     */
    private void selectCategory(Long categoryId) {
        if (categoryId == null) {
            return;
        }
        for (int i = 0; i < categoryModel.getSize(); i++) {
            Category c = categoryModel.getElementAt(i);
            if (categoryId.equals(c.getCategoryId())) {
                categoryCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    /**
     * 清空表单并回到新建模式。
     */
    private void clearForm() {
        nameField.setText("");
        priceField.setText("");
        tagsField.setText("");
        descArea.setText("");
        if (categoryCombo.getItemCount() > 0) {
            categoryCombo.setSelectedIndex(0);
        }
        tradeTypeCombo.setSelectedItem(TradeType.SELL);
        statusCombo.setSelectedItem(ItemStatus.ON_SALE);
        exitEditMode();
    }

    /**
     * 解析价格输入；非法输入弹窗提示并返回 {@link Double#MIN_VALUE}。
     */
    private double parsePrice(String text) {
        if (text.isEmpty()) {
            return 0.0; // 留空视为免费
        }
        try {
            double value = Double.parseDouble(text);
            String err = Validator.validatePrice(value);
            if (err != null) {
                JOptionPane.showMessageDialog(this, "价格：" + err,
                        "输入错误", JOptionPane.WARNING_MESSAGE);
                return Double.MIN_VALUE;
            }
            return value;
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "价格必须是数字",
                    "输入错误", JOptionPane.WARNING_MESSAGE);
            return Double.MIN_VALUE;
        }
    }

    private static String tradeTypeLabel(TradeType type) {
        return switch (type) {
            case SELL   -> "出售";
            case DONATE -> "捐赠";
            case BORROW -> "借用";
        };
    }
}
