package fr.physxlab.knockbackFFA.config;

import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.stream.Collectors;

/** Texts from messages.yml: '&' color codes, placeholders written {name}. */
public final class Messages {

    private static CustomConfig file;

    public static void load(JavaPlugin plugin) {
        file = new CustomConfig(plugin, "messages.yml");
    }

    /** e.g. get("death.void", "player", name) replaces {player}. */
    public static String get(String key, Object... placeholders) {
        // getString(key, def) ignore les defaults du jar : on passe par getString(key)
        String text = file.get().getString(key);
        return format(text != null ? text : key, placeholders);
    }

    public static List<String> list(String key, Object... placeholders) {
        return file.get().getStringList(key).stream().map(l -> format(l, placeholders)).collect(Collectors.toList());
    }

    private static String format(String text, Object... placeholders) {
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace("{" + placeholders[i] + "}", String.valueOf(placeholders[i + 1]));
        }
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
