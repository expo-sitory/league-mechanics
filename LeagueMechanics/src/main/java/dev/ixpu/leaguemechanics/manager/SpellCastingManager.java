package dev.ixpu.leaguemechanics.manager;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.debuff.DebuffType;
import dev.ixpu.leaguemechanics.entity.player.spells.SummonerSpell;
import dev.ixpu.leaguemechanics.util.ActionBarEntry;
import dev.ixpu.leaguemechanics.util.Icons;
import dev.ixpu.leaguemechanics.util.CooldownDisplay;
import dev.ixpu.leaguemechanics.util.ItemModifier;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SpellCastingManager {
    public enum SelectResult {
        OK, INVALID_SLOT, DUPLICATE, ALREADY_SELECTED, INVENTORY_FULL
    }

    public static final int SLOT_COUNT = 2;

    private record ActiveEffect(double movementSpeed, double tenacity, long endMillis) {}

    private static SpellCastingManager instance;

    private final LeagueMechanics plugin;
    private final NamespacedKey[] selectedKeys = new NamespacedKey[SLOT_COUNT];
    private final NamespacedKey itemKey;

    private final Map<String, SummonerSpell> spells = new LinkedHashMap<>();
    private final Map<UUID, Map<String, Long>> cooldownEnds = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, ActiveEffect>> effects = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> lastAttemptTick = new HashMap<>();

    private SpellCastingManager(LeagueMechanics plugin) {
        this.plugin = plugin;
        for (int i = 0; i < SLOT_COUNT; i++) {
            selectedKeys[i] = new NamespacedKey(plugin, "summoner_spell_" + (i + 1));
        }
        this.itemKey = new NamespacedKey(plugin, "summoner_spell_item");
    }

    public static SpellCastingManager getInstance() {
        if (instance == null) {
            instance = new SpellCastingManager(LeagueMechanics.getInstance());
        }
        return instance;
    }

    public void register(SummonerSpell spell) {
        spells.put(spell.getId().toLowerCase(Locale.ROOT), spell);
    }

    public SummonerSpell get(String id) {
        if (id == null) return null;
        return spells.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<SummonerSpell> all() {
        return spells.values();
    }

    // ---------------------------------------------------------------- selection

    private String getSelectedId(Player player, int slot) {
        return player.getPersistentDataContainer().get(selectedKeys[slot - 1], PersistentDataType.STRING);
    }

    public SummonerSpell getSelectedSpell(Player player, int slot) {
        if (slot < 1 || slot > SLOT_COUNT) return null;
        return get(getSelectedId(player, slot));
    }

    public List<SummonerSpell> getSelectedSpells(Player player) {
        List<SummonerSpell> selected = new ArrayList<>();
        for (int slot = 1; slot <= SLOT_COUNT; slot++) {
            SummonerSpell spell = getSelectedSpell(player, slot);
            if (spell != null) selected.add(spell);
        }
        return selected;
    }

    public boolean isSelected(Player player, SummonerSpell spell) {
        for (SummonerSpell selected : getSelectedSpells(player)) {
            if (selected.getId().equals(spell.getId())) return true;
        }
        return false;
    }

    public SelectResult select(Player player, int slot, SummonerSpell spell) {
        if (slot < 1 || slot > SLOT_COUNT) return SelectResult.INVALID_SLOT;

        for (int other = 1; other <= SLOT_COUNT; other++) {
            if (other != slot && spell.getId().equals(getSelectedId(player, other))) return SelectResult.DUPLICATE;
        }

        if (spell.getId().equals(getSelectedId(player, slot)) && hasItem(player, spell.getId())) {
            return SelectResult.ALREADY_SELECTED;
        }

        SummonerSpell old = getSelectedSpell(player, slot);
        boolean replacesItem = old != null && hasItem(player, old.getId());
        if (!replacesItem && player.getInventory().firstEmpty() == -1) return SelectResult.INVENTORY_FULL;

        if (old != null) removeItems(player, old.getId());
        player.getPersistentDataContainer().set(selectedKeys[slot - 1], PersistentDataType.STRING, spell.getId());
        giveItem(player, spell);
        return SelectResult.OK;
    }

    public void clearSlot(Player player, int slot) {
        if (slot < 1 || slot > SLOT_COUNT) return;
        String id = getSelectedId(player, slot);
        player.getPersistentDataContainer().remove(selectedKeys[slot - 1]);
        if (id != null) removeItems(player, id);
    }

    // -------------------------------------------------------------------- items

    public String getSpellId(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
    }

    public boolean isSpellItem(ItemStack item) {
        return getSpellId(item) != null;
    }

    private boolean hasItem(Player player, String spellId) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (spellId.equalsIgnoreCase(getSpellId(item))) return true;
        }
        return false;
    }

    private void removeItems(Player player, String spellId) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (spellId.equalsIgnoreCase(getSpellId(contents[i]))) inv.setItem(i, null);
        }
        if (spellId.equalsIgnoreCase(getSpellId(player.getItemOnCursor()))) player.setItemOnCursor(null);
    }

    public ItemStack createItem(Player player, SummonerSpell spell) {
        ItemStack item = new ItemStack(Material.NETHERITE_INGOT);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§f" + spell.getDisplayName());
            meta.setMaxStackSize(1);

            List<String> lore = new ArrayList<>(spell.getDescription());
            lore.add("");
            lore.add("§7ᴄᴏᴏʟᴅᴏᴡɴ: §f" + formatSeconds(spell.getCooldownSeconds(player)));
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, spell.getId());
            CooldownDisplay.assignGroup(meta, itemCooldownGroup(spell));
            item.setItemMeta(meta);
        }
        ItemModifier.setItemModel(item, resolveModel(player, spell));
        return item;
    }

    private String resolveModel(Player player, SummonerSpell spell) {
        boolean hasPack = plugin.getConfig().getBoolean("general-settings.assume-client-pack", false)
                || player.getResourcePackStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED;
        return hasPack ? spell.getModel() : spell.getFallbackModel();
    }

    private boolean giveItem(Player player, SummonerSpell spell) {
        PlayerInventory inv = player.getInventory();
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack existing = inv.getItem(i);
            if (existing == null || existing.getType().isAir()) {
                slot = i;
                break;
            }
        }
        if (slot == -1) slot = inv.firstEmpty();
        if (slot == -1) return false;
        inv.setItem(slot, createItem(player, spell));
        return true;
    }

    /** Makes sure the player has exactly one item for each selected spell, and none for anything else. */
    public void ensureItems(Player player) {
        if (!player.isOnline()) return;

        Set<String> wanted = new HashSet<>();
        for (SummonerSpell spell : getSelectedSpells(player)) wanted.add(spell.getId());

        Set<String> found = new HashSet<>();
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            String id = getSpellId(contents[i]);
            if (id == null) continue;
            if (wanted.contains(id) && found.add(id)) continue;
            inv.setItem(i, null);
        }
        for (SummonerSpell spell : getSelectedSpells(player)) {
            if (!found.contains(spell.getId())) giveItem(player, spell);
        }
        syncItemCooldowns(player);
    }

    private NamespacedKey itemCooldownGroup(SummonerSpell spell) {
        return new NamespacedKey(plugin, "cooldown_spell_" + spell.getId());
    }

    /** Shows each selected spell's remaining cooldown on its item. */
    public void syncItemCooldowns(Player player) {
        for (SummonerSpell spell : getSelectedSpells(player)) {
            CooldownDisplay.sync(player, itemCooldownGroup(spell), this::getSpellId, spell.getId(),
                    getRemainingCooldownSeconds(player, spell));
        }
    }

    public void refreshModels(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            SummonerSpell spell = get(getSpellId(item));
            if (spell != null) ItemModifier.setItemModel(item, resolveModel(player, spell));
        }
    }

    // ------------------------------------------------------------------ casting

    public void tryCast(Player player, ItemStack item) {
        int tick = Bukkit.getCurrentTick();
        Integer last = lastAttemptTick.put(player.getUniqueId(), tick);
        if (last != null && last == tick) return;

        SummonerSpell spell = get(getSpellId(item));
        if (spell == null || !isSelected(player, spell)) {
            player.sendMessage(Component.text("§cThis summoner spell isn't selected anymore."));
            return;
        }
        if (spell.isHitTriggered()) {
            player.sendMessage(Component.text("§7" + spell.getDisplayName() + " triggers when you hit a target while holding it."));
            return;
        }

        DebuffManager debuffs = DebuffManager.getInstance();
        if ((debuffs.hasDebuff(player, DebuffType.STUN) || debuffs.hasDebuff(player, DebuffType.GROUNDED))
                && !spell.canCastWhileCrowdControlled()) {
            player.sendMessage(Component.text("§cYou can't cast " + spell.getDisplayName() + " right now."));
            return;
        }

        double remaining = getRemainingCooldownSeconds(player, spell);
        if (remaining > 0) {
            player.sendMessage(Component.text("§c" + spell.getDisplayName() + " is on cooldown §7("
                    + String.format(Locale.ROOT, "%.1f", remaining) + "s)"));
            return;
        }

        if (!spell.cast(player)) return;
        startCooldown(player, spell);
    }

    /** Called on a melee hit, hit spells trigger when the matching spell item is held. */
    public void onMeleeHit(Player attacker, LivingEntity target) {
        SummonerSpell spell = get(getSpellId(attacker.getInventory().getItemInMainHand()));
        if (spell == null || !spell.isHitTriggered() || !isSelected(attacker, spell)) return;
        if (getRemainingCooldownSeconds(attacker, spell) > 0) return;
        if (spell.onHit(attacker, target)) startCooldown(attacker, spell);
    }

    // ---------------------------------------------------------------- cooldowns

    public void startCooldown(Player player, SummonerSpell spell) {
        long end = System.currentTimeMillis() + (long) (spell.getCooldownSeconds(player) * 1000.0);
        cooldownEnds.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>()).put(spell.getId(), end);
        syncItemCooldowns(player);
    }

    public double getRemainingCooldownSeconds(Player player, SummonerSpell spell) {
        Map<String, Long> map = cooldownEnds.get(player.getUniqueId());
        if (map == null) return 0.0;
        Long end = map.get(spell.getId());
        if (end == null) return 0.0;
        return Math.max(0.0, (end - System.currentTimeMillis()) / 1000.0);
    }

    /** Shortens every running summoner spell cooldown by a fraction of its remaining time. */
    public boolean reduceCooldowns(Player player, double fraction) {
        Map<String, Long> map = cooldownEnds.get(player.getUniqueId());
        if (map == null || fraction <= 0) return false;
        long now = System.currentTimeMillis();
        boolean reduced = false;
        for (Map.Entry<String, Long> entry : map.entrySet()) {
            long remaining = entry.getValue() - now;
            if (remaining <= 0) continue;
            long reduction = (long) (remaining * Math.min(1.0, fraction));
            if (reduction <= 0) continue;
            entry.setValue(entry.getValue() - reduction);
            reduced = true;
        }
        if (reduced) syncItemCooldowns(player);
        return reduced;
    }

    // ------------------------------------------------------------------ effects

    /** Gives the player a timed movement speed and tenacity bonus, keyed by the spell id. */
    public void addEffect(Player player, String key, double movementSpeed, double tenacity, double seconds) {
        long end = System.currentTimeMillis() + (long) (seconds * 1000.0);
        effects.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>())
                .put(key, new ActiveEffect(movementSpeed, tenacity, end));
        refreshMovementSpeed(player);

        long ticks = Math.max(1L, Math.round(seconds * 20.0)) + 1L;
        Bukkit.getScheduler().runTaskLater(plugin, () -> expireEffects(player), ticks);
    }

    private void expireEffects(Player player) {
        Map<String, ActiveEffect> map = effects.get(player.getUniqueId());
        if (map == null) return;
        long now = System.currentTimeMillis();
        boolean removed = map.values().removeIf(effect -> effect.endMillis() <= now);
        if (map.isEmpty()) effects.remove(player.getUniqueId());
        if (removed) refreshMovementSpeed(player);
    }

    private void refreshMovementSpeed(Player player) {
        if (player.isOnline()) plugin.getPlayerEventListener().applyMovementSpeed(player);
    }

    public double getMovementSpeedBonus(Player player) {
        Map<String, ActiveEffect> map = effects.get(player.getUniqueId());
        if (map == null) return 0.0;
        long now = System.currentTimeMillis();
        double total = 0.0;
        for (ActiveEffect effect : map.values()) {
            if (effect.endMillis() > now) total += effect.movementSpeed();
        }
        return total;
    }

    public double getTenacityBonus(Player player) {
        Map<String, ActiveEffect> map = effects.get(player.getUniqueId());
        if (map == null) return 0.0;
        long now = System.currentTimeMillis();
        double total = 0.0;
        for (ActiveEffect effect : map.values()) {
            if (effect.endMillis() > now) total += effect.tenacity();
        }
        return total;
    }

    // ---------------------------------------------------------------- action bar

    /** True while one of the player's spell effects is running, cooldowns show on the items instead. */
    public boolean isBusy(Player player) {
        Map<String, ActiveEffect> map = effects.get(player.getUniqueId());
        long now = System.currentTimeMillis();
        if (map != null) {
            for (ActiveEffect effect : map.values()) {
                if (effect.endMillis() > now) return true;
            }
        }
        return false;
    }

    public List<ActionBarEntry> getActionBarEntries(Player player) {
        List<ActionBarEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        Map<String, ActiveEffect> map = effects.get(player.getUniqueId());
        if (map != null) {
            for (Map.Entry<String, ActiveEffect> entry : map.entrySet()) {
                double remaining = (entry.getValue().endMillis() - now) / 1000.0;
                if (remaining <= 0) continue;
                SummonerSpell spell = get(entry.getKey());
                String icon = spell != null ? Icons.get(spell.getIconKey()) : "";
                String color = spell != null ? spell.getTimerColor() : "§b";
                entries.add(new ActionBarEntry("spell-effect:" + entry.getKey(),
                        "§f" + icon + " " + color + String.format(Locale.ROOT, "%.1fs", remaining)));
            }
        }
        return entries;
    }

    public void forgetPlayer(UUID uuid) {
        lastAttemptTick.remove(uuid);
        effects.remove(uuid);
    }

    private static String formatSeconds(double seconds) {
        if (seconds == Math.rint(seconds)) return (long) seconds + "s";
        return String.format(Locale.ROOT, "%.1fs", seconds);
    }
}
