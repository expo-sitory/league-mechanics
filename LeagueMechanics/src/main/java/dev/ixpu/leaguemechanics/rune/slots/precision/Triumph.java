package dev.ixpu.leaguemechanics.rune.slots.precision;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Objects;

public class Triumph extends SlotRune {

    private double maxHealthPercent = 2.5;
    private double missingHealthPercent = 5.0;

    public Triumph(ConfigurationSection config, CooldownGate gate) {
        super("triumph", RunePath.PRECISION, RuneGroup.ROW_1, gate);

        double cooldown = 20.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.precision.slot-1.triumph");
        if (section != null) {
            this.maxHealthPercent = section.getDouble("max-health-percent", this.maxHealthPercent);
            this.missingHealthPercent = section.getDouble("missing-health-percent", this.missingHealthPercent);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onTakedown(Player attacker, Player victim, boolean isKill) {
        if (isOnCooldown(attacker)) {
            return;
        }

        double maxHealth = Objects.requireNonNull(attacker.getAttribute(Attribute.MAX_HEALTH)).getValue();
        double missingHealth = Math.max(0, maxHealth - attacker.getHealth());
        double amount = maxHealth * (maxHealthPercent / 100.0) + missingHealth * (missingHealthPercent / 100.0);

        double healed = healPlayerRaw(attacker, amount);
        if (healed <= 0) {
            return;
        }
        resetCooldown(attacker);

        DebugLogger.debug(attacker, "§f[§dSource§f] [§6Triumph§f] Healed §d" + round2(healed) + " §fHP (" + (isKill ? "kill" : "assist") + ")");
    }
}
