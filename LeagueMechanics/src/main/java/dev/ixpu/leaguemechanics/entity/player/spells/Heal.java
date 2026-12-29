package dev.ixpu.leaguemechanics.entity.player.spells;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.entity.player.abilities.fighter.UndyingRage;
import dev.ixpu.leaguemechanics.entity.player.abilities.support.SupportEffects;
import dev.ixpu.leaguemechanics.manager.SpellCastingManager;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class Heal extends SummonerSpell {

    public Heal(LeagueMechanics plugin) {
        super(plugin, "heal", "Heal", "leaguemechanics:heal", "minecraft:glistering_melon_slice");
    }

    @Override
    public String getTimerColor() {
        return "§a";
    }

    @Override
    public double getDefaultCooldownSeconds() {
        return 240.0;
    }

    private double getRadius() {
        return Math.max(1.0, cfg("radius", 5.0));
    }

    @Override
    public List<String> getDescription() {
        return List.of(
                "§7Heal yourself and party members within §f" + String.format(Locale.ROOT, "%.0f", getRadius()) + " §7blocks",
                "§7for §f" + String.format(Locale.ROOT, "%.0f", cfg("hearts", 20.0)) + " - 38 (level based bonus) §7missing health",
                "§7and grants §f" + String.format(Locale.ROOT, "%.0f", cfg("movement-speed", 30.0))
                        + "% §7bonus movement speed for §f" + String.format(Locale.ROOT, "%.0f", cfg("movement-speed-seconds", 1.0)) + "§7second.");
    }

    @Override
    public boolean cast(Player caster) {
        double healHealth = cfg("hearts", 20.0) * levelBonus(caster) * 2.0;
        double movementSpeed = cfg("movement-speed", 30.0);
        double movementSeconds = cfg("movement-speed-seconds", 1.0);
        SpellCastingManager manager = SpellCastingManager.getInstance();

        for (Player target : SupportEffects.partyInRange(caster, getRadius())) {
            if (!UndyingRage.isActive(target)) {
                double max = Objects.requireNonNull(target.getAttribute(Attribute.MAX_HEALTH)).getValue();
                double amount = healHealth * PlayerStats.getOrCreate(target).getEffectiveHealingMultiplier(target);
                target.setHealth(Math.min(max, target.getHealth() + amount));
            }
            manager.addEffect(target, getId(), movementSpeed, 0.0, movementSeconds);
            target.getWorld().spawnParticle(Particle.HEART, target.getLocation().add(0, 1.2, 0), 6, 0.4, 0.4, 0.4, 0.0);
        }
        caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);
        return true;
    }
}
