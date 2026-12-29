package dev.ixpu.leaguemechanics.entity.player.spells;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.manager.SpellCastingManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class Ghost extends SummonerSpell {

    public Ghost(LeagueMechanics plugin) {
        super(plugin, "ghost", "Ghost", "leaguemechanics:ghost", "minecraft:sugar");
    }

    @Override
    public String getTimerColor() {
        return "§b";
    }

    @Override
    public double getDefaultCooldownSeconds() {
        return 240.0;
    }

    private double getDurationSeconds() {
        return Math.max(0.0, cfg("duration-seconds", 10.0));
    }

    private double getMovementSpeed(Player player) {
        return cfg("movement-speed", 24.0) * levelBonus(player);
    }

    @Override
    public List<String> getDescription() {
        return List.of(
                "§7Gain §f" + String.format(Locale.ROOT, "%.0f", cfg("movement-speed", 24.0)) + " - 45 (level based bonus) §7bonus movement speed for §f" + String.format(Locale.ROOT, "%.0f", getDurationSeconds()) + " §7seconds.");
    }

    @Override
    public boolean cast(Player caster) {
        SpellCastingManager.getInstance().addEffect(caster, getId(), getMovementSpeed(caster), 0.0, getDurationSeconds());
        caster.getWorld().playSound(caster.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 0.8f, 1.4f);
        return true;
    }
}
