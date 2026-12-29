package dev.ixpu.leaguemechanics.placeholder;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.player.ClassPassives;
import dev.ixpu.leaguemechanics.entity.player.PlayerClass;
import dev.ixpu.leaguemechanics.entity.player.PlayerClassType;
import dev.ixpu.leaguemechanics.debuff.DebuffType;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.entity.player.abilities.ClassAbilitiesRegistry;
import dev.ixpu.leaguemechanics.item.passives.ItemPassivesRegistry;
import dev.ixpu.leaguemechanics.item.passives.epic.verdant_barrier;
import dev.ixpu.leaguemechanics.manager.AbilityEffectManager;
import dev.ixpu.leaguemechanics.manager.DebuffManager;
import dev.ixpu.leaguemechanics.manager.PartyManager;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.util.Icons;
import dev.ixpu.leaguemechanics.util.ItemModifier;
import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class PlaceholderRegistry extends PlaceholderExpansion {

    private final LeagueMechanics plugin;

    public PlaceholderRegistry(LeagueMechanics plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "leaguemechanics";
    }

    @Override
    public String getAuthor() {
        return plugin.getDescription().getAuthors().toString();
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }


    private record BarKey(UUID viewer, UUID target) {}

    private final Map<BarKey, Integer> lastHealthBars = new ConcurrentHashMap<>();
    private final Map<BarKey, Long> healthBlinkStartTime = new ConcurrentHashMap<>();

    @Override
    public boolean register() {
        boolean ok = super.register();
        plugin.getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                clearBarState(event.getPlayer().getUniqueId());
            }
        }, plugin);
        return ok;
    }

    private void clearBarState(UUID uuid) {
        lastHealthBars.keySet().removeIf(k -> k.viewer().equals(uuid) || k.target().equals(uuid));
        healthBlinkStartTime.keySet().removeIf(k -> k.viewer().equals(uuid) || k.target().equals(uuid));
    }

    @Override
    public String onPlaceholderRequest(Player player, String params) {
        if (player == null) {
            return "";
        }

        if (params == null || params.isEmpty()) {
            return "";
        }

        PlayerStats stats = PlayerStats.getOrCreate(player);

        return switch (params.toLowerCase()) {

            case "primary_path" -> getPrimaryPath(player);
            case "secondary_path" -> getSecondaryPath(player);

            case "keystone" -> getKeystone(player);

            case "class" -> getClass(player);

            case "latest_status" -> getLatestStatus(player);
            case "latest_status_duration" -> getLatestStatusDuration(player);

            case "level" -> String.valueOf(stats.getLeagueLevel());
            case "kda" -> dev.ixpu.leaguemechanics.entity.player.PlayerKDA.getInstance().getFormattedKDA(player.getUniqueId());
            
            case "line1" -> getLine1(player, stats);
            case "line2" -> getLine2(player, stats);
            case "line3" -> getLine3(player, stats);
            case "line4" -> getLine4(player, stats);

            case "league_item_1" -> getLeagueItemIcon(player, 1);
            case "league_item_2" -> getLeagueItemIcon(player, 2);
            case "league_item_3" -> getLeagueItemIcon(player, 3);
            case "league_item_4" -> getLeagueItemIcon(player, 4);
            case "league_item_5" -> getLeagueItemIcon(player, 5);
            case "league_item_6" -> getLeagueItemIcon(player, 6);
            case "league_items" -> String.join("", collectLeagueItemIcons(player));

            case "health_absorption_bar" -> getHealthAbsorptionBar(player, player);
            default -> {
                Matcher m = PARTY_MEMBER_STAT.matcher(params);
                yield m.matches()
                        ? getPartyMemberStat(player, Integer.parseInt(m.group(1)), m.group(2))
                        : getRegionIcon(params);
            }
        };
    }

    private static final Pattern PARTY_MEMBER_STAT =
            Pattern.compile("party_member_([1-4])_(level|class|current-hp|max-hp|health_absorption_bar)", Pattern.CASE_INSENSITIVE);

    private String getPartyMemberStat(Player viewer, int index, String stat) {
        Player member = PartyManager.getInstance().getMemberPlayer(viewer, index);
        if (member == null) return "";

        return switch (stat.toLowerCase()) {
            case "level" -> String.valueOf(PlayerStats.getOrCreate(member).getLeagueLevel());
            case "class" -> {
                PlayerClassType type = PlayerClass.getPlayerClass(member);
                yield type == null ? "" : Icons.get("classes." + type.getId());
            }
            case "current-hp" -> String.valueOf((int) Math.ceil(member.getHealth()));
            case "health_absorption_bar" -> getHealthAbsorptionBar(viewer, member);
            case "max-hp" -> {
                var attr = member.getAttribute(Attribute.MAX_HEALTH);
                yield attr == null ? "" : String.valueOf((int) Math.round(attr.getValue()));
            }
            default -> "";
        };
    }

    private String getHealthAbsorptionBar(Player viewer, Player target) {
        var attr = target.getAttribute(Attribute.MAX_HEALTH);
        if (attr == null) return "";

        BarKey key = new BarKey(viewer.getUniqueId(), target.getUniqueId());
        int maxHealth = (int) attr.getValue();
        int currentHealth = (int) target.getHealth();
        double absorption = target.getAbsorptionAmount();

        int barLength = 10;
        verdant_barrier verdant = (verdant_barrier) ItemPassivesRegistry.getInstance().getPassive("verdant-barrier");
        boolean shieldReady = (verdant != null && verdant.isReady(target)) || ClassPassives.isMageAbsorbReady(target);

        int absorptionHearts = Math.min(barLength - 1, (int) Math.ceil((absorption / (double) maxHealth) * barLength));
        if (shieldReady) absorptionHearts = Math.max(1, absorptionHearts);
        int maxHealthBars = barLength - absorptionHearts;
        int currentHealthBars = Math.max(1, Math.min(maxHealthBars, (int) ((currentHealth / (double) maxHealth) * barLength)));

        Integer prevHealthBars = lastHealthBars.getOrDefault(key, currentHealthBars);
        if (currentHealthBars < prevHealthBars) {
            healthBlinkStartTime.put(key, System.currentTimeMillis());
        }
        lastHealthBars.put(key, currentHealthBars);

        boolean isBlinking = false;
        long now = System.currentTimeMillis();
        Long blinkStart = healthBlinkStartTime.get(key);

        if (blinkStart != null) {
            if (now - blinkStart < 700) {
                isBlinking = true;
            } else {
                healthBlinkStartTime.remove(key);
            }
        }

        int lostBars = Math.max(0, prevHealthBars - currentHealthBars);
        lostBars = Math.min(lostBars, barLength - currentHealthBars - absorptionHearts);
        int emptyBars = Math.max(0, barLength - currentHealthBars - absorptionHearts - lostBars);

        String healthColor = AbilityEffectManager.getInstance().isInvulnerable(target) ? "&e" : "&c";
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < currentHealthBars; i++) bar.append(healthColor).append("█");
        for (int i = 0; i < lostBars; i++) bar.append(isBlinking ? "&4█" : "&8█");
        for (int i = 0; i < absorptionHearts; i++) bar.append(shieldReady ? "&5█" : "&f█");
        for (int i = 0; i < emptyBars; i++) bar.append("&8█");
        return bar.toString();
    }

    private java.util.List<String> collectLeagueItemIcons(Player player) {
        java.util.List<String> icons = new java.util.ArrayList<>();
        for (org.bukkit.inventory.ItemStack item : player.getInventory().getContents()) {
            if (icons.size() >= 6) break;
            if (item == null || item.getType().isAir()) continue;
            String itemId = ItemModifier.getItemId(item);
            if (itemId == null) continue;
            icons.add(Icons.get("items." + itemId.replace(".", "-")));
        }
        return icons;
    }

    private String getLeagueItemIcon(Player player, int slot) {
        java.util.List<String> icons = collectLeagueItemIcons(player);
        return slot <= icons.size() ? icons.get(slot - 1) : "";
    }


    private String getRegionIcon(String params) {
        String name = params.toLowerCase();
        String icon = Icons.get("regions." + name.replace("-", "_"));
        if (icon.isEmpty()) {
            icon = Icons.get("items." + name.replace(".", "-").replace("_", "-"));
        }
        return icon.isEmpty() ? null : icon;
    }

    private String getPrimaryPath(Player player) {
        if (player == null) return "§☯ No Primary Rune";
        LeagueMechanics lm = LeagueMechanics.getInstance();
        if (lm == null || lm.getRuneManager() == null) return "§☯ No Primary Rune";
        var runeData = lm.getRuneManager().getPlayerRuneData(player);
        RunePath path = runeData != null ? runeData.getPrimaryPath() : null;
        if (path == null) return "§7☯ No Primary Rune";
        return display(PATH_DISPLAY, "paths", path.getId(), "§☯ No Primary Rune");
    }

    private String getSecondaryPath(Player player) {
        LeagueMechanics lm = LeagueMechanics.getInstance();
        if (lm == null || lm.getRuneManager() == null) return "§7Under Development";
        var runeData = lm.getRuneManager().getPlayerRuneData(player);
        if (runeData == null || runeData.getSecondaryPath() == null) return "§7Under Development";
        return runeData.getSecondaryPath().getId();
    }

    private String getKeystone(Player player) {
        LeagueMechanics lm = LeagueMechanics.getInstance();
        if (lm == null || lm.getRuneManager() == null) return "None";
        var runeData = lm.getRuneManager().getPlayerRuneData(player);
        if (runeData == null || runeData.getKeystoneRune() == null) return "None";
        return formatRuneId(runeData.getKeystoneRune().getId());
    }

    private String getClass(Player player) {
        if (player == null) return "§7⚔ No Class Selected";
        PlayerClassType ct = PlayerClass.getPlayerClass(player);
        if (ct == null) return "§7⚔ No Class Selected";
        return display(CLASS_DISPLAY, "classes", ct.getId(), "§7⚔ No Class Selected");
    }

    private String getLatestStatus(Player player) {
        DebuffType type = DebuffManager.getInstance().getLatestCrowdControl(player);
        if (type != null) {
            String icon = Icons.get(DebuffManager.getCrowdControlIconKey(type));
            String name = DebuffManager.getCrowdControlName(type);
            return icon.isEmpty() ? name : "§f" + icon + " " + name;
        }
        if (AbilityEffectManager.getInstance().isInvulnerable(player)) return "";
        AbilityEffectManager.ActiveStatus abilityStatus = AbilityEffectManager.getInstance().getActiveStatus(player);
        if (abilityStatus != null) {
            String icon = Icons.get(abilityStatus.iconKey());
            return icon.isEmpty() ? abilityStatus.name() : "§f" + icon + " " + abilityStatus.name();
        }
        if (ClassAbilitiesRegistry.getInstance().isChanneling(player)) {
            String icon = Icons.get("status.channeling");
            return icon.isEmpty() ? "CHANNELING" : "§f" + icon + " CHANNELING";
        }
        return PlaceholderAPI.setPlaceholders(player, "%luckperms_prefix%%luckperms_suffix_element_lowest_inherited%%essentials_nickname%");
    }

    private String getLatestStatusDuration(Player player) {
        DebuffManager debuffs = DebuffManager.getInstance();
        DebuffType type = debuffs.getLatestCrowdControl(player);
        if (type == null) {
            if (AbilityEffectManager.getInstance().isInvulnerable(player)) return "";
            AbilityEffectManager.ActiveStatus abilityStatus = AbilityEffectManager.getInstance().getActiveStatus(player);
            return abilityStatus != null ? String.format("%.1f", abilityStatus.remainingSeconds()) : "";
        }
        return String.format("%.1f", debuffs.getRemainingSeconds(player, type));
    }

    private static String icon(String key) {
        String glyph = Icons.get(key);
        if (glyph.isEmpty()) return "";
        return "<white>" + glyph + "</white>";
    }

    private String formatRuneId(String id) {
        if (id == null || id.equals("None")) return "None";
        return Arrays.stream(id.split("-"))
                .map(word -> word.substring(0, 1).toUpperCase() + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    private static final java.util.Map<String, String> PATH_DISPLAY = java.util.Map.of(
            "domination",   "§f{icon} §4Domination",
            "precision",    "§f{icon} §6Precision",
            "resolve",     "§f{icon} §2Resolve",
            "sorcery",     "§f{icon} §9Sorcery",
            "inspiration", "§f{icon} §3Inspiration"
    );

    private static final java.util.Map<String, String> CLASS_DISPLAY = java.util.Map.of(
            "fighter",   "§f{icon} §7Fighter",
            "mage",     "§f{icon} §7Mage",
            "tank",     "§f{icon} §7Tank",
            "marksman", "§f{icon} §7Marksman",
            "assassin", "§f{icon} §7Assassin",
            "support",  "§f{icon} §7Support"
    );

    private static String display(java.util.Map<String, String> map, String group, String id, String fallback) {
        String template = map.get(id);
        if (template == null) return fallback;
        String key = group + "." + id;
        return template.replace("{icon}", Icons.get(key)).replace("{font}", icon(key));
    }

    private String getLine1(Player player, PlayerStats stats) {
        double ad = stats.getPlayerAD(player);
        double ap = stats.getPlayerAP(player);
        return "§f" + Icons.get("stats.ad") + " §7" + String.format("%-4.0f", ad) + "  §f" + Icons.get("stats.ap") + " §7" + String.format("%-4.0f", ap);
    }

    private String getLine2(Player player, PlayerStats stats) {
        double ar = stats.getPlayerAR(player);
        double mr = stats.getPlayerMR(player);
        return "§f" + Icons.get("stats.ar") + " §7" + String.format("%-4.0f", ar) + "  §f" + Icons.get("stats.mr") + " §7" + String.format("%-4.0f", mr);
    }

    private String getLine3(Player player, PlayerStats stats) {
        double as = stats.getPlayerAS(player);
        double ch = stats.getPlayerCH(player);
        double roundedAS = Math.ceil(as * 100) / 100;
        String asFormatted = String.format("%.2f", roundedAS);
        return "§f" + Icons.get("stats.as") + " §7" + String.format("%-6s", asFormatted) + "§f" + Icons.get("stats.ch") + " §7" + String.format("%-4.0f", ch);
    }

    private String getLine4(Player player, PlayerStats stats) {
        double cc = stats.getPlayerCC(player);
        double ms = stats.getPlayerMS(player);
        String ccFormatted = String.format("%.0f", cc) + "%";
        return "§0.§f" + Icons.get("stats.cc") + " §7" + String.format("%-4s", ccFormatted) + "  §f" + Icons.get("stats.ms") + " §7" + String.format("%-4.0f", ms);
    }
}