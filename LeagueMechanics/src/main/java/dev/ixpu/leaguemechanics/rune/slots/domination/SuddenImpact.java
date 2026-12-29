package dev.ixpu.leaguemechanics.rune.slots.domination;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SuddenImpact extends SlotRune {

    private double baseTrueDamage = 5.0;
    private double windowSeconds = 2.0;

    private final Map<UUID, Long> lastMobilityUse = new ConcurrentHashMap<>();

    public SuddenImpact(ConfigurationSection config, CooldownGate gate) {
        super("sudden-impact", RunePath.DOMINATION, RuneGroup.ROW_1, gate);

        double cooldown = 20.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.domination.slot-1.sudden-impact");
        if (section != null) {
            this.baseTrueDamage = section.getDouble("base-true-damage", this.baseTrueDamage);
            this.windowSeconds = section.getDouble("window-seconds", this.windowSeconds);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onDashOrDoubleJump(Player player) {
        lastMobilityUse.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @Override
    public void onAttack(Player attacker, Entity target) {
        activate(attacker, target);
    }

    @Override
    public void onProjectileHit(Player shooter, Entity hitEntity) {
        activate(shooter, hitEntity);
    }

    @Override
    public void onDisable(Player player) {
        lastMobilityUse.remove(player.getUniqueId());
    }

    private void activate(Player player, Entity entity) {
        if (isOnCooldown(player)) {
            return;
        }
        Long last = lastMobilityUse.get(player.getUniqueId());
        if (last == null || System.currentTimeMillis() - last > (long) (windowSeconds * 1000)) {
            return;
        }
        LivingEntity target = validTarget(player, entity);
        if (target == null) {
            return;
        }

        double damage = dealBonusTrueDamage(player, target, baseTrueDamage);
        resetCooldown(player);
        lastMobilityUse.remove(player.getUniqueId());

        DebugLogger.debug(player, "§f[§dSource§f] [§eSudden Impact§f] Dealt §d" + round2(damage) + " §fbonus true damage (recent dash/double jump)");
    }
}
