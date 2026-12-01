package com.afterclass;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class CharacterAssets {

    public static final int INDIVIDUAL_PRICE = 5;

    public record AssetItem(String part, String fileName, String relativeKey, Path path, boolean free) {
        public String label() {
            return part + " / " + fileName;
        }
    }

    private static final Map<String, List<AssetItem>> FREE_CACHE = new LinkedHashMap<>();
    private static final Map<String, List<AssetItem>> PAID_CACHE = new LinkedHashMap<>();

    private CharacterAssets() {
    }

    public static Path root() {
        return Path.of(System.getProperty("user.dir"), "assets", "character");
    }

    public static Path freePart(String part) {
        return root().resolve("free").resolve(part);
    }

    public static Path paidPart(String part) {
        return root().resolve("paid").resolve(part);
    }

    public static boolean isImage(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg");
    }

    public static List<Path> listImages(Path folder) {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(CharacterAssets::isImage)
                    .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .toList();
        } catch (IOException ex) {
            return List.of();
        }
    }

    public static List<AssetItem> listFree(String part) {
        List<AssetItem> cached = FREE_CACHE.get(part);
        if (cached != null) {
            return cached;
        }
        List<AssetItem> items = new ArrayList<>();
        for (Path file : listImages(freePart(part))) {
            String name = file.getFileName().toString();
            items.add(new AssetItem(part, name, "free/" + part + "/" + name, file, true));
        }
        List<AssetItem> frozen = List.copyOf(items);
        FREE_CACHE.put(part, frozen);
        return frozen;
    }

    public static List<AssetItem> listPaidIndividuals(String part) {
        List<AssetItem> cached = PAID_CACHE.get(part);
        if (cached != null) {
            return cached;
        }
        List<AssetItem> items = new ArrayList<>();
        for (Path file : listImages(paidPart(part))) {
            String name = file.getFileName().toString();
            items.add(new AssetItem(part, name, "paid/" + part + "/" + name, file, false));
        }
        List<AssetItem> frozen = List.copyOf(items);
        PAID_CACHE.put(part, frozen);
        return frozen;
    }

    public static List<AssetItem> listAllPaidIndividuals() {
        List<AssetItem> items = new ArrayList<>();
        for (String part : CharacterLook.PARTS) {
            items.addAll(listPaidIndividuals(part));
        }
        return items;
    }

    /** Image paths for a shop item_key (paid/free file). Old set purchases have no files. */
    public static List<Path> pathsForShopKey(String itemKey) {
        List<Path> paths = new ArrayList<>();
        if (itemKey == null || itemKey.isBlank() || itemKey.startsWith("set:")) {
            return paths;
        }
        Path file = root().resolve(Path.of(itemKey));
        if (Files.exists(file)) {
            paths.add(file);
        }
        return paths;
    }

    /** Resolves a free or paid asset path. */
    public static Path resolveAnyFile(String part, String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        Path free = freePart(part).resolve(fileName);
        if (Files.exists(free)) {
            return free;
        }
        Path paid = paidPart(part).resolve(fileName);
        if (Files.exists(paid)) {
            return paid;
        }
        return null;
    }

    /** Only free assets or paid assets the user owns. */
    public static Path resolveEquippableFile(String part, String fileName, int userId) {
        return resolveEquippableFile(part, fileName, ShopInventory.ownedKeys(userId));
    }

    public static Path resolveEquippableFile(String part, String fileName, Set<String> owned) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        Path free = freePart(part).resolve(fileName);
        if (Files.exists(free)) {
            return free;
        }
        Path paid = paidPart(part).resolve(fileName);
        if (Files.exists(paid) && owned.contains("paid/" + part + "/" + fileName)) {
            return paid;
        }
        return null;
    }

    public static boolean isEquippable(String part, String fileName, int userId) {
        return resolveEquippableFile(part, fileName, userId) != null;
    }

    /** Files the user can equip in Customize (free + owned paid items). */
    public static List<Path> listEquippableFiles(String part, int userId) {
        Set<String> owned = ShopInventory.ownedKeys(userId);
        Map<String, Path> files = new LinkedHashMap<>();
        for (AssetItem item : listFree(part)) {
            files.put(item.fileName(), item.path());
        }
        for (AssetItem item : listPaidIndividuals(part)) {
            if (owned.contains(item.relativeKey())) {
                files.put(item.fileName(), item.path());
            }
        }
        return files.values().stream()
                .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                .toList();
    }
}
