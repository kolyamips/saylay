package kolyamips.saylayglobal.listener;

import kolyamips.saylayglobal.saylayglobal;
import kolyamips.saylayglobal.util.SafeMiniMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class ConnectionListener implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Component JOIN_MARKER = Component.text("[+]", NamedTextColor.GREEN);
    private static final Component QUIT_MARKER = Component.text("[-]", NamedTextColor.RED);
    private final saylayglobal plugin;

    public ConnectionListener(saylayglobal plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String msg = plugin.getMessageService().getJoinMessage(player.getUniqueId());
        
        if (msg != null) {
            event.joinMessage(null);
            Component playerComponent = Component.text(player.getName() + ":");
            Component customMessage = SafeMiniMessage.deserialize(msg.replace("<player>", player.getName()));
            
            Component fullMsg = Component.empty()
                    .append(JOIN_MARKER)
                    .append(Component.text(" "))
                    .append(playerComponent)
                    .append(Component.text(" "))
                    .append(customMessage);
            
            Bukkit.getServer().sendMessage(fullMsg);
        } else if (plugin.getConfig().getBoolean("messages.override-minecraft", true)) {
            String def = plugin.getConfig().getString("messages.default-join");
            if (def != null && !def.isBlank()) {
                event.joinMessage(null);
                Bukkit.getServer().sendMessage(MM.deserialize(def.replace("<player>", player.getName())));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (plugin.getCheckService().isBeingChecked(player.getUniqueId())) {
            plugin.getCheckService().handleQuit(player);
            event.quitMessage(null);
            return;
        }

        String msg = plugin.getMessageService().getQuitMessage(player.getUniqueId());
        if (msg != null) {
            event.quitMessage(null);
            Component playerComponent = Component.text(player.getName() + ":");
            Component customMessage = SafeMiniMessage.deserialize(msg.replace("<player>", player.getName()));
            
            Component fullMsg = Component.empty()
                    .append(QUIT_MARKER)
                    .append(Component.text(" "))
                    .append(playerComponent)
                    .append(Component.text(" "))
                    .append(customMessage);
            
            Bukkit.getServer().sendMessage(fullMsg);
        } else if (plugin.getConfig().getBoolean("messages.override-minecraft", true)) {
            String def = plugin.getConfig().getString("messages.default-quit");
            if (def != null && !def.isBlank()) {
                event.quitMessage(null);
                Bukkit.getServer().sendMessage(MM.deserialize(def.replace("<player>", player.getName())));
            }
        }
    }
}

