package dev.ixpu.leaguemechanics.entity.player.spells;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.manager.KillSourceTracker;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class Smite extends SummonerSpell {

    public Smite(LeagueMechanics plugin) {
        super(plugin, "smite", "Smite", "leaguemechanics:smite", "minecraft:trident");
    }

    @Override
    public String getTimerColor() {
        return "§9";
    }

    @Override
    public double getDefaultCooldownSeconds() {
        return 90.0;
    }

    @Override
    public boolean isHitTriggered() {
        return true;
    }

    @Override
    public List<String> getDescription() {
        return List.of(
                "§7Hit a mob while holding this to deal §f" + String.format(Locale.ROOT, "%.0f", cfg("mob-hearts", 30.0))
                        + " §7true damage.",
                "§7Against players it deals §f" + String.format(Locale.ROOT, "%.0f", cfg("player-hearts", 5.0)) + " §7 instead.");
    }

    @Override
    public boolean onHit(Player attacker, LivingEntity target) {
        if (target instanceof Player victim) {
            KillSourceTracker.getInstance().setSource(victim, attacker);
            victim.damage(cfg("player-hearts", 5.0) * 2.0);
            return true;
        }
        if (target instanceof Mob mob) {
            mob.setKiller(attacker);
            mob.damage(cfg("mob-hearts", 30.0) * 2.0);
            return true;
        }
        return false;
    }
}
