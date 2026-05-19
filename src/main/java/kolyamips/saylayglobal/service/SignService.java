package kolyamips.saylayglobal.service;

import kolyamips.saylayglobal.saylayglobal;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class SignService {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final saylayglobal plugin;
    private final File dataFile;
    private final NamespacedKey signFeatherKey;
    private final NamespacedKey signColorKey;
    private final NamespacedKey signedItemKey;
    private final NamespacedKey signedByKey;
    private final Map<String, SignColor> colorsById = new LinkedHashMap<>();
    private final Map<UUID, SignColor> activeColors = new ConcurrentHashMap<>();

    public SignService(saylayglobal plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "signs.yml");
        this.signFeatherKey = new NamespacedKey(plugin, "sign_feather");
        this.signColorKey = new NamespacedKey(plugin, "sign_color");
        this.signedItemKey = new NamespacedKey(plugin, "signed_item");
        this.signedByKey = new NamespacedKey(plugin, "signed_by");
        registerColors();
    }

    public void load() {
        activeColors.clear();
        if (!dataFile.exists()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFile);
        var section = config.getConfigurationSection("active-colors");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            try {
                SignColor color = deserializeColor(section.getString(key));
                if (color != null) activeColors.put(UUID.fromString(key), color);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void save() {
        YamlConfiguration config = new YamlConfiguration();
        activeColors.forEach((uuid, color) -> config.set("active-colors." + uuid, color.storageKey()));
        try {
            if (!dataFile.getParentFile().exists()) dataFile.getParentFile().mkdirs();
            config.save(dataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().error("Failed to save signs.yml", e);
        }
    }

    private void saveAsync() {
        plugin.getServer().getAsyncScheduler().runNow(plugin, task -> save());
    }

    public void registerColor(String id, String name, String hex) {
        SignColor color = parseHexColor(hex);
        if (color != null) {
            colorsById.put(id, new SignColor(id, name, color.hex(), color.textColor(), color.red(), color.green(), color.blue()));
        }
    }

    private void registerColors() {
        registerColor("red", "Красный", "#ff5252");
        registerColor("orange", "Оранжевый", "#ff9800");
        registerColor("yellow", "Желтый", "#ffee58");
        registerColor("lime", "Лаймовый", "#66ff66");
        registerColor("aqua", "Бирюзовый", "#26c6da");
        registerColor("blue", "Синий", "#42a5f5");
        registerColor("purple", "Фиолетовый", "#ab47bc");
        registerColor("pink", "Розовый", "#ff77c8");
    }

    public SignColor getActiveColor(UUID uuid) {
        return activeColors.get(uuid);
    }

    public void activateColor(Player player, SignColor color) {
        activeColors.put(player.getUniqueId(), color);
        saveAsync();
    }

    public double getChancePercent(Player player) {
        String perm = plugin.getConfig().getString("sign.plus-permission", "saylayglobal.sign.plus");
        double chance;
        if (player.hasPermission(perm)) {
            chance = plugin.getConfig().getDouble("sign.plus-chance-percent", 10.0);
        } else {
            chance = plugin.getConfig().getDouble("sign.chance-percent", 5.0);
        }
        return Math.max(0, Math.min(100, chance));
    }

    public boolean roll(Player player) {
        return ThreadLocalRandom.current().nextDouble(100.0) < getChancePercent(player);
    }

    public Reward createRandomReward() {
        var random = ThreadLocalRandom.current();
        SignColor color = createRgbColor(random.nextInt(256), random.nextInt(256), random.nextInt(256));
        return new Reward(color, createFeather(color));
    }

    private ItemStack createFeather(SignColor color) {
        ItemStack item = new ItemStack(Material.FEATHER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MM.deserialize("<gradient:#e0f7fa:#4fc3f7>Перо</gradient> <" + color.hex() + ">" + color.hex() + "</" + color.hex() + ">"));
            meta.lore(List.of(
                MM.deserialize("<gray>Держите в правой руке, чтобы писать цветом пера"),
                MM.deserialize("<gray>Используйте для подписи, чтобы подпись была цветной"),
                MM.deserialize("<gray>RGB: <" + color.hex() + ">" + color.rgbText() + "</" + color.hex() + ">")
            ));
            meta.setEnchantmentGlintOverride(true);
            var pdc = meta.getPersistentDataContainer();
            pdc.set(signFeatherKey, PersistentDataType.BOOLEAN, true);
            pdc.set(signColorKey, PersistentDataType.STRING, color.storageKey());
            item.setItemMeta(meta);
        }
        return item;
    }

    public void signItem(ItemStack item, String signerName, SignColor color) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            List<Component> lore = meta.lore();
            if (lore == null) lore = new ArrayList<>();
            else lore = new ArrayList<>(lore);
            
            String colorTag = (color != null) ? "<" + color.hex() + ">" : "<gray>";
            lore.add(MM.deserialize(colorTag + "Подписано: " + signerName));
            
            meta.lore(lore);
            var pdc = meta.getPersistentDataContainer();
            pdc.set(signedItemKey, PersistentDataType.BOOLEAN, true);
            pdc.set(signedByKey, PersistentDataType.STRING, signerName);
            item.setItemMeta(meta);
        }
    }

    public SignColor getFeatherColor(ItemStack item) {
        if (item == null || item.getType() != Material.FEATHER || !item.hasItemMeta()) return null;
        var pdc = item.getItemMeta().getPersistentDataContainer();
        String key = pdc.get(signColorKey, PersistentDataType.STRING);
        return deserializeColor(key);
    }

    private SignColor deserializeColor(String key) {
        if (key == null || key.isBlank()) return null;
        SignColor color = colorsById.get(key);
        if (color != null) return color;
        return parseHexColor(key);
    }

    private SignColor createRgbColor(int r, int g, int b) {
        String hex = String.format("#%02x%02x%02x", r, g, b);
        return new SignColor(hex, "RGB", hex, TextColor.color(r, g, b), r, g, b);
    }

    private SignColor parseHexColor(String hex) {
        if (hex == null || hex.length() != 7 || hex.charAt(0) != '#') return null;
        try {
            int val = Integer.parseInt(hex.substring(1), 16);
            int r = (val >> 16) & 0xFF;
            int g = (val >> 8) & 0xFF;
            int b = val & 0xFF;
            String cleanHex = hex.toLowerCase(Locale.ROOT);
            return new SignColor(cleanHex, "RGB", cleanHex, TextColor.color(r, g, b), r, g, b);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public record Reward(SignColor color, ItemStack item) {}

    public record SignColor(String id, String name, String hex, TextColor textColor, int red, int green, int blue) {
        public String storageKey() { return hex; }
        public String rgbText() { return red + ", " + green + ", " + blue; }
    }
}

