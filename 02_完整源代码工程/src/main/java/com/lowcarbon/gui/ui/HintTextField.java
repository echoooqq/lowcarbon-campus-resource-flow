package com.lowcarbon.gui.ui;

import javax.swing.JTextField;
import java.awt.*;

/**
 * 保留原生输入行为的提示输入框，提示文字不参与业务查询。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class HintTextField extends JTextField {
    private static final long serialVersionUID = 1L;
    private final String hint;

    /** 创建带提示的文本框。 @param hint 提示文案 @param columns 列数 */
    public HintTextField(String hint, int columns) {
        super(columns);
        this.hint = hint;
        getAccessibleContext().setAccessibleName(hint);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getText().isEmpty() && !hasFocus()) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(CampusTheme.MUTED);
            g.setFont(getFont());
            Insets insets = getInsets();
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(hint, insets.left, (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            g.dispose();
        }
    }
}
