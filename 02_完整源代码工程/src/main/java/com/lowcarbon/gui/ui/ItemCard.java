package com.lowcarbon.gui.ui;

import com.lowcarbon.entity.TradeType;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.text.DecimalFormat;
import java.util.function.Consumer;

/**
 * 校园物品卡片：实物照片、真实价格、分类、发布者与收藏操作。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class ItemCard extends RoundedPanel {
    private ItemViewData entry;
    private final ItemPhoto photo;
    private final JLabel title;
    private final JLabel category;
    private final JLabel condition;
    private final JLabel price;
    private final JLabel seller;
    private final JLabel credit;
    private final JButton favorite;
    private final Consumer<ItemViewData> open;
    private boolean interactive = true;

    /** 创建卡片。 @param entry 视图数据 @param open 详情回调 @param toggle 收藏回调 */
    public ItemCard(ItemViewData entry, Consumer<ItemViewData> open, Consumer<ItemViewData> toggle) {
        super(12);
        this.entry = entry;
        this.open = open;
        setLayout(null);
        setFocusable(true);
        setName("item-card-" + entry.item().getItemId());
        getAccessibleContext().setAccessibleName(entry.item().getName());
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        photo = new ItemPhoto(entry.image());
        add(photo);
        title = label(entry.item().getName(), Font.BOLD, 16, CampusTheme.INK);
        title.setToolTipText(entry.item().getName());
        category = label(entry.category(), Font.BOLD, 11, CampusTheme.GREEN);
        category.setOpaque(true);
        category.setBackground(CampusTheme.PALE);
        category.setHorizontalAlignment(SwingConstants.CENTER);
        String tags = entry.item().getTagsStr();
        String firstTag = tags == null || tags.isBlank() ? "" : tags.split("[,，]")[0] + " · ";
        condition = label(firstTag + tradeLabel(entry.item().getTradeType()), Font.PLAIN, 11, CampusTheme.MUTED);
        condition.setToolTipText(tags);
        boolean free = entry.item().getTradeType() == TradeType.DONATE;
        String priceText = free ? "免费赠送" : "¥" + new DecimalFormat("0.##").format(entry.item().getPrice());
        if (!free && entry.item().getTradeType() == TradeType.BORROW) priceText += " / 借用";
        price = label(priceText, Font.BOLD, free ? 20 : 22, free ? CampusTheme.ORANGE : CampusTheme.GREEN);
        String username = entry.publisher() == null ? "校园用户" : entry.publisher().getUsername();
        seller = label(username, Font.PLAIN, 11, CampusTheme.MUTED);
        seller.setToolTipText("发布者：" + username);
        credit = label(entry.publisher() == null ? "信用 —" : "信用 " + entry.publisher().getCreditScore(),
                Font.BOLD, 10, CampusTheme.GREEN);
        credit.setIcon(new CampusIcon(CampusIcon.Kind.SHIELD, 12, CampusTheme.GREEN));
        favorite = new JButton();
        favorite.setName("favorite-" + entry.item().getItemId());
        favorite.setBorder(BorderFactory.createEmptyBorder(7, 7, 7, 7));
        favorite.setBackground(Color.WHITE);
        favorite.addActionListener(e -> { if (interactive) toggle.accept(this.entry); });
        add(favorite);
        setComponentZOrder(favorite, 0);
        updateFavorite(entry.favorited());
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && interactive) {
                    requestFocusInWindow();
                    open.accept(ItemCard.this.entry);
                }
            }
            @Override public void mouseEntered(MouseEvent e) { setOutline(new Color(0x9BBCAB)); }
            @Override public void mouseExited(MouseEvent e) { setOutline(CampusTheme.LINE); }
        };
        for (Component component : getComponents()) {
            if (!(component instanceof JButton)) component.addMouseListener(mouse);
        }
        addMouseListener(mouse);
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "open");
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "open");
        getActionMap().put("open", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { if (interactive) open.accept(ItemCard.this.entry); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { setOutline(CampusTheme.GREEN); }
            @Override public void focusLost(FocusEvent e) { setOutline(CampusTheme.LINE); }
        });
    }

    /** @return 当前卡片对应的数据 */
    public ItemViewData getEntry() { return entry; }

    /** 更新收藏状态与图标。 @param value 是否收藏 */
    public void updateFavorite(boolean value) {
        entry = entry.withFavorite(value);
        Color color = value ? new Color(0xB8402C) : CampusTheme.MUTED;
        favorite.setIcon(new CampusIcon(CampusIcon.Kind.HEART, 19, color, value));
        favorite.setToolTipText(value ? "取消收藏" : "收藏这件好物");
        favorite.getAccessibleContext().setAccessibleName(favorite.getToolTipText());
    }

    /** 更新卡片的可交互状态。 @param enabled 是否可操作 */
    public void setInteractive(boolean enabled) {
        interactive = enabled;
        favorite.setEnabled(enabled);
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        int imageHeight = getHeight() - 100;
        photo.setBounds(1, 1, w - 2, imageHeight);
        favorite.setBounds(w - 46, 12, 34, 34);
        title.setBounds(14, imageHeight + 7, w - 28, 26);
        int tagWidth = Math.max(36, category.getPreferredSize().width + 12);
        category.setBounds(14, imageHeight + 37, tagWidth, 19);
        condition.setBounds(22 + tagWidth, imageHeight + 37, w - tagWidth - 36, 19);
        price.setBounds(14, imageHeight + 59, 140, 33);
        int creditWidth = 70;
        int sellerWidth = Math.min(80, Math.max(38, w - 230));
        credit.setBounds(w - creditWidth - 12, imageHeight + 67, creditWidth, 20);
        seller.setBounds(w - creditWidth - sellerWidth - 18, imageHeight + 67, sellerWidth, 20);
    }

    private JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(CampusTheme.font(style, size));
        label.setForeground(color);
        add(label);
        return label;
    }

    private static String tradeLabel(TradeType type) {
        if (type == null) return "在售";
        return switch (type) { case SELL -> "出售"; case DONATE -> "捐赠"; case BORROW -> "借用"; };
    }
}
