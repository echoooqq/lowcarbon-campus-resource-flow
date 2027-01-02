package com.lowcarbon.gui.ui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.util.Enumeration;

/**
 * 统一校园桌面主题：颜色、字体、留白与控件样式，不依赖第三方 GUI 库。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class CampusTheme {
    public static final Color BACKGROUND = new Color(0xF6F4EE);
    public static final Color SURFACE = Color.WHITE;
    public static final Color INK = new Color(0x232B24);
    public static final Color MUTED = new Color(0x5F6A60);
    public static final Color GREEN = new Color(0x1F6B45);
    public static final Color PALE = new Color(0xE7F2EA);
    public static final Color LINE = new Color(0xE9E5DB);
    public static final Color SIDEBAR = Color.WHITE;
    public static final Color BRAND_DARK = new Color(0x1B4D34);
    public static final Color ORANGE = new Color(0xB9531C);
    private static String fontFamily = Font.DIALOG;

    private CampusTheme() { }

    /** 安装跨平台 Swing 外观；应在创建界面前调用。 */
    public static void install() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.metal.MetalLookAndFeel");
        } catch (Exception ex) {
            java.util.logging.Logger.getLogger(CampusTheme.class.getName()).warning(ex.getMessage());
        }
        for (String family : new String[]{"Microsoft YaHei", "PingFang SC", "Noto Sans CJK SC"}) {
            if (java.util.Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getAvailableFontFamilyNames()).contains(family)) {
                fontFamily = family;
                break;
            }
        }
        FontUIResource font = new FontUIResource(fontFamily, Font.PLAIN, 13);
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof Font) {
                UIManager.put(key, font);
            }
        }
        UIManager.put("ButtonUI", CampusButtonUI.class.getName());
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Label.foreground", INK);
        UIManager.put("Button.foreground", INK);
        UIManager.put("Button.background", SURFACE);
        UIManager.put("Button.disabledText", MUTED);
        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.foreground", INK);
        UIManager.put("TextField.caretForeground", GREEN);
        UIManager.put("TextField.border", inputBorder());
        UIManager.put("PasswordField.border", inputBorder());
        UIManager.put("TextArea.border", inputBorder());
        UIManager.put("TextArea.foreground", INK);
        UIManager.put("ComboBoxUI", CampusComboBoxUI.class.getName());
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", INK);
        UIManager.put("ComboBox.selectionBackground", PALE);
        UIManager.put("ComboBox.selectionForeground", GREEN);
        UIManager.put("ComboBox.border", new RoundedBorder(8, new Insets(4, 8, 4, 4)));
        UIManager.put("TabbedPaneUI", CampusTabbedPaneUI.class.getName());
        UIManager.put("TabbedPane.selected", SURFACE);
        UIManager.put("TabbedPane.background", PALE);
        UIManager.put("TabbedPane.contentAreaColor", SURFACE);
        UIManager.put("TabbedPane.contentBorderInsets", new Insets(1, 1, 1, 1));
        UIManager.put("TabbedPane.tabInsets", new Insets(10, 18, 10, 18));
        UIManager.put("TitledBorder.titleColor", GREEN);
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(LINE));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBarUI", CampusScrollBarUI.class.getName());
        UIManager.put("OptionPane.background", BACKGROUND);
    }

    /** 创建指定字号的主题字体。 @param style 字形 @param size 字号 @return 字体 */
    public static Font font(int style, int size) {
        return new Font(fontFamily, style, size);
    }

    /** @return 带内边距的输入框边框 */
    public static Border inputBorder() {
        return new RoundedBorder(8, new Insets(8, 10, 8, 10));
    }

    /** 标记主要操作。 @param button 按钮 @return 原按钮 */
    public static JButton primary(JButton button) {
        button.putClientProperty("campus.primary", true);
        button.setForeground(Color.WHITE);
        return button;
    }

    /** 创建带说明的页面标题。 @param title 标题 @param description 说明 @return 标题区域 */
    public static JPanel heading(String title, String description) {
        JPanel panel = new JPanel(new BorderLayout(0, 7));
        panel.setOpaque(false);
        JLabel name = new JLabel(title);
        name.setFont(font(Font.BOLD, 25));
        JLabel hint = new JLabel(description);
        hint.setForeground(MUTED);
        panel.add(name, BorderLayout.NORTH);
        panel.add(hint, BorderLayout.SOUTH);
        return panel;
    }

    /** 创建白色内容卡片。 @return 带边框和留白的容器 */
    public static JPanel card() {
        JPanel panel = new RoundedPanel(12);
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        return panel;
    }

    /** 包装业务页，统一标题与留白。 @param body 业务页 @param title 标题 @param hint 说明 @return 页面 */
    public static JPanel page(JPanel body, String title, String hint) {
        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        page.add(heading(title, hint), BorderLayout.NORTH);
        page.add(body, BorderLayout.CENTER);
        return page;
    }
}
