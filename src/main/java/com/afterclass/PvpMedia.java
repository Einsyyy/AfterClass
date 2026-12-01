package com.afterclass;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;

/**
 * PVP images are stored as data URLs inside the lobby JSON so every device can show them.
 */
public final class PvpMedia {

    private static final int ENCODE_MAX = 640;

    private PvpMedia() {
    }

    public static boolean hasImage(String data) {
        return data != null && !data.isBlank() && data.startsWith("data:image");
    }

    public static String shortName(String data) {
        if (!hasImage(data)) {
            return "(none)";
        }
        return "[image]";
    }

    /** Opens a file picker and returns a compact data URL, or null if cancelled/failed. */
    public static String pickAndEncode(Component parent) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose an image");
        chooser.setFileFilter(new FileNameExtensionFilter("Images", "png", "jpg", "jpeg", "gif", "webp"));
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        Path source = chooser.getSelectedFile().toPath();
        try {
            BufferedImage sourceImage = ImageIO.read(source.toFile());
            if (sourceImage == null) {
                return null;
            }
            BufferedImage scaled = scale(sourceImage, ENCODE_MAX, ENCODE_MAX);
            boolean png = prefersPng(source.getFileName().toString());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            String mime = png ? "image/png" : "image/jpeg";
            if (!ImageIO.write(scaled, png ? "png" : "jpg", out)) {
                ImageIO.write(scaled, "png", out);
                mime = "image/png";
            }
            String base64 = Base64.getEncoder().encodeToString(out.toByteArray());
            return "data:" + mime + ";base64," + base64;
        } catch (IOException ex) {
            return null;
        }
    }

    public static ImageIcon loadIcon(String data, int maxWidth, int maxHeight) {
        BufferedImage source = decode(data);
        if (source == null) {
            return null;
        }
        BufferedImage scaled = scale(source, maxWidth, maxHeight);
        return new ImageIcon(scaled);
    }

    private static BufferedImage decode(String data) {
        if (!hasImage(data)) {
            return null;
        }
        int comma = data.indexOf(',');
        if (comma < 0 || comma + 1 >= data.length()) {
            return null;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(data.substring(comma + 1));
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IllegalArgumentException | IOException ex) {
            return null;
        }
    }

    private static BufferedImage scale(BufferedImage source, int maxWidth, int maxHeight) {
        double fit = Math.min(1.0, Math.min(maxWidth / (double) source.getWidth(), maxHeight / (double) source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * fit));
        int height = Math.max(1, (int) Math.round(source.getHeight() * fit));
        if (width == source.getWidth() && height == source.getHeight()) {
            return source;
        }
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return scaled;
    }

    private static boolean prefersPng(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        return lower.endsWith(".png") || lower.endsWith(".gif") || lower.endsWith(".webp");
    }
}
