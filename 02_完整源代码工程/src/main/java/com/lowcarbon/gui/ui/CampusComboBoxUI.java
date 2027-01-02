package com.lowcarbon.gui.ui;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;

/**
 * 去除平台立体边缘的下拉框，保留键盘选择与原生弹出列表。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class CampusComboBoxUI extends BasicComboBoxUI {
    /** Swing UI 工厂。 @param component 目标组件 @return 下拉框 UI */
    public static ComponentUI createUI(JComponent component) { return new CampusComboBoxUI(); }

    @Override
    protected JButton createArrowButton() {
        JButton arrow = new JButton(new CampusIcon(CampusIcon.Kind.DOWN, 13, CampusTheme.MUTED));
        arrow.putClientProperty("campus.flat", true);
        arrow.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        arrow.setForeground(CampusTheme.MUTED);
        arrow.setBackground(Color.WHITE);
        return arrow;
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
        g.setColor(Color.WHITE);
        g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
    }
}
