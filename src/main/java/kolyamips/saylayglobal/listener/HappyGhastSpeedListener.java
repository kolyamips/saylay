package kolyamips.saylayglobal.listener;

import kolyamips.saylayglobal.saylayglobal;
import kolyamips.saylayglobal.service.HappyGhastSpeedService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;

public final class HappyGhastSpeedListener implements Listener {
    private final saylayglobal plugin;
    private final HappyGhastSpeedService service;

    public HappyGhastSpeedListener(saylayglobal plugin, HappyGhastSpeedService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @EventHandler
    public void onVehicleEnter(VehicleEnterEvent event) {
        if (event.getVehicle().getType().name().equals("HAPPY_GHAST") && event.getEntered() instanceof Player) {
            plugin.getServer().getGlobalRegionScheduler().execute(plugin, () -> service.refreshSpeed(event.getVehicle()));
        }
    }

    @EventHandler
    public void onVehicleExit(VehicleExitEvent event) {
        if (event.getVehicle().getType().name().equals("HAPPY_GHAST") && event.getExited() instanceof Player) {
            plugin.getServer().getGlobalRegionScheduler().execute(plugin, () -> service.refreshSpeed(event.getVehicle()));
        }
    }
}

