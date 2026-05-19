package kolyamips.saylayglobal.service;

import kolyamips.saylayglobal.saylayglobal;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Date;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CheckService {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final saylayglobal plugin;
    private final Map<UUID, ScheduledTask> checkTasks = new ConcurrentHashMap<>();
    private final Set<UUID> checkedPlayers = ConcurrentHashMap.newKeySet();

    public CheckService(saylayglobal plugin) {
        this.plugin = plugin;
    }

    public boolean isBeingChecked(UUID uuid) {
        return checkedPlayers.contains(uuid);
    }

    public void startCheck(Player player) {
        UUID uuid = player.getUniqueId();
        if (checkedPlayers.contains(uuid)) return;

        int duration = plugin.getConfig().getInt("check.duration-seconds", 180);
        checkedPlayers.add(uuid);
        showCheckTitle(player, duration);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 0.5f);

        int[] remaining = {duration};
        ScheduledTask task = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
            Player p = plugin.getServer().getPlayer(uuid);
            if (p == null) {
                t.cancel();
                return;
            }
            if (remaining[0] <= 0) {
                handleTimeout(p);
                t.cancel();
                return;
            }
            showCheckTitle(p, remaining[0]);
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 0.8f);
            remaining[0]--;
        }, 1L, 20L);
        checkTasks.put(uuid, task);
    }

    public void clearCheck(Player player) {
        UUID uuid = player.getUniqueId();
        if (!checkedPlayers.contains(uuid)) return;
        cleanupCheck(uuid);
        player.clearTitle();
        player.sendMessage(MM.deserialize("<gradient:#e0f7fa:#4fc3f7>●</gradient> <dark_gray>» </dark_gray><gray>Проверка завершена"));
    }

    public void handleQuit(Player player) {
        UUID uuid = player.getUniqueId();
        if (!checkedPlayers.contains(uuid)) return;
        
        String reason = plugin.getConfig().getString("check.reasons.quit", "&cУход от проверки (вечный бан)");
        executeBan(player, reason, null);
        cleanupCheck(uuid);
    }

    private void handleTimeout(Player player) {
        String reason = plugin.getConfig().getString("check.reasons.timeout", "&cВремя на проверку истекло");
        int banDays = plugin.getConfig().getInt("check.ban-days", 666);
        Date expiry = new Date(System.currentTimeMillis() + (long) banDays * 24 * 60 * 60 * 1000);
        
        executeBan(player, reason, expiry);
        cleanupCheck(player.getUniqueId());
    }

    @SuppressWarnings("deprecation")
    private void executeBan(Player player, String reason, Date expiry) {
        // LiteBans support
        if (Bukkit.getPluginManager().isPluginEnabled("LiteBans")) {
            String time = (expiry == null) ? "permanent" : (plugin.getConfig().getInt("check.ban-days", 666) + "d");
            String cmd = String.format("ban %s %s --reason:%s", player.getName(), time, reason);
            Bukkit.getScheduler().runTask(plugin, () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd));
            return;
        }

        // Standard Bukkit API (Compatible with all versions)
        plugin.getServer().getBanList(org.bukkit.BanList.Type.NAME).addBan(player.getName(), reason, expiry, "Console");
        Bukkit.getScheduler().runTask(plugin, () -> player.kick(MM.deserialize("<red>" + reason)));
    }

    private void cleanupCheck(UUID uuid) {
        checkedPlayers.remove(uuid);
        ScheduledTask task = checkTasks.remove(uuid);
        if (task != null) task.cancel();
    }

    public void shutdown() {
        checkTasks.values().forEach(ScheduledTask::cancel);
        checkTasks.clear();
        checkedPlayers.clear();
    }

    private void showCheckTitle(Player player, int seconds) {
        String titleStr = plugin.getConfig().getString("check.title", "<#ef5350><b>ПРОВЕРКА НА ЧИТЫ</b>");
        String subtitleStr = plugin.getConfig().getString("check.subtitle", "<gray>Осталось: <red><time>с <dark_gray>| <white>ВЫ НЕ МОЖЕТЕ ВЫЙТИ ИЗ ИГРЫ");
        
        player.showTitle(Title.title(
                MM.deserialize(titleStr),
                MM.deserialize(subtitleStr.replace("<time>", String.valueOf(seconds))),
                Title.Times.times(Duration.ZERO, Duration.ofSeconds(2), Duration.ZERO)
        ));
    }
}

