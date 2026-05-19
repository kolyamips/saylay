package kolyamips.saylayglobal.listener;

import kolyamips.saylayglobal.saylayglobal;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class DebugStickListener implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final saylayglobal plugin;
    private final NamespacedKey stickKey;
    
    private final Map<Player, PropertyStorage> selections = new ConcurrentHashMap<>();

    public DebugStickListener(saylayglobal plugin) {
        this.plugin = plugin;
        this.stickKey = new NamespacedKey(plugin, "debug_stick");
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        
        if (!isDebugStick(item)) return;
        
        if (!player.hasPermission("saylayglobal.stick")) {
            event.setCancelled(true);
            player.sendActionBar(MM.deserialize("<#ef5350>нет прав на использование палочки"));
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null) return;
        
        event.setCancelled(true);
        
        try {
            if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
                cycleSelectedProperty(player, block);
            } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                cyclePropertyValue(player, block);
                decreaseDurability(player, item);
            }
        } catch (Exception e) {
            player.sendActionBar(MM.deserialize("<red>Ошибка: " + e.getMessage()));
        }
    }

    private void cycleSelectedProperty(Player player, Block block) {
        BlockData data = block.getBlockData();
        List<String> properties = getAvailableProperties(block);
        
        if (properties.isEmpty()) {
            player.sendActionBar(MM.deserialize("<gray>" + block.getType().name() + " не имеет свойств"));
            return;
        }

        PropertyStorage storage = selections.computeIfAbsent(player, k -> new PropertyStorage());
        int index = (storage.getPropertyIndex(block.getType()) + 1) % properties.size();
        storage.setPropertyIndex(block.getType(), index);
        
        String selected = properties.get(index);
        player.sendActionBar(MM.deserialize("<gray>Выбрано свойство: <#b3e5fc>" + selected + " <gray>(значение: <white>" + getPropertyValue(data, selected) + "<gray>)"));
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
    }

    private void cyclePropertyValue(Player player, Block block) {
        BlockData data = block.getBlockData();
        List<String> properties = getAvailableProperties(block);
        if (properties.isEmpty()) return;

        PropertyStorage storage = selections.computeIfAbsent(player, k -> new PropertyStorage());
        int index = storage.getPropertyIndex(block.getType()) % properties.size();
        String property = properties.get(index);

        boolean success = tryCycle(block, property);
        
        if (success) {
            player.sendActionBar(MM.deserialize("<gray>Свойство <#b3e5fc>" + property + " <gray>изменено на <white>" + getPropertyValue(block.getBlockData(), property)));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, 1.5f);
        }
    }

    private boolean tryCycle(Block block, String property) {
        BlockData data = block.getBlockData();
        // Anti-exploit: prevent waterlogging leaves
        if (property.equals("waterlogged") && isLeaves(block.getType())) {
            return false;
        }

        try {
            if (data instanceof org.bukkit.block.data.Directional d) {
                if (property.equals("facing")) {
                    List<org.bukkit.block.BlockFace> faces = new ArrayList<>(d.getFaces());
                    int next = (faces.indexOf(d.getFacing()) + 1) % faces.size();
                    d.setFacing(faces.get(next));
                    block.setBlockData(d);
                    return true;
                }
            }
            if (data instanceof org.bukkit.block.data.Ageable a) {
                if (property.equals("age")) {
                    a.setAge((a.getAge() + 1) % (a.getMaximumAge() + 1));
                    block.setBlockData(a);
                    return true;
                }
            }
            if (data instanceof org.bukkit.block.data.Powerable p) {
                if (property.equals("powered")) {
                    p.setPowered(!p.isPowered());
                    block.setBlockData(p);
                    return true;
                }
            }
            if (data instanceof org.bukkit.block.data.Levelled l) {
                if (property.equals("level")) {
                    l.setLevel((l.getLevel() + 1) % (l.getMaximumLevel() + 1));
                    block.setBlockData(l);
                    return true;
                }
            }
            if (data instanceof org.bukkit.block.data.type.Light light) {
                if (property.equals("level")) {
                    light.setLevel((light.getLevel() + 1) % (light.getMaximumLevel() + 1));
                    block.setBlockData(light);
                    return true;
                }
            }
            if (data instanceof org.bukkit.block.data.Openable o) {
                if (property.equals("open")) {
                    o.setOpen(!o.isOpen());
                    block.setBlockData(o);
                    return true;
                }
            }
            if (data instanceof org.bukkit.block.data.Waterlogged w) {
                if (property.equals("waterlogged")) {
                    w.setWaterlogged(!w.isWaterlogged());
                    block.setBlockData(w);
                    return true;
                }
            }
            if (data instanceof org.bukkit.block.data.Rotatable r) {
                if (property.equals("rotation")) {
                    List<org.bukkit.block.BlockFace> faces = List.of(org.bukkit.block.BlockFace.values());
                    int next = (faces.indexOf(r.getRotation()) + 1) % faces.size();
                    r.setRotation(faces.get(next));
                    block.setBlockData(r);
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private List<String> getAvailableProperties(Block block) {
        BlockData data = block.getBlockData();
        List<String> list = new ArrayList<>();
        if (data instanceof org.bukkit.block.data.Directional) list.add("facing");
        if (data instanceof org.bukkit.block.data.Ageable) list.add("age");
        if (data instanceof org.bukkit.block.data.Powerable) list.add("powered");
        if (data instanceof org.bukkit.block.data.Levelled) list.add("level");
        if (data instanceof org.bukkit.block.data.type.Light) list.add("level");
        if (data instanceof org.bukkit.block.data.Openable) list.add("open");
        
        // Anti-exploit: don't show waterlogged for leaves
        if (data instanceof org.bukkit.block.data.Waterlogged && !isLeaves(block.getType())) {
            list.add("waterlogged");
        }
        
        if (data instanceof org.bukkit.block.data.Rotatable) list.add("rotation");
        return list;
    }

    private boolean isLeaves(Material material) {
        return material.name().endsWith("_LEAVES");
    }

    private String getPropertyValue(BlockData data, String property) {
        if (data instanceof org.bukkit.block.data.Directional d && property.equals("facing")) return d.getFacing().name();
        if (data instanceof org.bukkit.block.data.Ageable a && property.equals("age")) return String.valueOf(a.getAge());
        if (data instanceof org.bukkit.block.data.Powerable p && property.equals("powered")) return String.valueOf(p.isPowered());
        if (data instanceof org.bukkit.block.data.Levelled l && property.equals("level")) return String.valueOf(l.getLevel());
        if (data instanceof org.bukkit.block.data.Openable o && property.equals("open")) return String.valueOf(o.isOpen());
        if (data instanceof org.bukkit.block.data.Waterlogged w && property.equals("waterlogged")) return String.valueOf(w.isWaterlogged());
        if (data instanceof org.bukkit.block.data.Rotatable r && property.equals("rotation")) return r.getRotation().name();
        return "???";
    }

    private boolean isDebugStick(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(stickKey, PersistentDataType.BOOLEAN);
    }

    private void decreaseDurability(Player player, ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof Damageable damageable)) return;

        int maxDamage = plugin.getConfig().getInt("stick.max-durability", 500);
        int damage = damageable.getDamage();
        int newDamage = damage + 1;

        if (newDamage >= maxDamage) {
            player.getInventory().setItemInMainHand(null);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
            player.sendActionBar(MM.deserialize("<gradient:#e0f7fa:#4fc3f7>●</gradient> <dark_gray>» </dark_gray><#ef5350>палочка отладки сломалась"));
        } else {
            damageable.setDamage(newDamage);
            int remaining = maxDamage - newDamage;
            damageable.lore(List.of(
                MM.deserialize("<gray>Прочность: <white>" + remaining + " / " + maxDamage),
                net.kyori.adventure.text.Component.empty(),
                MM.deserialize("<#b3e5fc>Работает как обычная палочка отладки"),
                MM.deserialize("<gray>ЛКМ <dark_gray>» <#b3e5fc>переключить свойство"),
                MM.deserialize("<gray>ПКМ <dark_gray>» <#b3e5fc>изменить значение")
            ));
            item.setItemMeta(damageable);
            player.getInventory().setItemInMainHand(item);
        }
    }

    private static class PropertyStorage {
        private final Map<Material, Integer> indices = new ConcurrentHashMap<>();
        public int getPropertyIndex(Material type) { return indices.getOrDefault(type, 0); }
        public void setPropertyIndex(Material type, int index) { indices.put(type, index); }
    }
}
