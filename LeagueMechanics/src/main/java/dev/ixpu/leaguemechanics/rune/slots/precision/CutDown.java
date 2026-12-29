package dev.ixpu.leaguemechanics.rune.slots.precision;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public class CutDown extends DamageWindowRune {

    private final double damagePercent;
    private final double thresholdRatio;

    public CutDown(ConfigurationSection config, CooldownGate gate) {
        super("cut-down", config, gate);
        this.damagePercent = config("damage-percent", 8.0);
        this.thresholdRatio = config("health-threshold-percent", 60.0) / 100.0;
    }

    @Override
    protected double getDamageBonusPercent(Player attacker, LivingEntity target) {
        return healthRatio(target) > thresholdRatio ? damagePercent : 0.0;
    }
}
