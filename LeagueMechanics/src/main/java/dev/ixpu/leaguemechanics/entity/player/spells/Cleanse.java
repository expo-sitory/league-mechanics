package dev.ixpu.leaguemechanics.entity.player.spells;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.manager.DebuffManager;
import dev.ixpu.leaguemechanics.manager.SpellCastingManager;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class Cleanse extends SummonerSpell {

    public Cleanse(LeagueMechanics plugin) {
        super(plugin, "cleanse", "Cleanse", "leaguemechanics:cleanse", "minecraft:milk_bucket");
    }

    @Override
    public String getTimerColor() {
        return "§d";
    }

    @Override
    public double getDefaultCooldownSeconds() {
        return 240.0;
    }

    @Override
    public boolean canCastWhileCrowdControlled() {
        return true;
    }

    @Override
    public List<String> getDescription() {
        return List.of(
                "§7Remove all crowd control effects and gain",
                "§f" + String.format(Locale.ROOT, "%.0f", cfg("tenacity", 75.0)) + "% §7tenacity for §f"
                        + String.format(Locale.ROOT, "%.0f", cfg("tenacity-seconds", 3.0)) + " §7seconds.");
    }

    @Override
    public boolean cast(Player caster) {
        DebuffManager.getInstance().clearCrowdControl(caster);
        SpellCastingManager.getInstance().addEffect(caster, getId(), 0.0, cfg("tenacity", 75.0), cfg("tenacity-seconds", 3.0));
        caster.getWorld().spawnParticle(Particle.END_ROD, caster.getLocation().add(0, 1, 0), 25, 0.4, 0.6, 0.4, 0.05);
        caster.getWorld().playSound(caster.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.6f);
        return true;
    }
}
