package com.lowcarbon.gui.ui;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.*;

/**
 * 为统计与管理页复用简洁页签：浅绿背景、绿色选中线与中性内容边框。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class CampusTabbedPaneUI extends BasicTabbedPaneUI {
    /** UI 工厂。 @param component 页签容器 @return UI */
    public static ComponentUI createUI(JComponent component) { return new CampusTabbedPaneUI(); }

    @Override
    protected void paintTabBackground(Graphics g, int placement, int index, int x, int y,
            int width, int height, boolean selected) {
        Graphics2D graphics = (Graphics2D) g.create();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(selected ? CampusTheme.SURFACE : CampusTheme.PALE);
        graphics.fillRoundRect(x + 1, y + 1, width - 2, height - 1, 8, 8);
        if (selected) {
            graphics.setColor(CampusTheme.GREEN);
            graphics.fillRoundRect(x + 12, y + height - 3, width - 24, 3, 3, 3);
        }
        graphics.dispose();
    }

    @Override
    protected void paintTabBorder(Graphics g, int placement, int index, int x, int y,
            int width, int height, boolean selected) { }

    @Override
    protected void paintContentBorder(Graphics g, int placement, int selectedIndex) {
        Insets insets = tabPane.getInsets();
        int x = insets.left;
        int y = insets.top + calculateTabAreaHeight(placement, runCount, maxTabHeight);
        g.setColor(CampusTheme.LINE);
        g.drawRoundRect(x, y, tabPane.getWidth() - x - insets.right - 1,
                tabPane.getHeight() - y - insets.bottom - 1, 8, 8);
    }

    @Override
    protected void paintFocusIndicator(Graphics g, int placement, Rectangle[] rectangles, int index,
            Rectangle icon, Rectangle text, boolean selected) {
        if (!tabPane.hasFocus() || !selected) return;
        Rectangle r = rectangles[index];
        g.setColor(CampusTheme.GREEN);
        g.drawRoundRect(r.x + 3, r.y + 3, r.width - 7, r.height - 7, 6, 6);
    }
}
