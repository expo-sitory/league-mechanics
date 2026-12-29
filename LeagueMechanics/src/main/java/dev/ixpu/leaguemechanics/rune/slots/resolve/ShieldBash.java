package dev.ixpu.leaguemechanics.rune.slots.resolve;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ShieldBash extends SlotRune {

    private double bonusAdPercent = 20.0;
    private double windowSeconds = 2.5;

    private final Map<UUID, Long> windowEnds = new ConcurrentHashMap<>();

    public ShieldBash(ConfigurationSection config, CooldownGate gate) {
        super("shield-bash", RunePath.RESOLVE, RuneGroup.ROW_1, gate);

        double cooldown = 30.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.resolve.slot-1.shield-bash");
        if (section != null) {
            this.bonusAdPercent = section.getDouble("bonus-ad-percent", this.bonusAdPercent);
            this.windowSeconds = section.getDouble("window-seconds", this.windowSeconds);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onShieldBlock(Player player) {
        UUID id = player.getUniqueId();
        if (isOnCooldown(player) || windowEnds.containsKey(id)) {
            return;
        }
        windowEnds.put(id, System.currentTimeMillis() + (long) (windowSeconds * 1000.0));
        PlayerStats.getOrCreate(player).setTemporaryADPercentModification(bonusAdPercent);

    }

    @Override
    public void onAttack(Player attacker, Entity target) {
        consume(attacker, target);
    }

    @Override
    public void onProjectileHit(Player shooter, Entity hitEntity) {
        consume(shooter, hitEntity);
    }

    @Override
    public void tick(Player player) {
        Long end = windowEnds.get(player.getUniqueId());
        if (end != null && System.currentTimeMillis() >= end) {
            windowEnds.remove(player.getUniqueId());
            resetCooldown(player);
            clearBonus(player);
        }
    }

    @Override
    public void onDisable(Player player) {
        if (windowEnds.remove(player.getUniqueId()) != null) {
            clearBonus(player);
        }
    }

    @Override
    protected double getActiveSeconds(Player player) {
        Long end = windowEnds.get(player.getUniqueId());
        if (end == null) {
            return 0.0;
        }
        return Math.max(0.0, (end - System.currentTimeMillis()) / 1000.0);
    }

    private void consume(Player player, Entity entity) {
        if (!windowEnds.containsKey(player.getUniqueId())) {
            return;
        }
        if (validTarget(player, entity) == null) {
            return;
        }
        windowEnds.remove(player.getUniqueId());
        resetCooldown(player);

        Bukkit.getScheduler().runTask(LeagueMechanics.getInstance(), () -> clearBonus(player));

    }

    private void clearBonus(Player player) {
        PlayerStats.getOrCreate(player).setTemporaryADPercentModification(0.0);
    }
}
