package dev.ixpu.leaguemechanics.rune.slots.sorcery;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class AbsoluteFocus extends SlotRune {

    private double adaptiveDamagePercent = 1.8;

    public AbsoluteFocus(ConfigurationSection config, CooldownGate gate) {
        super("absolute-focus", RunePath.SORCERY, RuneGroup.ROW_2, gate);

        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.sorcery.slot-2.absolute-focus");
        if (section != null) {
            this.adaptiveDamagePercent = section.getDouble("adaptive-damage-percent", this.adaptiveDamagePercent);
        }
    }

    @Override
    public double getBonusAdaptiveDamagePercent(Player player) {
        return adaptiveDamagePercent * levelBonus(player);
    }
}
