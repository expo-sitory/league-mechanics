package dev.ixpu.leaguemechanics.rune.slots.resolve;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Objects;

public class Revitalize extends SlotRune {

    private double healingMultiplier = 5.0;
    private double receivedBonusPercent = 10.0;
    private double thresholdRatio = 0.40;

    public Revitalize(ConfigurationSection config, CooldownGate gate) {
        super("revitalize", RunePath.RESOLVE, RuneGroup.ROW_3, gate);

        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.resolve.slot-3.revitalize");
        if (section != null) {
            this.healingMultiplier = section.getDouble("healing-multiplier", this.healingMultiplier);
            this.receivedBonusPercent = section.getDouble("received-bonus-percent", this.receivedBonusPercent);
            this.thresholdRatio = section.getDouble("health-threshold-percent", this.thresholdRatio * 100.0) / 100.0;
        }
    }

    @Override
    public double getBonusHealingMultiplier(Player player) {
        return healingMultiplier;
    }

    @Override
    public double getBonusHealingReceivedPercent(Player player) {
        double maxHealth = Objects.requireNonNull(player.getAttribute(Attribute.MAX_HEALTH)).getValue();
        if (maxHealth <= 0 || player.getHealth() / maxHealth >= thresholdRatio) {
            return 0.0;
        }
        return receivedBonusPercent;
    }
}
