package kolyamips.saylayglobal.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import kolyamips.saylayglobal.saylayglobal;
import kolyamips.saylayglobal.service.HappyGhastSpeedService;
import kolyamips.saylayglobal.service.SignService;
import kolyamips.saylayglobal.util.SafeMiniMessage;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class SaylayCommand {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Component JOIN_MARKER = Component.text("[+]", NamedTextColor.GREEN);
    private static final Component QUIT_MARKER = Component.text("[-]", NamedTextColor.RED);
    private static final String DEFAULT_PREFIX = "<gradient:#e0f7fa:#4fc3f7>●</gradient> <dark_gray>» </dark_gray>";
    private static final String DEFAULT_ERR = "<#ef5350>✖ <dark_gray>» </dark_gray>";

    private final saylayglobal plugin;
    private final HappyGhastSpeedService happyGhastSpeedService;
    private final NamespacedKey stickKey;
    private final NamespacedKey stickCooldownKey;

    public SaylayCommand(saylayglobal plugin, HappyGhastSpeedService happyGhastSpeedService) {
        this.plugin = plugin;
        this.happyGhastSpeedService = happyGhastSpeedService;
        this.stickKey = new NamespacedKey(plugin, "debug_stick");
        this.stickCooldownKey = new NamespacedKey(plugin, "stick_cooldown");
    }

    private String getPrefix() { return plugin.getConfig().getString("prefix.info", DEFAULT_PREFIX); }
    private String getErr() { return plugin.getConfig().getString("prefix.error", DEFAULT_ERR); }

    public void register(Commands commands) {
        var saylay = Commands.literal("saylay")
                .then(buildSizeCommand())
                .then(buildSpeedCommand())
                .then(buildMsgCommand())
                .then(buildCheckCommand())
                .then(buildUncheckCommand())
                .then(buildUnbanCommand())
                .then(buildStickCommand())
                .then(buildStickResetCdCommand())
                .then(buildLoreCommand())
                .then(buildReloadCommand());

        commands.register(saylay.build());
        commands.register(buildSignCommand().build());
    }

    @SuppressWarnings("deprecation")
    private LiteralArgumentBuilder<CommandSourceStack> buildSizeCommand() {
        double min = plugin.getConfig().getDouble("limits.size.min", 0.5);
        double max = plugin.getConfig().getDouble("limits.size.max", 1.5);
        return Commands.literal("size")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.size"))
                .then(Commands.argument("value", DoubleArgumentType.doubleArg(min, max))
                        .executes(ctx -> {
                            if (!(ctx.getSource().getSender() instanceof Player player)) {
                                ctx.getSource().getSender().sendMessage(MM.deserialize(getErr() + "<gray>Только для игроков"));
                                return 0;
                            }
                            double val = DoubleArgumentType.getDouble(ctx, "value");
                            Attribute scaleAttr = getAttribute("GENERIC_SCALE", "SCALE");
                            if (scaleAttr != null) {
                                AttributeInstance attr = player.getAttribute(scaleAttr);
                                if (attr != null) {
                                    attr.setBaseValue(val);
                                    player.sendMessage(MM.deserialize(getPrefix() + String.format("<gray>Размер установлен на <white>%.1f", val)));
                                    return Command.SINGLE_SUCCESS;
                                }
                            }
                            player.sendMessage(MM.deserialize(getErr() + "<gray>Атрибут размера не поддерживается"));
                            return 0;
                        }))
                .executes(ctx -> {
                    if (!(ctx.getSource().getSender() instanceof Player player)) return 0;
                    Attribute scaleAttr = getAttribute("GENERIC_SCALE", "SCALE");
                    if (scaleAttr != null) {
                        AttributeInstance attr = player.getAttribute(scaleAttr);
                        if (attr != null) {
                            attr.setBaseValue(1.0);
                            player.sendMessage(MM.deserialize(getPrefix() + "<gray>Размер сброшен"));
                            return Command.SINGLE_SUCCESS;
                        }
                    }
                    return 0;
                });
    }

    @SuppressWarnings("deprecation")
    private Attribute getAttribute(String... names) {
        for (String name : names) {
            try { return Attribute.valueOf(name); } catch (Exception ignored) {}
        }
        return null;
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildSpeedCommand() {
        double min = plugin.getConfig().getDouble("limits.speed.min", 1.0);
        double max = plugin.getConfig().getDouble("limits.speed.max", 2.0);
        return Commands.literal("speed")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.speed"))
                .then(Commands.argument("value", DoubleArgumentType.doubleArg(min, max))
                        .executes(ctx -> {
                            double val = DoubleArgumentType.getDouble(ctx, "value");
                            return applyHappyGhastSpeed(ctx.getSource().getSender(), val);
                        }))
                .executes(ctx -> applyHappyGhastSpeed(ctx.getSource().getSender(), null));
    }

    private int applyHappyGhastSpeed(org.bukkit.command.CommandSender sender, Double value) {
        if (!(sender instanceof Player player)) return 0;
        var vehicle = player.getVehicle();
        if (vehicle == null || !vehicle.getType().name().equals("HAPPY_GHAST")) {
            sender.sendMessage(MM.deserialize(getErr() + "<gray>Вы должны сидеть на HappyGhast"));
            return 0;
        }
        if (value == null) {
            happyGhastSpeedService.clearSpeed(vehicle);
            sender.sendMessage(MM.deserialize(getPrefix() + "<gray>Скорость HappyGhast сброшена"));
        } else {
            happyGhastSpeedService.setSpeed(player, vehicle, value);
            sender.sendMessage(MM.deserialize(getPrefix() + String.format("<gray>Скорость HappyGhast установлена на <white>%.1f", value)));
        }
        return Command.SINGLE_SUCCESS;
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildMsgCommand() {
        return Commands.literal("msg")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.msg"))
                .then(Commands.literal("join")
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    if (!(ctx.getSource().getSender() instanceof Player player)) return 0;
                                    String msg = StringArgumentType.getString(ctx, "message");
                                    plugin.getMessageService().setJoinMessage(player.getUniqueId(), msg);
                                    player.sendMessage(MM.deserialize(getPrefix() + "<gray>Сообщение входа установлено"));
                                    Component preview = JOIN_MARKER.append(Component.text(" " + player.getName() + ": ")).append(SafeMiniMessage.deserialize(msg.replace("<player>", player.getName())));
                                    player.sendMessage(preview);
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("quit")
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    if (!(ctx.getSource().getSender() instanceof Player player)) return 0;
                                    String msg = StringArgumentType.getString(ctx, "message");
                                    plugin.getMessageService().setQuitMessage(player.getUniqueId(), msg);
                                    player.sendMessage(MM.deserialize(getPrefix() + "<gray>Сообщение выхода установлено"));
                                    Component preview = QUIT_MARKER.append(Component.text(" " + player.getName() + ": ")).append(SafeMiniMessage.deserialize(msg.replace("<player>", player.getName())));
                                    player.sendMessage(preview);
                                    return Command.SINGLE_SUCCESS;
                                })));
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildCheckCommand() {
        return Commands.literal("check")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.check"))
                .then(Commands.argument("player", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "player");
                            Player target = Bukkit.getPlayer(name);
                            if (target == null) {
                                ctx.getSource().getSender().sendMessage(MM.deserialize(getErr() + "<gray>Игрок не найден"));
                                return 0;
                            }
                            if (target.equals(ctx.getSource().getSender()) && !plugin.getConfig().getBoolean("check.allow-self-check", false)) {
                                ctx.getSource().getSender().sendMessage(MM.deserialize(getErr() + "<gray>Вы не можете вызвать самого себя на проверку"));
                                return 0;
                            }
                            plugin.getCheckService().startCheck(target);
                            ctx.getSource().getSender().sendMessage(MM.deserialize(getPrefix() + "<gray>Проверка игрока <white>" + target.getName() + " <gray>начата"));
                            return Command.SINGLE_SUCCESS;
                        }));
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildUncheckCommand() {
        return Commands.literal("uncheck")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.check"))
                .then(Commands.argument("player", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "player");
                            Player target = Bukkit.getPlayer(name);
                            if (target == null) {
                                ctx.getSource().getSender().sendMessage(MM.deserialize(getErr() + "<gray>Игрок не найден"));
                                return 0;
                            }
                            plugin.getCheckService().clearCheck(target);
                            ctx.getSource().getSender().sendMessage(MM.deserialize(getPrefix() + "<gray>Проверка игрока <white>" + target.getName() + " <gray>завершена"));
                            return Command.SINGLE_SUCCESS;
                        }));
    }

    @SuppressWarnings("deprecation")
    private LiteralArgumentBuilder<CommandSourceStack> buildUnbanCommand() {
        return Commands.literal("unban")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.unban"))
                .then(Commands.argument("name", StringArgumentType.string())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            plugin.getServer().getBanList(org.bukkit.BanList.Type.NAME).pardon(name);
                            ctx.getSource().getSender().sendMessage(MM.deserialize(getPrefix() + "<gray>Игрок <white>" + name + " <gray>разбанен"));
                            return Command.SINGLE_SUCCESS;
                        }));
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildStickCommand() {
        return Commands.literal("stick")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.stick.give"))
                .executes(ctx -> {
                    if (!(ctx.getSource().getSender() instanceof Player player)) return 0;
                    
                    var pdc = player.getPersistentDataContainer();
                    long now = System.currentTimeMillis();
                    Long last = pdc.get(stickCooldownKey, PersistentDataType.LONG);
                    int cdHours = plugin.getConfig().getInt("stick.cooldown-hours", 24);
                    
                    if (last != null && (now - last) < cdHours * 3600000L && !player.hasPermission("saylayglobal.stick.nocooldown")) {
                        long remaining = cdHours * 3600000L - (now - last);
                        player.sendMessage(MM.deserialize(getErr() + "<gray>Палочку можно брать раз в " + cdHours + "ч. Осталось: <white>" + (remaining/3600000) + "ч " + ((remaining%3600000)/60000) + "м"));
                        return 0;
                    }

                    int maxDur = plugin.getConfig().getInt("stick.max-durability", 500);
                    ItemStack stick = new ItemStack(Material.STICK);
                    ItemMeta meta = stick.getItemMeta();
                    if (meta != null) {
                        meta.displayName(MM.deserialize(plugin.getConfig().getString("stick.display-name", "<gradient:#e0f7fa:#4fc3f7>Палочка отладки</gradient>")));
                        meta.lore(List.of(
                            MM.deserialize("<gray>Прочность: <white>" + maxDur + " / " + maxDur),
                            Component.empty(),
                            MM.deserialize("<#b3e5fc>Работает как обычная палочка отладки"),
                            MM.deserialize("<gray>ЛКМ <dark_gray>» <#b3e5fc>переключить свойство"),
                            MM.deserialize("<gray>ПКМ <dark_gray>» <#b3e5fc>изменить значение")
                        ));
                        meta.getPersistentDataContainer().set(stickKey, PersistentDataType.BOOLEAN, true);
                        stick.setItemMeta(meta);
                    }
                    
                    player.getInventory().addItem(stick).values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
                    pdc.set(stickCooldownKey, PersistentDataType.LONG, now);
                    player.sendMessage(MM.deserialize(getPrefix() + "<gray>Вы получили <white>палочку отладки"));
                    return Command.SINGLE_SUCCESS;
                });
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildStickResetCdCommand() {
        return Commands.literal("stick-reset-cd")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.admin"))
                .then(Commands.argument("player", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "player");
                            Player target = Bukkit.getPlayer(name);
                            if (target != null) {
                                target.getPersistentDataContainer().remove(stickCooldownKey);
                                ctx.getSource().getSender().sendMessage(MM.deserialize(getPrefix() + "<gray>Кулдаун палочки сброшен для <white>" + target.getName()));
                            }
                            return Command.SINGLE_SUCCESS;
                        }));
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildReloadCommand() {
        return Commands.literal("reload")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.admin"))
                .executes(ctx -> {
                    plugin.reloadConfig();
                    plugin.getMessageService().load();
                    plugin.getSignService().load();
                    ctx.getSource().getSender().sendMessage(MM.deserialize(getPrefix() + "<gray>Конфигурация перезагружена"));
                    return Command.SINGLE_SUCCESS;
                });
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildSignCommand() {
        return Commands.literal("sign")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.sign"))
                .executes(ctx -> {
                    if (!(ctx.getSource().getSender() instanceof Player player)) return 0;
                    var inv = player.getInventory();
                    ItemStack hand = inv.getItemInMainHand();
                    ItemStack offhand = inv.getItemInOffHand();

                    if (hand.getType() != Material.FEATHER) {
                        player.sendMessage(MM.deserialize(getErr() + "<gray>Возьмите перо в правую руку"));
                        return 0;
                    }
                    if (offhand.getType() == Material.AIR) {
                        player.sendMessage(MM.deserialize(getErr() + "<gray>Возьмите предмет в левую руку"));
                        return 0;
                    }
                    if (plugin.getConfig().getBoolean("sign.require-ink", true) && !inv.contains(Material.INK_SAC)) {
                        player.sendMessage(MM.deserialize(getErr() + "<gray>У вас должен быть чернильный мешок"));
                        return 0;
                    }

                    if (plugin.getConfig().getBoolean("sign.require-ink", true)) consumeInkSac(inv);
                    
                    // Check if player is using an RGB feather
                    SignService.SignColor featherColor = plugin.getSignService().getFeatherColor(hand);
                    plugin.getSignService().signItem(offhand, player.getName(), featherColor);
                    
                    hand.subtract();
                    
                    player.sendMessage(MM.deserialize(getPrefix() + "<gray>Вы подписали предмет!"));

                    if (plugin.getSignService().roll(player)) {
                        var reward = plugin.getSignService().createRandomReward();
                        inv.addItem(reward.item()).values().forEach(item -> {
                            var entity = player.getWorld().dropItemNaturally(player.getLocation(), item);
                            entity.setOwner(player.getUniqueId());
                            entity.setThrower(player.getUniqueId());
                            entity.setPickupDelay(0);
                        });
                        player.sendMessage(MM.deserialize(getPrefix() + "<gray>Вам выпало <" + reward.color().hex() + ">перо</" + reward.color().hex() + "> <gray>с шансом <white>" + String.format("%.0f%%", plugin.getSignService().getChancePercent(player))));
                    }
                    return Command.SINGLE_SUCCESS;
                });
    }

    private void consumeInkSac(org.bukkit.inventory.PlayerInventory inv) {
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && item.getType() == Material.INK_SAC) {
                item.subtract();
                break;
            }
        }
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildLoreCommand() {
        return Commands.literal("lore")
                .requires(stack -> stack.getSender().hasPermission("saylayglobal.lore"))
                .then(Commands.literal("set")
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    if (!(ctx.getSource().getSender() instanceof Player player)) return 0;
                                    ItemStack item = player.getInventory().getItemInMainHand();
                                    if (item.getType() == Material.AIR) {
                                        player.sendMessage(MM.deserialize(getErr() + "<gray>Возьмите предмет в руку"));
                                        return 0;
                                    }
                                    String text = StringArgumentType.getString(ctx, "text");
                                    ItemMeta meta = item.getItemMeta();
                                    if (meta != null) {
                                        meta.lore(plugin.getLoreService().set(text));
                                        item.setItemMeta(meta);
                                        player.sendMessage(MM.deserialize(getPrefix() + "<gray>Лора установлена"));
                                        return Command.SINGLE_SUCCESS;
                                    }
                                    return 0;
                                })))
                .then(Commands.literal("add")
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    if (!(ctx.getSource().getSender() instanceof Player player)) return 0;
                                    ItemStack item = player.getInventory().getItemInMainHand();
                                    if (item.getType() == Material.AIR) return 0;
                                    String text = StringArgumentType.getString(ctx, "text");
                                    ItemMeta meta = item.getItemMeta();
                                    if (meta != null) {
                                        List<Component> current = meta.lore();
                                        meta.lore(plugin.getLoreService().add(current != null ? current : List.of(), text));
                                        item.setItemMeta(meta);
                                        player.sendMessage(MM.deserialize(getPrefix() + "<gray>Строка добавлена в лору"));
                                        return Command.SINGLE_SUCCESS;
                                    }
                                    return 0;
                                })))
                .then(Commands.literal("remove")
                        .then(Commands.argument("line", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    if (!(ctx.getSource().getSender() instanceof Player player)) return 0;
                                    ItemStack item = player.getInventory().getItemInMainHand();
                                    if (item.getType() == Material.AIR) return 0;
                                    int line = IntegerArgumentType.getInteger(ctx, "line");
                                    ItemMeta meta = item.getItemMeta();
                                    if (meta != null && meta.lore() != null) {
                                        try {
                                            meta.lore(plugin.getLoreService().remove(meta.lore(), line));
                                            item.setItemMeta(meta);
                                            player.sendMessage(MM.deserialize(getPrefix() + "<gray>Строка удалена"));
                                            return Command.SINGLE_SUCCESS;
                                        } catch (Exception e) {
                                            player.sendMessage(MM.deserialize(getErr() + "<gray>" + e.getMessage()));
                                        }
                                    }
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("clear")
                        .executes(ctx -> {
                            if (!(ctx.getSource().getSender() instanceof Player player)) return 0;
                            ItemStack item = player.getInventory().getItemInMainHand();
                            if (item.getType() == Material.AIR) return 0;
                            ItemMeta meta = item.getItemMeta();
                            if (meta != null) {
                                meta.lore(List.of());
                                item.setItemMeta(meta);
                                player.sendMessage(MM.deserialize(getPrefix() + "<gray>Лора очищена"));
                                return Command.SINGLE_SUCCESS;
                            }
                            return 0;
                        }));
    }
}

