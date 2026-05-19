package kolyamips.saylayglobal.hook;

import kolyamips.saylayglobal.saylayglobal;
import kolyamips.saylayglobal.service.SignService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.EventExecutor;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Set;

public final class ChattyHook {
    private final saylayglobal plugin;
    private final Listener listener;
    private Method getSenderMethod, getFormatMethod, setFormatMethod, getMessageMethod, setMessageMethod, getStylesMethod, setStylesMethod;
    private Method styleIdMethod, styleFormatMethod, styleMessageFormatMethod, stylePriorityMethod;
    private Constructor<?> chatStyleConstructor;
    private boolean enabled;

    public ChattyHook(saylayglobal plugin) {
        this.plugin = plugin;
        this.listener = new Listener() {};
    }

    public boolean register() {
        if (plugin.getServer().getPluginManager().getPlugin("Chatty") == null) return false;
        try {
            Class<?> eventClass = Class.forName("ru.brikster.chatty.api.event.ChattyPreMessageEvent");
            getSenderMethod = eventClass.getMethod("getSender");
            getFormatMethod = eventClass.getMethod("getFormat");
            setFormatMethod = eventClass.getMethod("setFormat", Component.class);
            getMessageMethod = eventClass.getMethod("getMessage");
            setMessageMethod = eventClass.getMethod("setMessage", Component.class);
            getStylesMethod = eventClass.getMethod("getStyles");
            setStylesMethod = eventClass.getMethod("setStyles", Set.class);

            Class<?> styleClass = Class.forName("ru.brikster.chatty.api.chat.ChatStyle");
            chatStyleConstructor = styleClass.getDeclaredConstructor(String.class, Component.class, String.class, int.class);
            styleIdMethod = styleClass.getMethod("id");
            styleFormatMethod = styleClass.getMethod("format");
            styleMessageFormatMethod = styleClass.getMethod("messageFormat");
            stylePriorityMethod = styleClass.getMethod("priority");

            plugin.getServer().getPluginManager().registerEvent(eventClass.asSubclass(Event.class), listener, EventPriority.HIGHEST, (l, event) -> handle(event), plugin, false);
            enabled = true;
            plugin.getSLF4JLogger().info("Chatty v3 hook enabled");
            return true;
        } catch (Exception e) {
            plugin.getSLF4JLogger().warn("Chatty v3 hook is unavailable", e);
            return false;
        }
    }

    public boolean isEnabled() { return enabled; }

    private void handle(Event event) {
        try {
            Player sender = (Player) getSenderMethod.invoke(event);
            SignService.SignColor color = plugin.getSignService().getActiveColor(sender.getUniqueId());
            if (color == null) return;

            Component format = (Component) getFormatMethod.invoke(event);
            Component message = (Component) getMessageMethod.invoke(event);
            Set<?> styles = (Set<?>) getStylesMethod.invoke(event);

            setFormatMethod.invoke(event, colorPlayerPlaceholder(format, sender, color.textColor()));
            setMessageMethod.invoke(event, message.color(color.textColor()));

            if (styles != null && !styles.isEmpty()) {
                Set<Object> newStyles = new LinkedHashSet<>();
                for (Object style : styles) {
                    Object newStyle = chatStyleConstructor.newInstance(
                            styleIdMethod.invoke(style),
                            colorPlayerPlaceholder((Component) styleFormatMethod.invoke(style), sender, color.textColor()),
                            styleMessageFormatMethod.invoke(style),
                            ((Number) stylePriorityMethod.invoke(style)).intValue()
                    );
                    newStyles.add(newStyle);
                }
                setStylesMethod.invoke(event, newStyles);
            }
        } catch (Exception e) {
            plugin.getSLF4JLogger().error("Failed to handle Chatty v3 event", e);
        }
    }

    private Component colorPlayerPlaceholder(Component component, Player player, TextColor color) {
        return component.replaceText(TextReplacementConfig.builder()
                .matchLiteral("{player}")
                .replacement(Component.text(player.getName(), color))
                .build());
    }
}


