package kolyamips.saylayglobal.service;

import kolyamips.saylayglobal.saylayglobal;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

public final class HappyGhastSpeedService {
    private final NamespacedKey ownerKey;
    private final NamespacedKey multiplierKey;

    public HappyGhastSpeedService(saylayglobal plugin) {
        this.ownerKey = new NamespacedKey(plugin, "happy_ghast_speed_owner");
        this.multiplierKey = new NamespacedKey(plugin, "happy_ghast_speed_multiplier");
    }

    public void setSpeed(Player player, Entity ghast, double multiplier) {
        var pdc = ghast.getPersistentDataContainer();
        pdc.set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
        pdc.set(multiplierKey, PersistentDataType.DOUBLE, multiplier);
        refreshSpeed(ghast);
    }

    public void clearSpeed(Entity ghast) {
        var pdc = ghast.getPersistentDataContainer();
        pdc.remove(ownerKey);
        pdc.remove(multiplierKey);
        resetToDefault(ghast);
    }

    @SuppressWarnings("deprecation")
    public void refreshSpeed(Entity ghast) {
        if (!(ghast instanceof LivingEntity attributable)) return;
        Attribute scaleAttr = getFlyingSpeedAttribute();
        if (scaleAttr == null) return;
        
        AttributeInstance attr = attributable.getAttribute(scaleAttr);
        if (attr == null) return;
        double defSpeed = getDefaultFlyingSpeed(attr, ghast);
        if (defSpeed <= 0) return;

        var passengers = ghast.getPassengers();
        if (!passengers.isEmpty() && passengers.getFirst() instanceof Player player) {
            if (isOwner(ghast, player)) {
                attr.setBaseValue(defSpeed * getStoredMultiplier(ghast));
                return;
            }
        }
        attr.setBaseValue(defSpeed);
    }

    @SuppressWarnings("deprecation")
    private Attribute getFlyingSpeedAttribute() {
        try { return Attribute.valueOf("GENERIC_FLYING_SPEED"); } catch (Exception e) {
            try { return Attribute.valueOf("FLYING_SPEED"); } catch (Exception e2) { return null; }
        }
    }

    private boolean isOwner(Entity ghast, Player player) {
        String owner = ghast.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        return owner != null && owner.equals(player.getUniqueId().toString());
    }

    private double getStoredMultiplier(Entity ghast) {
        return ghast.getPersistentDataContainer().getOrDefault(multiplierKey, PersistentDataType.DOUBLE, 1.0);
    }

    @SuppressWarnings("deprecation")
    private double getDefaultFlyingSpeed(AttributeInstance attr, Entity ghast) {
        if (ghast.getType().hasDefaultAttributes()) {
            Attribute flyAttr = getFlyingSpeedAttribute();
            if (flyAttr != null) {
                var defAttr = ghast.getType().getDefaultAttributes().getAttribute(flyAttr);
                if (defAttr != null) return defAttr.getBaseValue();
            }
        }
        return attr.getDefaultValue();
    }

    @SuppressWarnings("deprecation")
    private void resetToDefault(Entity ghast) {
        if (!(ghast instanceof LivingEntity attributable)) return;
        Attribute flyAttr = getFlyingSpeedAttribute();
        if (flyAttr == null) return;
        
        AttributeInstance attr = attributable.getAttribute(flyAttr);
        if (attr == null) return;
        double defSpeed = getDefaultFlyingSpeed(attr, ghast);
        if (defSpeed > 0) attr.setBaseValue(defSpeed);
    }
}

