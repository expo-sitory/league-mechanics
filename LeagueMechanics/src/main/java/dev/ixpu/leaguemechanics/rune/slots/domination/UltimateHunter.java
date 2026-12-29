package dev.ixpu.leaguemechanics.rune.slots.domination;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class UltimateHunter extends HunterRune {

    private final double abilityHastePerStack;

    public UltimateHunter(ConfigurationSection config, CooldownGate gate) {
        super("ultimate-hunter", config, gate);
        this.abilityHastePerStack = config("ability-haste-per-stack", 6.0);
    }

    @Override
    public double getBonusAbilityHaste(Player player) {
        return abilityHastePerStack * getStacks(player);
    }
}
