package dev.ixpu.leaguemechanics.rune.slots.precision;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class LegendHaste extends AbsorbLife.LegendRune {

    private final double abilityHasteAtMax;

    public LegendHaste(ConfigurationSection config, CooldownGate gate) {
        super("legend-haste", config, gate);
        this.abilityHasteAtMax = config("ability-haste-at-max-stacks", 15.0);
    }

    @Override
    public double getBonusAbilityHaste(Player player) {
        return abilityHasteAtMax * stackRatio(player);
    }
}
