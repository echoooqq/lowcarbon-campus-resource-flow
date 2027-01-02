package com.lowcarbon.gui.ui;

import javax.swing.JPanel;
import java.awt.*;

/**
 * 轻描边圆角容器，供表单、卡片和提示区复用。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class RoundedPanel extends JPanel {
    private final int radius;
    private Color outline = CampusTheme.LINE;

    /** 创建指定圆角的白色面板。 @param radius 圆角直径 */
    public RoundedPanel(int radius) {
        this.radius = radius;
        setOpaque(false);
        setBackground(CampusTheme.SURFACE);
    }

    /** 更新描边色。 @param color 描边颜色 */
    public void setOutline(Color color) {
        outline = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(getBackground());
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        g.setColor(outline);
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        g.dispose();
    }
}
