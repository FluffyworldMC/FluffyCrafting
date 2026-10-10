package dev.fluffyworld.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Text {

    private static final Pattern HEX = Pattern.compile("(?<!&)#([A-Fa-f0-9]{6})");
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    private Text() {
    }

    public static String legacy(Component component) {
        if (component == null) {
            return "";
        }
        return LEGACY.serialize(component);
    }

    public static Component component(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        Matcher matcher = HEX.matcher(text);
        String converted = matcher.replaceAll("&#$1");
        Component parsed = withoutDefaultItalic(LEGACY.deserialize(converted));
        return parsed;
    }

    private static Component withoutDefaultItalic(Component component) {
        if (component.decoration(TextDecoration.ITALIC) == TextDecoration.State.NOT_SET) {
            component = component.decoration(TextDecoration.ITALIC, false);
        }
        if (component.children().isEmpty()) {
            return component;
        }
        List<Component> children = new ArrayList<>();
        for (Component child : component.children()) {
            children.add(withoutDefaultItalic(child));
        }
        return component.children(children);
    }

    public static void send(CommandSender sender, String text) {
        sender.sendMessage(component(text));
    }

    public static ItemStack expandRecipeLore(ItemStack source, List<String> requires, List<String> conditions) {
        if (source == null) {
            return null;
        }
        ItemStack copy = source.clone();
        ItemMeta meta = copy.getItemMeta();
        if (meta == null || meta.lore() == null || meta.lore().isEmpty()) {
            return copy;
        }
        List<Component> expanded = new ArrayList<>();
        boolean changed = false;
        for (Component line : meta.lore()) {
            String raw = LEGACY.serialize(line);
            if (!raw.contains("{requires}") && !raw.contains("{conditions}")) {
                expanded.add(line);
                continue;
            }
            changed = true;
            expandToken(raw, expanded, requires, conditions);
        }
        if (changed) {
            meta.lore(expanded);
            copy.setItemMeta(meta);
        }
        return copy;
    }

    private static void expandToken(String line, List<Component> expanded, List<String> requires, List<String> conditions) {
        String token = line.contains("{requires}") ? "{requires}" : "{conditions}";
        List<String> values = "{requires}".equals(token) ? requires : conditions;
        int index = line.indexOf(token);
        if (values == null || values.isEmpty()) {
            return;
        }
        String prefix = line.substring(0, index);
        String suffix = line.substring(index + token.length());
        for (String value : values) {
            if (value == null || value.isBlank()) {
                continue;
            }
            expanded.add(component(prefix + value + suffix));
        }
    }
}
