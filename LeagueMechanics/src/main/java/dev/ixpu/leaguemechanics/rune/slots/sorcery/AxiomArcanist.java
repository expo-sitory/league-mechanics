package dev.ixpu.leaguemechanics.rune.slots.sorcery;

import dev.ixpu.leaguemechanics.entity.player.abilities.AbilityCastType;
import dev.ixpu.leaguemechanics.entity.player.abilities.ClassAbilities;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class AxiomArcanist extends SlotRune {

    private double bonusPercent = 12.0;

    public AxiomArcanist(ConfigurationSection config, CooldownGate gate) {
        super("axiom-arcanist", RunePath.SORCERY, RuneGroup.ROW_1, gate);

        double cooldown = 10.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.sorcery.slot-1.axiom-arcanist");
        if (section != null) {
            this.bonusPercent = section.getDouble("bonus-percent", this.bonusPercent);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onAbilityCastStart(Player caster, ClassAbilities skill, AbilityCastType context) {
        if (isOnCooldown(caster)) {
            return;
        }
        context.setEffectMultiplier(1.0 + bonusPercent / 100.0);
    }

    @Override
    public void onAbilityCast(Player caster, ClassAbilities skill, AbilityCastType context) {
        if (isOnCooldown(caster) || !context.wasEffectAmplified()) {
            return;
        }
        resetCooldown(caster);

        DebugLogger.debug(caster, "§f[§dSource§f] [§bAxiom Arcanist§f] §d" + skill.getDisplayName() + " §famplified by §d" + round2(bonusPercent) + "%");
    }
}
