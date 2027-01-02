package com.lowcarbon.gui.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;

/**
 * 登录与注册共用的双栏布局和矢量校园插画。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class AuthLayout {
    private AuthLayout() { }

    /** 构建认证页。 @param target 页面 @param title 标题 @param hint 说明 @return 表单容器 */
    public static JPanel build(JPanel target, String title, String hint) {
        target.setLayout(new GridLayout(1, 2));
        target.add(new WelcomeArt());
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Color.WHITE);
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(350, 450));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 16, 0);
        JLabel eyebrow = new JLabel("LOWCARBON  /  CAMPUS");
        eyebrow.setForeground(CampusTheme.GREEN);
        eyebrow.setFont(CampusTheme.font(Font.BOLD, 12));
        form.add(eyebrow, gbc);
        gbc.gridy++;
        form.add(CampusTheme.heading(title, hint), gbc);
        right.add(form);
        target.add(right);
        return form;
    }

    /** 添加带标签的输入框。 @param form 表单 @param row 行号 @param label 标签 @param field 输入框 */
    public static void field(JPanel form, int row, String label, JTextField field) {
        JPanel group = new JPanel(new BorderLayout(0, 7));
        group.setOpaque(false);
        JLabel name = new JLabel(label);
        name.setLabelFor(field);
        group.add(name, BorderLayout.NORTH);
        field.setPreferredSize(new Dimension(350, 43));
        group.add(field, BorderLayout.CENTER);
        add(form, row, group);
    }

    /** 添加一个通栏组件。 @param form 表单 @param row 行号 @param component 组件 */
    public static void add(JPanel form, int row, Component component) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 14, 0);
        form.add(component, gbc);
    }

    /** 纯 Swing 绘制，无外部图片依赖。 */
    private static final class WelcomeArt extends JPanel {
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double scale = Math.min(getWidth() / 600.0, getHeight() / 780.0);
            g.setColor(CampusTheme.BRAND_DARK);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.translate((getWidth() - 600 * scale) / 2, (getHeight() - 780 * scale) / 2);
            g.scale(scale, scale);
            g.setColor(new Color(0x214E3D));
            g.fillOval(270, -160, 510, 510);
            g.fillOval(-240, 540, 530, 530);
            g.setColor(new Color(0xB9D7AE));
            g.setFont(CampusTheme.font(Font.BOLD, 18));
            g.drawString("LC  /  低碳校园", 64, 80);
            g.setColor(Color.WHITE);
            g.setFont(CampusTheme.font(Font.BOLD, 39));
            g.drawString("让闲置，", 64, 171);
            g.drawString("遇见新的日常。", 64, 231);
            g.setColor(new Color(0xB9CEC2));
            g.setFont(CampusTheme.font(Font.PLAIN, 15));
            g.drawString("一本书、一份心意、一次资源的新生。", 66, 279);
            g.drawString("在校园里，让每一次流转都更有价值。", 66, 305);
            // 用书本与新芽表达校园循环；全部是项目自有的几何图形。
            g.setColor(new Color(0x2D5E49));
            g.fillOval(131, 374, 325, 245);
            g.setColor(new Color(0x122F27));
            g.fillOval(143, 591, 315, 24);
            g.setColor(new Color(0xE9C77D));
            g.fillRoundRect(176, 536, 244, 43, 12, 12);
            g.setColor(new Color(0xF6EDDA));
            g.fillRoundRect(188, 541, 232, 28, 7, 7);
            g.setColor(new Color(0x7EAF8B));
            g.fillRoundRect(153, 493, 245, 44, 10, 10);
            g.setColor(new Color(0xDFEEDD));
            g.fillRoundRect(165, 500, 224, 27, 7, 7);
            g.setColor(new Color(0xB9D7AE));
            g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(289, 491, 289, 421);
            AffineTransform transform = g.getTransform();
            g.rotate(-0.5, 288, 443);
            g.fillOval(231, 410, 58, 28);
            g.setTransform(transform);
            g.rotate(0.5, 290, 420);
            g.fillOval(291, 389, 62, 30);
            g.setTransform(transform);
            g.setColor(new Color(0xE9C77D));
            g.fillOval(421, 401, 13, 13);
            g.fillOval(133, 454, 8, 8);
            g.setColor(new Color(0xB9CEC2));
            g.setFont(CampusTheme.font(Font.PLAIN, 13));
            g.drawString("发现闲置   /   安心流转   /   积累绿色足迹", 66, 692);
            g.drawString("校园资源循环流转平台", 66, 724);
            g.dispose();
        }
    }
}
