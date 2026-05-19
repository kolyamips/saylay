package kolyamips.saylayglobal.service;

import kolyamips.saylayglobal.saylayglobal;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MessageService {
    private final saylayglobal plugin;
    private final File dataFile;
    private final Map<UUID, String> joinMessages = new ConcurrentHashMap<>();
    private final Map<UUID, String> quitMessages = new ConcurrentHashMap<>();

    public MessageService(saylayglobal plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "messages.yml");
    }

    public void load() {
        joinMessages.clear();
        quitMessages.clear();
        if (!dataFile.exists()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFile);
        var joinSection = config.getConfigurationSection("join");
        if (joinSection != null) {
            for (String key : joinSection.getKeys(false)) {
                try {
                    joinMessages.put(UUID.fromString(key), joinSection.getString(key));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        var quitSection = config.getConfigurationSection("quit");
        if (quitSection != null) {
            for (String key : quitSection.getKeys(false)) {
                try {
                    quitMessages.put(UUID.fromString(key), quitSection.getString(key));
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    public void save() {
        YamlConfiguration config = new YamlConfiguration();
        joinMessages.forEach((uuid, msg) -> config.set("join." + uuid, msg));
        quitMessages.forEach((uuid, msg) -> config.set("quit." + uuid, msg));
        try {
            dataFile.getParentFile().mkdirs();
            config.save(dataFile);
        } catch (IOException e) {
            plugin.getSLF4JLogger().error("Failed to save messages.yml", e);
        }
    }

    private void saveAsync() {
        plugin.getServer().getAsyncScheduler().runNow(plugin, task -> save());
    }

    public void setJoinMessage(UUID uuid, String message) {
        joinMessages.put(uuid, message);
        saveAsync();
    }

    public void setQuitMessage(UUID uuid, String message) {
        quitMessages.put(uuid, message);
        saveAsync();
    }

    public String getJoinMessage(UUID uuid) {
        return joinMessages.get(uuid);
    }

    public String getQuitMessage(UUID uuid) {
        return quitMessages.get(uuid);
    }
}


