package com.lowcarbon.gui.ui;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;

/**
 * 低对比度滚动条，保持鼠标、滚轮和键盘的原生滚动行为。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class CampusScrollBarUI extends BasicScrollBarUI {
    /** UI 工厂。 @param component 滚动条 @return UI */
    public static ComponentUI createUI(JComponent component) { return new CampusScrollBarUI(); }

    @Override protected JButton createDecreaseButton(int orientation) { return emptyArrow(); }
    @Override protected JButton createIncreaseButton(int orientation) { return emptyArrow(); }

    private JButton emptyArrow() {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(0, 0));
        return button;
    }

    @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        g.setColor(CampusTheme.BACKGROUND);
        g.fillRect(r.x, r.y, r.width, r.height);
    }

    @Override protected void paintThumb(Graphics graphics, JComponent c, Rectangle r) {
        if (!c.isEnabled() || r.isEmpty()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(isThumbRollover() ? new Color(0x8FA595) : new Color(0xC9CFC5));
        g.fillRoundRect(r.x + 2, r.y + 2, Math.max(4, r.width - 4), Math.max(4, r.height - 4), 6, 6);
        g.dispose();
    }
}
