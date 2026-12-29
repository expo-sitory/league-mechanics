package dev.ixpu.leaguemechanics.rune.slots.precision;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class LegendBloodline extends AbsorbLife.LegendRune {

    private final double lifeStealPerStack;

    public LegendBloodline(ConfigurationSection config, CooldownGate gate) {
        super("legend-bloodline", config, gate);
        this.lifeStealPerStack = config("life-steal-per-stack", 0.45);
    }

    @Override
    public double getBonusLifeSteal(Player player) {
        return lifeStealPerStack * getStacks(player);
    }
}
