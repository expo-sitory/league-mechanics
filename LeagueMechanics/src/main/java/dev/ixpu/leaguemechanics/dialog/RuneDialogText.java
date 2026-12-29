package dev.ixpu.leaguemechanics.dialog;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.shards.RuneShard;
import dev.ixpu.leaguemechanics.util.Icons;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RuneDialogText {
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final YamlConfiguration config;
    private final List<String> order = new ArrayList<>();

    public RuneDialogText(LeagueMechanics plugin) {
        File file = new File(plugin.getDataFolder(), "rune-dialog.yml");
        if (!file.exists()) {
            plugin.saveResource("rune-dialog.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);

        try (InputStream stream = plugin.getResource("rune-dialog.yml")) {
            if (stream != null) {
                config.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8)));
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Could not read the default rune-dialog.yml: " + e.getMessage());
        }

        for (String section : new String[]{"keystones", "lesser-runes"}) {
            var defaults = config.getDefaults() instanceof YamlConfiguration yaml ? yaml.getConfigurationSection(section) : null;
            var current = config.getConfigurationSection(section);
            if (current != null) order.addAll(current.getKeys(false));
            if (defaults != null) {
                for (String key : defaults.getKeys(false)) if (!order.contains(key)) order.add(key);
            }
        }
    }

    public int order(String runeId) {
        int index = order.indexOf(runeId);
        return index == -1 ? Integer.MAX_VALUE : index;
    }

    private static final Map<String, String> BUILT_IN_ICONS = Map.of("stats.adaptive-force", "\uE223");

    public String icon(String key) {
        if (key == null || key.isEmpty()) return "";
        String value = Icons.get(key);
        if (value.isEmpty()) {
            int dot = key.indexOf('.');
            if (dot > 0) value = Icons.get(key.substring(0, dot + 1) + key.substring(dot + 1).replace("-", ""));
        }
        if (value.isEmpty()) value = BUILT_IN_ICONS.getOrDefault(key, "");
        return value;
    }

    public TextColor pathColor(RunePath path) {
        return color(config.getString("paths." + path.getId() + ".color"), NamedTextColor.WHITE);
    }

    public TextColor pathAccent(RunePath path) {
        return color(config.getString("paths." + path.getId() + ".accent"), NamedTextColor.WHITE);
    }

    public String pathName(RunePath path) {
        return config.getString("paths." + path.getId() + ".name", prettify(path.getId()));
    }

    public Component pathDisplay(RunePath path) {
        if (path == null) return Component.text("none", NamedTextColor.GRAY);
        return Component.text(icon("paths." + path.getId()) + " ").color(NamedTextColor.WHITE)
                .append(Component.text(pathName(path), pathColor(path)));
    }

    public String keystoneName(String id) {
        return config.getString("keystones." + id + ".name", prettify(id));
    }

    public String lesserName(String id) {
        return config.getString("lesser-runes." + id + ".name", prettify(id));
    }

    public Component keystoneDescription(String id) {
        return description(config.getString("keystones." + id + ".description", ""));
    }

    public Component lesserDescription(String id) {
        return description(config.getString("lesser-runes." + id + ".description", ""));
    }

    public Component shardStat(RuneShard shard) {
        if (shard == null) return Component.text("none", NamedTextColor.GRAY);
        String base = "shard-stats." + shard.name();
        String icon = icon(config.getString(base + ".icon", ""));
        String value = config.getString(base + ".value", "");
        String name = config.getString(base + ".name", shard.getDisplay());
        String label = value.isEmpty() ? name : value + " " + name;
        return Component.text(icon.isEmpty() ? "" : icon + " ", NamedTextColor.WHITE)
                .append(Component.text(label, NamedTextColor.WHITE));
    }

    public Component shardDescription(RuneShard shard) {
        return description(config.getString("shards." + shard.name(), ""));
    }

    private Component description(String raw) {
        if (raw == null || raw.isEmpty()) return Component.empty();
        return miniMessage.deserialize("<gray>" + raw + "</gray>");
    }

    private TextColor color(String name, TextColor fallback) {
        if (name == null) return fallback;
        TextColor color = NamedTextColor.NAMES.value(name.toLowerCase(Locale.ROOT));
        return color != null ? color : fallback;
    }

    private static String prettify(String id) {
        StringBuilder builder = new StringBuilder();
        for (String part : id.split("-")) {
            if (part.isEmpty()) continue;
            if (builder.length() > 0) builder.append(' ');
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return builder.toString();
    }
}