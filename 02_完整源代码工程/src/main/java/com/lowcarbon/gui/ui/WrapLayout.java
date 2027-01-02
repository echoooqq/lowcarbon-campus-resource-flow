package com.lowcarbon.gui.ui;

import java.awt.*;

/**
 * 按可用宽度计算首选高度的流式布局，使筛选项在窄窗口自动换行。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class WrapLayout extends FlowLayout {
    /** 创建布局。 @param gap 控件水平间距 */
    public WrapLayout(int gap) { super(FlowLayout.LEFT, gap, 4); }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        synchronized (target.getTreeLock()) {
            Insets insets = target.getInsets();
            int width = target.getWidth();
            if (width <= 0) width = 1000;
            int maxWidth = width - insets.left - insets.right - 2 * getHgap();
            int rowWidth = 0;
            int rowHeight = 0;
            int totalHeight = 2 * getVgap();
            int totalWidth = 0;
            for (Component c : target.getComponents()) {
                if (!c.isVisible()) continue;
                Dimension size = c.getPreferredSize();
                if (rowWidth > 0 && rowWidth + getHgap() + size.width > maxWidth) {
                    totalWidth = Math.max(totalWidth, rowWidth);
                    totalHeight += rowHeight + getVgap();
                    rowWidth = 0;
                    rowHeight = 0;
                }
                rowWidth += (rowWidth == 0 ? 0 : getHgap()) + size.width;
                rowHeight = Math.max(rowHeight, size.height);
            }
            return new Dimension(Math.max(totalWidth, rowWidth) + insets.left + insets.right + 2 * getHgap(),
                    totalHeight + rowHeight + insets.top + insets.bottom);
        }
    }
}
