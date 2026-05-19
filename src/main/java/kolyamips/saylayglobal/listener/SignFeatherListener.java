package kolyamips.saylayglobal.listener;

import kolyamips.saylayglobal.saylayglobal;
import kolyamips.saylayglobal.service.SignService;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;

public final class SignFeatherListener implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final saylayglobal plugin;

    public SignFeatherListener(saylayglobal plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        
        SignService.SignColor color = plugin.getSignService().getFeatherColor(event.getItem().getItemStack());
        if (color == null) return;

        plugin.getSignService().activateColor(player, color);
        
        player.sendMessage(MM.deserialize("<gradient:#e0f7fa:#4fc3f7>?</gradient> <dark_gray>? </dark_gray><gray>Р’С‹ РїРѕР»СѓС‡РёР»Рё С†РІРµС‚ <" + color.hex() + ">" + color.hex() + "</" + color.hex() + "> <gray>(RGB: <white>" + color.rgbText() + "<gray>)"));
    }
}


