package dev.ixpu.leaguemechanics.rune.slots.precision;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public class LastStand extends DamageWindowRune {

    private final double lowRatio;
    private final double lowDamagePercent;
    private final double criticalRatio;
    private final double criticalDamagePercent;

    public LastStand(ConfigurationSection config, CooldownGate gate) {
        super("last-stand", config, gate);
        this.lowRatio = config("low-health-threshold-percent", 60.0) / 100.0;
        this.lowDamagePercent = config("low-health-damage-percent", 5.0);
        this.criticalRatio = config("critical-health-threshold-percent", 30.0) / 100.0;
        this.criticalDamagePercent = config("critical-health-damage-percent", 11.0);
    }

    @Override
    protected double getDamageBonusPercent(Player attacker, LivingEntity target) {
        double ratio = healthRatio(attacker);
        if (ratio < criticalRatio) {
            return criticalDamagePercent;
        }
        if (ratio < lowRatio) {
            return lowDamagePercent;
        }
        return 0.0;
    }

    @Override
    protected boolean refreshesOnHit() {
        return true;
    }
}
