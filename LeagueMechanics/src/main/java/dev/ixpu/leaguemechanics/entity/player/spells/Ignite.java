package dev.ixpu.leaguemechanics.entity.player.spells;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.debuff.DebuffType;
import dev.ixpu.leaguemechanics.manager.DebuffManager;
import dev.ixpu.leaguemechanics.manager.KillSourceTracker;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class Ignite extends SummonerSpell {

    public Ignite(LeagueMechanics plugin) {
        super(plugin, "ignite", "Ignite", "leaguemechanics:ignite", "minecraft:fire_charge");
    }

    @Override
    public String getTimerColor() {
        return "§c";
    }

    @Override
    public double getDefaultCooldownSeconds() {
        return 180.0;
    }

    @Override
    public boolean isHitTriggered() {
        return true;
    }

    @Override
    public List<String> getDescription() {
        return List.of(
                "§7Hit a player while holding this to inflame them",
                "§7and apply grievous wounds for §f" + String.format(Locale.ROOT, "%.0f", cfg("duration-seconds", 5.0)) + " §7seconds.");
    }

    @Override
    public boolean onHit(Player attacker, LivingEntity target) {
        if (!(target instanceof Player victim)) return false;
        int ticks = Math.max(1, (int) Math.round(cfg("duration-seconds", 5.0) * 20.0));
        DebuffManager debuffs = DebuffManager.getInstance();
        debuffs.applyDebuff(victim, DebuffType.INFLAME, ticks, attacker);
        debuffs.applyDebuff(victim, DebuffType.GRIEVOUS_WOUNDS, ticks, attacker);

        KillSourceTracker.getInstance().setSource(victim, attacker);
        victim.setFireTicks(Math.max(1, (int) Math.round(cfg("fire-seconds", 5.0) * 20.0)));
        return true;
    }
}
