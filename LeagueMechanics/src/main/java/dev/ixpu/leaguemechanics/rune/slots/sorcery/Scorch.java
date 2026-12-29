package dev.ixpu.leaguemechanics.rune.slots.sorcery;

import dev.ixpu.leaguemechanics.debuff.DebuffType;
import dev.ixpu.leaguemechanics.entity.player.abilities.AbilityCastType;
import dev.ixpu.leaguemechanics.entity.player.abilities.ClassAbilities;
import dev.ixpu.leaguemechanics.manager.DebuffManager;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class Scorch extends SlotRune {

    private double inflameSeconds = 3.0;

    public Scorch(ConfigurationSection config, CooldownGate gate) {
        super("scorch", RunePath.SORCERY, RuneGroup.ROW_3, gate);

        double cooldown = 10.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.sorcery.slot-3.scorch");
        if (section != null) {
            this.inflameSeconds = section.getDouble("inflame-seconds", this.inflameSeconds);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onAbilityCast(Player caster, ClassAbilities skill, AbilityCastType context) {
        if (isOnCooldown(caster) || context.getDamagedPlayers().isEmpty()) {
            return;
        }

        int ticks = Math.max(1, (int) Math.round(inflameSeconds * 20.0));
        for (Player target : context.getDamagedPlayers()) {
            if (target.isOnline() && !target.isDead()) {
                DebuffManager.getInstance().applyDebuff(target, DebuffType.INFLAME, ticks);
            }
        }
        resetCooldown(caster);

    }
}
