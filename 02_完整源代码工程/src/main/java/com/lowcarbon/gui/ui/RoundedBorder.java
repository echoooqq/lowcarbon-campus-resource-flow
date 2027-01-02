package com.lowcarbon.gui.ui;

import javax.swing.border.AbstractBorder;
import java.awt.*;

/**
 * 输入框与卡片共用的圆角边框，焦点使用主题色提示。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class RoundedBorder extends AbstractBorder {
    private final int radius;
    private final Insets padding;

    /** 创建圆角边框。 @param radius 圆角直径 @param padding 内容留白 */
    public RoundedBorder(int radius, Insets padding) {
        this.radius = radius;
        this.padding = padding;
    }

    @Override
    public Insets getBorderInsets(Component component) {
        return (Insets) padding.clone();
    }

    @Override
    public Insets getBorderInsets(Component component, Insets target) {
        target.set(padding.top, padding.left, padding.bottom, padding.right);
        return target;
    }

    @Override
    public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(component.hasFocus() ? CampusTheme.GREEN : CampusTheme.LINE);
        g.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
        g.dispose();
    }
}
