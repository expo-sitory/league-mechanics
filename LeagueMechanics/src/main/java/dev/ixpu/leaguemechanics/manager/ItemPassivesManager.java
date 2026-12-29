package dev.ixpu.leaguemechanics.manager;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.item.ItemStatsData;
import dev.ixpu.leaguemechanics.item.ItemStatsRegistry;
import dev.ixpu.leaguemechanics.util.CooldownHandler;
import dev.ixpu.leaguemechanics.util.CooldownDisplay;
import dev.ixpu.leaguemechanics.util.ItemModifier;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ItemPassivesManager {
    private static ItemPassivesManager instance;

    private final Map<String, Map<UUID, Integer>> killCounts = new HashMap<>();
    private final Map<String, Map<UUID, Boolean>> passiveDisabled = new HashMap<>();
    private final Map<String, CooldownHandler> passiveCooldowns = new HashMap<>();

    public static ItemPassivesManager getInstance() {
        if (instance == null) {
            instance = new ItemPassivesManager();
        }
        return instance;
    }

    public int getKillCount(Player player, String itemId) {
        UUID uuid = player.getUniqueId();
        return killCounts.computeIfAbsent(itemId, k -> new HashMap<>()).getOrDefault(uuid, 0);
    }

    public void addKill(Player player, String itemId) {
        UUID uuid = player.getUniqueId();
        killCounts.computeIfAbsent(itemId, k -> new HashMap<>()).put(uuid, getKillCount(player, itemId) + 1);
    }

    public boolean isPassiveDisabled(Player player, String itemId) {
        UUID uuid = player.getUniqueId();
        return passiveDisabled.computeIfAbsent(itemId, k -> new HashMap<>()).getOrDefault(uuid, false);
    }

    public void disablePassive(Player player, String itemId) {
        UUID uuid = player.getUniqueId();
        passiveDisabled.computeIfAbsent(itemId, k -> new HashMap<>()).put(uuid, true);
    }

    public void setKillCount(Player player, String itemId, int count) {
        UUID uuid = player.getUniqueId();
        killCounts.computeIfAbsent(itemId, k -> new HashMap<>()).put(uuid, count);
    }

    /**
     * Shortens every running item passive cooldown by a fraction of its remaining time.
     *
     * @return true if at least one cooldown was shortened
     */
    public boolean reduceCooldowns(Player player, double fraction) {
        boolean reduced = false;
        for (Map.Entry<String, CooldownHandler> entry : passiveCooldowns.entrySet()) {
            if (entry.getValue().reduceRemainingCooldown(player, fraction)) {
                reduced = true;
                syncItemCooldown(player, entry.getKey());
            }
        }
        return reduced;
    }

    public boolean isOnCooldown(Player player, String passiveId) {
        if (player == null) return false;
        CooldownHandler handler = passiveCooldowns.get(passiveId);
        return handler != null && handler.isOnCooldown(player);
    }

    public void setCooldown(Player player, String passiveId, int durationTicks) {
        if (player == null) return;
        CooldownHandler handler = passiveCooldowns.computeIfAbsent(passiveId, CooldownHandler::new);
        if (durationTicks <= 0) {
            handler.clearPlayerCooldown(player);
            syncItemCooldown(player, passiveId);
            return;
        }
        handler.setCooldownSeconds(durationTicks / 20.0);
        handler.resetCooldown(player);
        syncItemCooldown(player, passiveId);
    }

    private NamespacedKey itemCooldownGroup(String passiveId) {
        return new NamespacedKey(LeagueMechanics.getInstance(), "cooldown_item_" + passiveId);
    }

    private boolean hasPassive(ItemStack item, String passiveId) {
        String itemId = ItemModifier.getItemId(item);
        if (itemId == null) return false;
        if (itemId.equals(passiveId)) return true;
        ItemStatsRegistry registry = ItemStatsData.getInstance().getItem(itemId);
        return registry != null && registry.hasPassive() && passiveId.equals(registry.getPassiveId());
    }

    /** Shows the passive's remaining cooldown on the player's items that carry it. */
    public void syncItemCooldown(Player player, String passiveId) {
        CooldownDisplay.sync(player, itemCooldownGroup(passiveId), item -> hasPassive(item, passiveId),
                getRemainingCooldownSeconds(player, passiveId));
    }

    /** Shows every running passive cooldown on the items again, for example after joining. */
    public void syncItemCooldowns(Player player) {
        for (String passiveId : passiveCooldowns.keySet()) {
            if (getRemainingCooldownSeconds(player, passiveId) > 0) syncItemCooldown(player, passiveId);
        }
    }

    public double getRemainingCooldownSeconds(Player player, String passiveId) {
        if (player == null) return 0;
        CooldownHandler handler = passiveCooldowns.get(passiveId);
        return handler == null ? 0 : handler.getRemainingCooldown(player);
    }
}