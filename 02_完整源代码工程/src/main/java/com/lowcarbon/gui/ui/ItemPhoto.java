package com.lowcarbon.gui.ui;

import javax.swing.JComponent;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * 居中裁切物品照片；缺图时明确提示，保留真实物品的信息边界。
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public final class ItemPhoto extends JComponent {
    private final BufferedImage image;

    /** 创建照片区域。 @param image 已解码的图片，可为空 */
    public ItemPhoto(BufferedImage image) { this.image = image; }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g.clip(new RoundRectangle2D.Double(0, 0, w, h + 12, 12, 12));
        if (image != null) {
            double scale = Math.max(w / (double) image.getWidth(), h / (double) image.getHeight());
            int iw = (int) Math.ceil(image.getWidth() * scale);
            int ih = (int) Math.ceil(image.getHeight() * scale);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(image, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
        } else {
            g.setColor(new Color(0xEDEFE7));
            g.fillRect(0, 0, w, h);
            new CampusIcon(CampusIcon.Kind.IMAGE, 32, new Color(0x9AA99C)).paintIcon(this, g, w / 2 - 16, h / 2 - 26);
            g.setColor(CampusTheme.MUTED);
            g.setFont(CampusTheme.font(Font.PLAIN, 12));
            String text = "发布者暂未上传照片";
            g.drawString(text, (w - g.getFontMetrics().stringWidth(text)) / 2, h / 2 + 26);
        }
        g.dispose();
    }
}
