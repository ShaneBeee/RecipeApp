package com.github.shanebeee.recipeapp;

import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URL;

/**
 * Sets the application dock / taskbar icon.
 *
 * Priority:
 *   1. icon.png at src/main/resources/com/github/shanebeee/recipeapp/icon.png
 *   2. Programmatically drawn icon (frying pan illustration using AWT shapes)
 *
 * To replace with a real icon: drop a 1024×1024 PNG at the path above.
 */
public class AppIcon {

    private AppIcon() {}

    public static void apply(Stage stage) {
        Image fxIcon = loadFxFromResources();

        if (fxIcon != null) {
            stage.getIcons().add(fxIcon);
            setDockIconAwtFromFx(fxIcon);
        } else {
            BufferedImage awtIcon = drawAwtIcon(512);
            stage.getIcons().add(bufferedImageToFxImage(awtIcon));
            setDockIconAwt(awtIcon);
        }
    }

    // -------------------------------------------------------------------------
    // Load icon.png from resources (optional custom icon)
    // -------------------------------------------------------------------------

    private static Image loadFxFromResources() {
        try {
            URL url = AppIcon.class.getResource(
                    "/com/github/shanebeee/recipeapp/icon.png");
            if (url == null) return null;
            try (InputStream is = url.openStream()) {
                // Load the raw image
                BufferedImage raw = ImageIO.read(is);
                if (raw == null) return null;

                // Add macOS-style padding: scale content to ~80% and center it
                // This matches Apple HIG — icons shouldn't bleed to the edge
                int size    = Math.max(raw.getWidth(), raw.getHeight());
                int padded  = (int)(size * 1.25);  // canvas is 25% larger than content
                int offset  = (padded - size) / 2;

                BufferedImage canvas = new BufferedImage(padded, padded, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = canvas.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                // Transparent background
                g.setComposite(AlphaComposite.Clear);
                g.fillRect(0, 0, padded, padded);
                g.setComposite(AlphaComposite.SrcOver);
                // Draw the icon centered with padding
                g.drawImage(raw, offset, offset, size, size, null);
                g.dispose();

                // Convert to JavaFX Image
                return bufferedImageToFxImage(canvas);
            }
        } catch (Exception e) {
            return null;
        }
    }

    // -------------------------------------------------------------------------
    // Draw the icon using AWT shapes — no emoji, no font dependency
    // -------------------------------------------------------------------------

    private static BufferedImage drawAwtIcon(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,         RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,    RenderingHints.VALUE_STROKE_PURE);

        double arc = s * 0.22;

        // ── Rounded square background ──
        RoundRectangle2D bg = new RoundRectangle2D.Double(0, 0, s, s, arc, arc);
        g.setClip(bg);

        // Dark warm gradient background
        GradientPaint bgPaint = new GradientPaint(
                0, 0,    new java.awt.Color(0x3d, 0x22, 0x15),
                s, s,    new java.awt.Color(0x1a, 0x12, 0x0e)
        );
        g.setPaint(bgPaint);
        g.fill(bg);

        // Warm radial glow
        RadialGradientPaint glow = new RadialGradientPaint(
                new Point2D.Float(s * 0.5f, s * 0.52f), s * 0.52f,
                new float[]{0f, 1f},
                new java.awt.Color[]{
                        new java.awt.Color(0xe0, 0x70, 0x28, 55),
                        new java.awt.Color(0x1a, 0x12, 0x0e, 0)
                }
        );
        g.setPaint(glow);
        g.fillOval(0, (int)(s * 0.05), s, s);

        g.setClip(null);

        // ── Orange border ring ──
        g.setColor(new java.awt.Color(0xe0, 0x60, 0x30, 200));
        g.setStroke(new BasicStroke(s * 0.022f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Double(
                s * 0.022, s * 0.022, s * 0.956, s * 0.956, arc * 0.93, arc * 0.93));

        // ── Frying pan illustration ──
        g.setClip(bg);
        drawPan(g, s);

        g.dispose();
        return img;
    }

    /**
     * Draws a simple, clean frying pan centered in the icon.
     * All coordinates are proportional to icon size s.
     */
    private static void drawPan(Graphics2D g, int s) {
        // Colors
        java.awt.Color panBody    = new java.awt.Color(0xf0, 0xd0, 0xa0);   // warm cream/tan
        java.awt.Color panShine   = new java.awt.Color(0xff, 0xf0, 0xd8, 120);
        java.awt.Color panShadow  = new java.awt.Color(0xa0, 0x78, 0x48, 160);
        java.awt.Color handleCol  = new java.awt.Color(0xd0, 0xb0, 0x80);
        java.awt.Color handleDark = new java.awt.Color(0x90, 0x68, 0x38);
        java.awt.Color rimCol     = new java.awt.Color(0xe0, 0x60, 0x30);    // terracotta accent

        // ── Pan bowl (ellipse) ──
        double panX  = s * 0.14;
        double panY  = s * 0.32;
        double panW  = s * 0.66;
        double panH  = s * 0.42;

        // Shadow beneath pan
        g.setColor(new java.awt.Color(0, 0, 0, 60));
        g.fillOval((int)(panX + s*0.02), (int)(panY + panH*0.55),
                   (int)(panW * 0.96), (int)(panH * 0.55));

        // Pan body
        g.setColor(panBody);
        g.fillOval((int) panX, (int) panY, (int) panW, (int) panH);

        // Inner pan surface (slightly darker)
        g.setColor(new java.awt.Color(0xd8, 0xb8, 0x88));
        g.fillOval((int)(panX + panW*0.1), (int)(panY + panH*0.18),
                   (int)(panW * 0.80), (int)(panH * 0.68));

        // Shine highlight
        g.setColor(panShine);
        g.fillOval((int)(panX + panW*0.18), (int)(panY + panH*0.15),
                   (int)(panW * 0.36), (int)(panH * 0.28));

        // Pan rim
        g.setColor(rimCol);
        g.setStroke(new BasicStroke(s * 0.022f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawOval((int) panX, (int) panY, (int) panW, (int) panH);

        // ── Handle ──
        // Handle base attaches to the right side of the pan
        double hx1 = panX + panW * 0.88;
        double hy1 = panY + panH * 0.46;
        double hx2 = s * 0.92;
        double hy2 = s * 0.40;

        // Handle shadow
        g.setColor(handleDark);
        g.setStroke(new BasicStroke(s * 0.072f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(hx1, hy1 + s*0.014, hx2, hy2 + s*0.014));

        // Handle body
        g.setColor(handleCol);
        g.setStroke(new BasicStroke(s * 0.065f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(hx1, hy1, hx2, hy2));

        // Handle highlight
        g.setColor(new java.awt.Color(0xff, 0xf0, 0xd8, 130));
        g.setStroke(new BasicStroke(s * 0.022f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(hx1, hy1 - s*0.012, hx2 - s*0.01, hy2 - s*0.015));

        // Handle rim cap
        g.setColor(rimCol);
        g.setStroke(new BasicStroke(s * 0.018f));
        g.drawOval((int)(hx2 - s*0.028), (int)(hy2 - s*0.028),
                   (int)(s * 0.056), (int)(s * 0.056));

        // ── Egg in the pan ──
        drawEgg(g, s, panX, panY, panW, panH);
    }

    private static void drawEgg(Graphics2D g, int s,
                                 double panX, double panY,
                                 double panW, double panH) {
        // Egg white
        double ewX = panX + panW * 0.22;
        double ewY = panY + panH * 0.28;
        double ewW = panW * 0.50;
        double ewH = panH * 0.44;

        g.setColor(new java.awt.Color(0xff, 0xf8, 0xee, 230));
        g.fillOval((int) ewX, (int) ewY, (int) ewW, (int) ewH);

        // Egg white edge
        g.setColor(new java.awt.Color(0xe8, 0xd8, 0xb8, 120));
        g.setStroke(new BasicStroke(s * 0.010f));
        g.drawOval((int) ewX, (int) ewY, (int) ewW, (int) ewH);

        // Yolk
        double ykX = ewX + ewW * 0.30;
        double ykY = ewY + ewH * 0.20;
        double ykD = ewW * 0.40;

        // Yolk shadow
        g.setColor(new java.awt.Color(0xc0, 0x60, 0x00, 80));
        g.fillOval((int)(ykX + ykD*0.05), (int)(ykY + ykD*0.55),
                   (int)(ykD * 0.90), (int)(ykD * 0.45));

        // Yolk body
        RadialGradientPaint yolkGrad = new RadialGradientPaint(
                new Point2D.Float((float)(ykX + ykD * 0.38f), (float)(ykY + ykD * 0.35f)),
                (float)(ykD * 0.52f),
                new float[]{0f, 0.6f, 1f},
                new java.awt.Color[]{
                        new java.awt.Color(0xff, 0xe0, 0x40),
                        new java.awt.Color(0xf0, 0xa0, 0x10),
                        new java.awt.Color(0xd0, 0x70, 0x00)
                }
        );
        g.setPaint(yolkGrad);
        g.fillOval((int) ykX, (int) ykY, (int) ykD, (int) ykD);

        // Yolk highlight
        g.setColor(new java.awt.Color(0xff, 0xf8, 0xaa, 160));
        g.fillOval((int)(ykX + ykD*0.2), (int)(ykY + ykD*0.1),
                   (int)(ykD * 0.32), (int)(ykD * 0.22));
    }

    // -------------------------------------------------------------------------
    // macOS Dock icon
    // -------------------------------------------------------------------------

    private static void setDockIconAwt(BufferedImage icon) {
        try {
            if (!Taskbar.isTaskbarSupported()) return;
            Taskbar taskbar = Taskbar.getTaskbar();
            if (taskbar.isSupported(Taskbar.Feature.ICON_IMAGE)) {
                taskbar.setIconImage(icon);
            }
        } catch (Exception ignored) {}
    }

    private static void setDockIconAwtFromFx(Image fxImage) {
        try {
            BufferedImage bi = fxImageToBufferedImage(fxImage);
            if (bi != null) setDockIconAwt(bi);
        } catch (Exception ignored) {}
    }

    // -------------------------------------------------------------------------
    // Image conversion helpers
    // -------------------------------------------------------------------------

    private static Image bufferedImageToFxImage(BufferedImage bi) {
        WritableImage fx = new WritableImage(bi.getWidth(), bi.getHeight());
        PixelWriter pw = fx.getPixelWriter();
        for (int y = 0; y < bi.getHeight(); y++)
            for (int x = 0; x < bi.getWidth(); x++)
                pw.setArgb(x, y, bi.getRGB(x, y));
        return fx;
    }

    private static BufferedImage fxImageToBufferedImage(Image fxImage) {
        int w = (int) fxImage.getWidth();
        int h = (int) fxImage.getHeight();
        BufferedImage bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        var pr = fxImage.getPixelReader();
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                bi.setRGB(x, y, pr.getArgb(x, y));
        return bi;
    }
}
