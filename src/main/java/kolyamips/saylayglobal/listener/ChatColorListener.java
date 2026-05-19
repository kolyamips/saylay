package kolyamips.saylayglobal.listener;

import io.papermc.paper.event.player.AsyncChatEvent;
import kolyamips.saylayglobal.saylayglobal;
import kolyamips.saylayglobal.service.SignService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

public final class ChatColorListener implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final saylayglobal plugin;

    public ChatColorListener(saylayglobal plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();

        if (hand.getType() == Material.FEATHER) {
            SignService.SignColor color = plugin.getSignService().getFeatherColor(hand);
            if (color != null) {
                // Get the plain text message to re-serialize it with color
                String plainText = PlainTextComponentSerializer.plainText().serialize(event.originalMessage());
                
                // Set the new colored message
                event.message(MM.deserialize("<" + color.hex() + ">" + plainText));
            }
        }
    }
}

