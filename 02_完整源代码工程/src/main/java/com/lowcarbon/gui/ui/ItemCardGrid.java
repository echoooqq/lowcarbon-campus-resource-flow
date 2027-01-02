package com.lowcarbon.gui.ui;

import javax.swing.*;
import java.awt.*;

/**
 * 随窗口调整列数的卡片网格，窄窗口通过滚动保留完整卡片内容。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class ItemCardGrid extends JPanel implements Scrollable {
    /** 创建卡片容器。 */
    public ItemCardGrid() {
        setLayout(null);
        setOpaque(false);
    }

    private int columns() { return getWidth() < 790 ? 2 : 3; }
    private int rows() { return Math.max(1, (getComponentCount() + columns() - 1) / columns()); }
    private int cellHeight() {
        int available = getParent() == null ? 470 : getParent().getHeight();
        return Math.max(228, Math.min(290, (available - 14) / 2));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(600, rows() * (cellHeight() + 14) - 14);
    }

    @Override
    public void doLayout() {
        int cols = columns();
        int cellWidth = (getWidth() - (cols - 1) * 16) / cols;
        int height = cellHeight();
        for (int i = 0; i < getComponentCount(); i++) {
            getComponent(i).setBounds((i % cols) * (cellWidth + 16), (i / cols) * (height + 14),
                    cellWidth, height);
        }
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 28; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
        return Math.max(28, r.height - 28);
    }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }
}
