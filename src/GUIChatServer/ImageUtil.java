// java
package GUIChatServer;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

public final class ImageUtil {
    private ImageUtil() {}

    public static ImageIcon scaleIconToMaxWidth(Icon icon, int maxWidth) {
        if (icon == null) return null;

        // Render icon to BufferedImage if it's not already an ImageIcon
        Image srcImg;
        if (icon instanceof ImageIcon) {
            srcImg = ((ImageIcon) icon).getImage();
        } else {
            int w = Math.max(1, icon.getIconWidth());
            int h = Math.max(1, icon.getIconHeight());
            BufferedImage tmp = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = tmp.createGraphics();
            icon.paintIcon(null, g, 0, 0);
            g.dispose();
            srcImg = tmp;
        }

        int w = srcImg.getWidth(null);
        int h = srcImg.getHeight(null);
        if (w <= 0 || h <= 0) return new ImageIcon(srcImg);

        if (w <= maxWidth) {
            return new ImageIcon(srcImg);
        }

        double scale = (double) maxWidth / (double) w;
        int newW = Math.max(1, (int) Math.round(w * scale));
        int newH = Math.max(1, (int) Math.round(h * scale));

        BufferedImage scaled = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = scaled.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(srcImg, 0, 0, newW, newH, null);
        g2.dispose();

        return new ImageIcon(scaled);
    }
}
