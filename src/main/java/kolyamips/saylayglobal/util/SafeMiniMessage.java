package kolyamips.saylayglobal.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SafeMiniMessage {
    private static final Pattern RGB_TAG = Pattern.compile("<(\\/?)rgb:(\\d{1,3}):(\\d{1,3}):(\\d{1,3})>");
    private static final Pattern LEGACY_HEX = Pattern.compile("&x&([0-9a-fA-F])&([0-9a-fA-F])&([0-9a-fA-F])&([0-9a-fA-F])&([0-9a-fA-F])&([0-9a-fA-F])");
    private static final MiniMessage MM = MiniMessage.builder()
            .strict(false)
            .tags(TagResolver.builder()
                    .resolver(StandardTags.color())
                    .resolver(StandardTags.gradient())
                    .resolver(StandardTags.decorations())
                    .resolver(StandardTags.reset())
                    .resolver(StandardTags.rainbow())
                    .build())
            .build();

    private SafeMiniMessage() {}

    public static Component deserialize(String input) {
        if (input == null || input.isEmpty()) return Component.empty();
        
        try {
            String normalized = normalizeRgb(input);
            normalized = normalizeLegacyHex(normalized);
            // Replace legacy & with MiniMessage tags for common colors
            normalized = convertLegacyToMiniMessage(normalized);
            
            return MM.deserialize(normalized);
        } catch (Exception e) {
            return LegacyComponentSerializer.legacyAmpersand().deserialize(input);
        }
    }

    public static Component parseLore(String input) {
        return deserialize(input);
    }

    private static String convertLegacyToMiniMessage(String input) {
        return input.replace("&0", "<black>")
                .replace("&1", "<dark_blue>")
                .replace("&2", "<dark_green>")
                .replace("&3", "<dark_aqua>")
                .replace("&4", "<dark_red>")
                .replace("&5", "<dark_purple>")
                .replace("&6", "<gold>")
                .replace("&7", "<gray>")
                .replace("&8", "<dark_gray>")
                .replace("&9", "<blue>")
                .replace("&a", "<green>")
                .replace("&b", "<aqua>")
                .replace("&c", "<red>")
                .replace("&d", "<light_purple>")
                .replace("&e", "<yellow>")
                .replace("&f", "<white>")
                .replace("&l", "<b>")
                .replace("&m", "<st>")
                .replace("&n", "<u>")
                .replace("&o", "<i>")
                .replace("&r", "<reset>");
    }

    private static String normalizeLegacyHex(String input) {
        Matcher matcher = LEGACY_HEX.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String hex = "#" + matcher.group(1) + matcher.group(2) + matcher.group(3) + 
                         matcher.group(4) + matcher.group(5) + matcher.group(6);
            matcher.appendReplacement(sb, Matcher.quoteReplacement("<" + hex + ">"));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String normalizeRgb(String input) {
        Matcher matcher = RGB_TAG.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String prefix = matcher.group(1);
            int r = parseChannel(matcher.group(2));
            int g = parseChannel(matcher.group(3));
            int b = parseChannel(matcher.group(4));
            String hex = String.format("#%02x%02x%02x", r, g, b);
            matcher.appendReplacement(sb, Matcher.quoteReplacement("<" + prefix + hex + ">"));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static int parseChannel(String value) {
        try {
            int channel = Integer.parseInt(value);
            if (channel < 0 || channel > 255) return 255;
            return channel;
        } catch (NumberFormatException e) {
            return 255;
        }
    }
}


