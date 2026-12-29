package dev.ixpu.leaguemechanics.rune.slots.domination;

import dev.ixpu.leaguemechanics.entity.player.PlayerKDA;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.Icons;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public abstract class HunterRune extends SlotRune {

    private final ConfigurationSection section;
    private final int maxStacks;

    protected HunterRune(String id, ConfigurationSection config, CooldownGate gate) {
        super(id, RunePath.DOMINATION, RuneGroup.ROW_3, gate);
        this.section = config.getConfigurationSection("runes.primary-slots.domination.slot-3." + id);
        this.maxStacks = Math.max(1, (int) config("max-stacks", 5));
    }

    protected double config(String key, double fallback) {
        return section == null ? fallback : section.getDouble(key, fallback);
    }

    public int getStacks(Player player) {
        return Math.min(maxStacks, Math.max(0, PlayerKDA.getInstance().getKills(player.getUniqueId())));
    }

    @Override
    public String getDisplaySection(Player player) {
        return "§f" + Icons.get("rune-slots." + getId()) + " §c" + getStacks(player);
    }
}
