package dev.ixpu.leaguemechanics.rune.slots.precision;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class LegendAlacrity extends AbsorbLife.LegendRune {

    private final double attackSpeedAtMax;

    public LegendAlacrity(ConfigurationSection config, CooldownGate gate) {
        super("legend-alacrity", config, gate);
        this.attackSpeedAtMax = config("attack-speed-at-max-stacks", 18.0);
    }

    @Override
    public double getBonusAttackSpeed(Player player) {
        return attackSpeedAtMax * stackRatio(player);
    }
}
