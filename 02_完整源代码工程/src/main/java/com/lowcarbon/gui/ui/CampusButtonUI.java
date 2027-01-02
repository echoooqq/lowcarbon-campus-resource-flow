package com.lowcarbon.gui.ui;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;

/**
 * 原生 Swing 圆角按钮，支持主要操作、导航选中、鼠标悬停和键盘焦点。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class CampusButtonUI extends BasicButtonUI {
    /** Swing UI 工厂。 @param component 目标控件 @return 独立的按钮 UI */
    public static ComponentUI createUI(JComponent component) {
        return new CampusButtonUI();
    }

    @Override
    public void installUI(JComponent component) {
        super.installUI(component);
        AbstractButton button = (AbstractButton) component;
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setBorder(BorderFactory.createEmptyBorder(9, 15, 9, 15));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public void paint(Graphics graphics, JComponent component) {
        AbstractButton button = (AbstractButton) component;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean nav = Boolean.TRUE.equals(button.getClientProperty("campus.nav"));
        boolean selected = Boolean.TRUE.equals(button.getClientProperty("campus.selected"));
        boolean primary = Boolean.TRUE.equals(button.getClientProperty("campus.primary"));
        boolean flat = Boolean.TRUE.equals(button.getClientProperty("campus.flat"));
        boolean chip = Boolean.TRUE.equals(button.getClientProperty("campus.chip"));
        Color background = primary ? CampusTheme.GREEN : button.getBackground();
        if (nav) {
            background = selected ? CampusTheme.PALE : CampusTheme.SIDEBAR;
        }
        if (button.getModel().isRollover() || button.getModel().isPressed()) {
            background = primary ? CampusTheme.BRAND_DARK : CampusTheme.PALE;
        }
        if (chip && selected) background = CampusTheme.PALE;
        if (nav || chip) button.setForeground(selected ? CampusTheme.GREEN : CampusTheme.MUTED);
        if (!button.isEnabled()) {
            background = CampusTheme.LINE;
        }
        g.setColor(background);
        g.fillRoundRect(0, 0, button.getWidth() - 1, button.getHeight() - 1, 10, 10);
        if (!nav && !primary && !flat && !chip) {
            g.setColor(CampusTheme.LINE);
            g.drawRoundRect(0, 0, button.getWidth() - 1, button.getHeight() - 1, 10, 10);
        }
        if (button.hasFocus()) {
            g.setColor(primary ? Color.WHITE : CampusTheme.GREEN);
            g.drawRoundRect(3, 3, button.getWidth() - 7, button.getHeight() - 7, 7, 7);
        }
        g.dispose();
        super.paint(graphics, component);
    }
}
