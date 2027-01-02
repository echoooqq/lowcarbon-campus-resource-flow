package com.lowcarbon.gui.ui;

import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.*;

/**
 * 可缩放的原生线性图标，用于导航、收藏和操作按钮。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class CampusIcon implements Icon {
    /** 应用内图标类型。 */
    public enum Kind { LEAF, GRID, PLUS, BOX, HEART, HISTORY, CHART, SHIELD, SEARCH, RESET, CHEVRON, DOWN, IMAGE, USER }
    private final Kind kind;
    private final int size;
    private final Color color;
    private final boolean filled;

    /** 创建线性图标。 @param kind 类型 @param size 尺寸 @param color 固定颜色，null 跟随控件 */
    public CampusIcon(Kind kind, int size, Color color) {
        this(kind, size, color, false);
    }

    /** 创建图标。 @param kind 类型 @param size 尺寸 @param color 颜色 @param filled 是否填充爱心 */
    public CampusIcon(Kind kind, int size, Color color, boolean filled) {
        this.kind = kind;
        this.size = size;
        this.color = color;
        this.filled = filled;
    }

    @Override
    public int getIconWidth() { return size; }

    @Override
    public int getIconHeight() { return size; }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(size / 24.0, size / 24.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color == null ? component.getForeground() : color);
        g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case GRID -> {
                for (int a : new int[]{4, 14}) for (int b : new int[]{4, 14}) {
                    g.draw(new RoundRectangle2D.Double(a, b, 6, 6, 1, 1));
                }
            }
            case PLUS -> { g.drawLine(12, 5, 12, 19); g.drawLine(5, 12, 19, 12); }
            case BOX -> {
                path(g, 4, 7, 12, 3, 20, 7, 20, 17, 12, 21, 4, 17, 4, 7, 12, 12, 20, 7);
                g.drawLine(12, 12, 12, 21);
                path(g, 8, 5, 16, 10);
            }
            case HEART -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 20); p.curveTo(9, 17, 3, 13, 3, 8);
                p.curveTo(3, 2, 10, 2, 12, 7); p.curveTo(14, 2, 21, 2, 21, 8);
                p.curveTo(21, 13, 15, 17, 12, 20);
                if (filled) g.fill(p); else g.draw(p);
            }
            case HISTORY, RESET -> {
                g.draw(new Arc2D.Double(4, 4, 16, 16, 120, -300, Arc2D.OPEN));
                path(g, 3, 4, 3, 10, 8, 10);
                if (kind == Kind.HISTORY) path(g, 12, 7, 12, 12, 16, 14);
            }
            case CHART -> {
                path(g, 4, 4, 4, 20, 21, 20);
                g.drawLine(9, 15, 9, 10); g.drawLine(14, 15, 14, 6); g.drawLine(19, 15, 19, 12);
            }
            case SEARCH -> { g.drawOval(4, 3, 13, 13); g.drawLine(15, 15, 21, 21); }
            case SHIELD -> {
                path(g, 12, 3, 20, 6, 19, 14, 16, 19, 12, 22, 8, 19, 5, 14, 4, 6, 12, 3);
                path(g, 8, 12, 11, 15, 16, 9);
            }
            case CHEVRON -> path(g, 9, 6, 15, 12, 9, 18);
            case DOWN -> path(g, 6, 9, 12, 15, 18, 9);
            case IMAGE -> {
                g.draw(new RoundRectangle2D.Double(3, 4, 18, 16, 3, 3));
                g.drawOval(7, 8, 3, 3); path(g, 4, 18, 10, 13, 14, 16, 18, 11, 21, 15);
            }
            case USER -> { g.drawOval(8, 3, 8, 8); g.draw(new Arc2D.Double(4, 13, 16, 16, 0, 180, Arc2D.OPEN)); }
            case LEAF -> {
                Path2D leaf = new Path2D.Double();
                leaf.moveTo(4, 17); leaf.curveTo(1, 7, 9, 4, 20, 3);
                leaf.curveTo(22, 13, 16, 22, 6, 19); g.draw(leaf);
                path(g, 3, 22, 9, 15, 16, 9);
            }
        }
        g.dispose();
    }

    private static void path(Graphics2D g, double... points) {
        Path2D p = new Path2D.Double();
        p.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) p.lineTo(points[i], points[i + 1]);
        g.draw(p);
    }
}
