package com.afterclass;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

public final class SoloMedia {

    private SoloMedia() {
    }

    public static Path mediaFolder() {
        return Path.of(System.getProperty("user.dir"), "assets", "solo", "media");
    }

    /** Copies a chosen image into assets/solo/media and returns a project-relative path. */
    public static String pickAndImport(Component parent) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose an image");
        chooser.setFileFilter(new FileNameExtensionFilter("Images", "png", "jpg", "jpeg", "gif", "webp"));
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        Path source = chooser.getSelectedFile().toPath();
        String name = source.getFileName().toString().toLowerCase(Locale.ROOT);
        String extension = ".png";
        int dot = name.lastIndexOf('.');
        if (dot >= 0) {
            extension = name.substring(dot);
        }
        try {
            Files.createDirectories(mediaFolder());
            Path target = mediaFolder().resolve(UUID.randomUUID() + extension);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return Path.of("assets", "solo", "media", target.getFileName().toString())
                    .toString()
                    .replace('\\', '/');
        } catch (IOException ex) {
            return null;
        }
    }

    public static Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        Path path = Path.of(relativePath);
        if (!path.isAbsolute()) {
            path = Path.of(System.getProperty("user.dir")).resolve(relativePath);
        }
        return Files.exists(path) ? path : null;
    }

    public static boolean hasImage(String relativePath) {
        return resolve(relativePath) != null;
    }

    public static ImageIcon loadIcon(String relativePath, int maxWidth, int maxHeight) {
        Path path = resolve(relativePath);
        if (path == null) {
            return null;
        }
        try {
            BufferedImage source = ImageIO.read(path.toFile());
            if (source == null) {
                return null;
            }
            double fit = Math.min(maxWidth / (double) source.getWidth(), maxHeight / (double) source.getHeight());
            int width = Math.max(1, (int) Math.round(source.getWidth() * fit));
            int height = Math.max(1, (int) Math.round(source.getHeight() * fit));
            BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = scaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, width, height, null);
            g.dispose();
            return new ImageIcon(scaled);
        } catch (IOException ex) {
            return null;
        }
    }

    public static String shortName(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return "(no image)";
        }
        Path path = Path.of(relativePath);
        return path.getFileName() == null ? relativePath : path.getFileName().toString();
    }
}
