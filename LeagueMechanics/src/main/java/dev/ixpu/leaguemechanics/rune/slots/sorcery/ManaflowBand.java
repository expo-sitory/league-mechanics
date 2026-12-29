package dev.ixpu.leaguemechanics.rune.slots.sorcery;

import dev.ixpu.leaguemechanics.entity.player.abilities.AbilityCastType;
import dev.ixpu.leaguemechanics.entity.player.abilities.ClassAbilities;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class ManaflowBand extends SlotRune {

    private static final int MAX_FOOD_LEVEL = 20;

    private double hungerBars = 10.0;

    public ManaflowBand(ConfigurationSection config, CooldownGate gate) {
        super("manaflow-band", RunePath.SORCERY, RuneGroup.ROW_1, gate);

        double cooldown = 40.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.sorcery.slot-1.manaflow-band");
        if (section != null) {
            this.hungerBars = section.getDouble("hunger-bars", this.hungerBars);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onAbilityCast(Player caster, ClassAbilities skill, AbilityCastType context) {
        if (isOnCooldown(caster) || !context.hasAppliedCrowdControl()) {
            return;
        }
        int before = caster.getFoodLevel();
        if (before >= MAX_FOOD_LEVEL) {
            return;
        }

        int after = (int) Math.min(MAX_FOOD_LEVEL, before + Math.round(hungerBars * 2.0));
        caster.setFoodLevel(after);
        resetCooldown(caster);

    }
}
