package com.lowcarbon.gui.ui;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;

/**
 * 统一业务表格：宽松行高、交替行色、状态标签、空数据提示与完整内容提示。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class CampusTable extends JTable {
    private String emptyText = "暂无记录，发布或参与一次流转，让闲置物品重新出发";

    /** 创建只读业务表格。 @param model 业务数据模型 */
    public CampusTable(TableModel model) {
        super(model);
        setRowHeight(44);
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 0));
        setSelectionBackground(CampusTheme.PALE);
        setSelectionForeground(CampusTheme.GREEN);
        setBackground(Color.WHITE);
        setFillsViewportHeight(true);
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setPreferredSize(new Dimension(0, 42));
        getTableHeader().setDefaultRenderer((table, value, selected, focus, row, col) -> {
            JLabel label = new JLabel(String.valueOf(value));
            label.setOpaque(true);
            label.setBackground(new Color(0xEDF3EF));
            label.setForeground(CampusTheme.MUTED);
            label.setFont(CampusTheme.font(Font.BOLD, 12));
            label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
            return label;
        });
        setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                            boolean focus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected,
                        focus, row, column);
                label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
                label.setBackground(selected ? CampusTheme.PALE
                        : row % 2 == 0 ? Color.WHITE : new Color(0xF8FAF8));
                label.setForeground(selected ? CampusTheme.GREEN : CampusTheme.INK);
                String text = value == null ? "" : value.toString();
                if (text.equals("在售") || text.equals("已完成") || text.equals("已成交")) {
                    label.setForeground(CampusTheme.GREEN);
                } else if (text.contains("待确认") || text.contains("已预订") || text.equals("已同意")) {
                    label.setForeground(new Color(0xAC782D));
                }
                label.setToolTipText(text.isEmpty() ? null : text);
                return label;
            }
        });
    }

    /** 更新空列表说明。 @param text 提示文字 */
    public void setEmptyText(String text) {
        emptyText = text;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getRowCount() == 0) {
            graphics.setColor(CampusTheme.MUTED);
            graphics.setFont(CampusTheme.font(Font.PLAIN, 13));
            FontMetrics metrics = graphics.getFontMetrics();
            graphics.drawString(emptyText, Math.max(16, (getWidth() - metrics.stringWidth(emptyText)) / 2),
                    Math.max(65, getHeight() / 2));
        }
    }
}
