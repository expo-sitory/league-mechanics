package dev.ixpu.leaguemechanics.rune.slots.resolve;

import dev.ixpu.leaguemechanics.entity.player.PlayerKDA;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class Overgrowth extends SlotRune {

    private int maxStacks = 5;
    private int takedownsPerStack = 1;
    private double healthRegenPerStack = 3.0;

    public Overgrowth(ConfigurationSection config, CooldownGate gate) {
        super("overgrowth", RunePath.RESOLVE, RuneGroup.ROW_3, gate);

        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.resolve.slot-3.overgrowth");
        if (section != null) {
            this.maxStacks = Math.max(1, section.getInt("max-stacks", this.maxStacks));
            this.takedownsPerStack = Math.max(1, section.getInt("takedowns-per-stack", this.takedownsPerStack));
            this.healthRegenPerStack = section.getDouble("health-regen-per-stack", this.healthRegenPerStack);
        }
    }

    public int getStacks(Player player) {
        PlayerKDA kda = PlayerKDA.getInstance();
        int takedowns = Math.max(0, kda.getKills(player.getUniqueId()) + kda.getAssists(player.getUniqueId()));
        return Math.min(maxStacks, takedowns / takedownsPerStack);
    }

    @Override
    public double getBonusHealthRegen(Player player) {
        return healthRegenPerStack * getStacks(player);
    }

    @Override
    public String getDisplaySection(Player player) {
        return "§f" + icon() + " §6" + getStacks(player);
    }
}
