package dev.ixpu.leaguemechanics.entity.player.spells;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.player.abilities.support.SupportEffects;
import dev.ixpu.leaguemechanics.manager.SpellCastingManager;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Barrier extends SummonerSpell {
    private final NamespacedKey absorptionKey;
    private final Map<UUID, BukkitTask> revokeTasks = new ConcurrentHashMap<>();

    public Barrier(LeagueMechanics plugin) {
        super(plugin, "barrier", "Barrier", "leaguemechanics:barrier", "minecraft:shield");
        this.absorptionKey = new NamespacedKey(plugin, "summoner_barrier_absorption");
    }

    @Override
    public String getTimerColor() {
        return "§6";
    }

    @Override
    public double getDefaultCooldownSeconds() {
        return 180.0;
    }

    private double getHearts() {
        return Math.max(0.0, cfg("absorption-hearts", 20.0));
    }

    private double getDurationSeconds() {
        return Math.max(0.05, cfg("duration-seconds", 2.5));
    }

    @Override
    public List<String> getDescription() {
        return List.of(
                "§7Gain §40 §7shield for §f"
                        + String.format(Locale.ROOT, "%.1f", getDurationSeconds()) + " §7seconds.");
    }

    @Override
    public boolean cast(Player caster) {
        UUID id = caster.getUniqueId();
        BukkitTask previous = revokeTasks.remove(id);
        if (previous != null) previous.cancel();

        SupportEffects.grantAbsorption(caster, absorptionKey, getHearts());
        SpellCastingManager.getInstance().addEffect(caster, getId(), 0.0, 0.0, getDurationSeconds());

        long ticks = Math.max(1L, Math.round(getDurationSeconds() * 20.0));
        revokeTasks.put(id, Bukkit.getScheduler().runTaskLater(plugin, () -> {
            revokeTasks.remove(id);
            if (caster.isOnline()) SupportEffects.revokeAbsorption(caster, absorptionKey);
        }, ticks));

        caster.getWorld().playSound(caster.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1.0f, 1.2f);
        return true;
    }
}
