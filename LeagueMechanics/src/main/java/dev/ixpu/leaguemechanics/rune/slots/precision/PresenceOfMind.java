package dev.ixpu.leaguemechanics.rune.slots.precision;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class PresenceOfMind extends SlotRune {

    private static final int MAX_FOOD_LEVEL = 20;

    private double saturationRestored = 20.0;

    public PresenceOfMind(ConfigurationSection config, CooldownGate gate) {
        super("presence-of-mind", RunePath.PRECISION, RuneGroup.ROW_1, gate);

        double cooldown = 20.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.precision.slot-1.presence-of-mind");
        if (section != null) {
            this.saturationRestored = section.getDouble("saturation-restored", this.saturationRestored);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onTakedown(Player attacker, Player victim, boolean isKill) {
        if (isOnCooldown(attacker)) {
            return;
        }

        int foodLevel = (int) Math.min(MAX_FOOD_LEVEL, attacker.getFoodLevel() + Math.round(saturationRestored));
        attacker.setFoodLevel(foodLevel);
        attacker.setSaturation((float) Math.min(foodLevel, attacker.getSaturation() + saturationRestored));
        resetCooldown(attacker);

        DebugLogger.debug(attacker, "§f[§dSource§f] [§bPresence of Mind§f] Restored §d" + round2(saturationRestored) + " §fsaturation (" + (isKill ? "kill" : "assist") + ")");
    }
}
