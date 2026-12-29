package dev.ixpu.leaguemechanics.entity.player.spells;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.debuff.DebuffType;
import dev.ixpu.leaguemechanics.manager.DebuffManager;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class Exhaust extends SummonerSpell {

    public Exhaust(LeagueMechanics plugin) {
        super(plugin, "exhaust", "Exhaust", "leaguemechanics:exhaust", "minecraft:cobweb");
    }

    @Override
    public String getTimerColor() {
        return "§5";
    }

    @Override
    public double getDefaultCooldownSeconds() {
        return 210.0;
    }

    @Override
    public boolean isHitTriggered() {
        return true;
    }

    @Override
    public List<String> getDescription() {
        return List.of(
                "§7Hit a player while holding this to slow them by",
                "§f" + String.format(Locale.ROOT, "%.0f", cfg("slow-percent", 40.0)) + "% §7for §f"
                        + String.format(Locale.ROOT, "%.0f", cfg("slow-seconds", 3.0)) + " §7seconds.");
    }

    @Override
    public boolean onHit(Player attacker, LivingEntity target) {
        if (!(target instanceof Player victim)) return false;
        int ticks = Math.max(1, (int) Math.round(cfg("slow-seconds", 3.0) * 20.0));
        DebuffManager.getInstance().applyDebuff(victim, DebuffType.SLOW, ticks, cfg("slow-percent", 40.0), attacker);
        return true;
    }
}
