package dev.ixpu.leaguemechanics.rune.slots.precision;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public abstract class DamageWindowRune extends SlotRune {

    private final ConfigurationSection section;
    private final double durationSeconds;
    private final Map<UUID, Long> windowEnds = new ConcurrentHashMap<>();

    protected DamageWindowRune(String id, ConfigurationSection config, CooldownGate gate) {
        super(id, RunePath.PRECISION, RuneGroup.ROW_3, gate);
        this.section = config.getConfigurationSection("runes.primary-slots.precision.slot-3." + id);
        this.durationSeconds = Math.max(0.05, config("duration-seconds", 10.0));
        setCooldownSeconds(config("cooldown", 20.0));
    }

    protected double config(String key, double fallback) {
        return section == null ? fallback : section.getDouble(key, fallback);
    }

    protected abstract double getDamageBonusPercent(Player attacker, LivingEntity target);

    protected boolean refreshesOnHit() {
        return false;
    }

    protected static double healthRatio(LivingEntity entity) {
        double max = Objects.requireNonNull(entity.getAttribute(Attribute.MAX_HEALTH)).getValue();
        return max <= 0 ? 1.0 : entity.getHealth() / max;
    }

    @Override
    public double modifyOutgoingDamage(Player attacker, LivingEntity target, double damage) {
        UUID id = attacker.getUniqueId();
        expireIfNeeded(attacker);

        double bonus = getDamageBonusPercent(attacker, target);
        long now = System.currentTimeMillis();
        long newEnd = now + (long) (durationSeconds * 1000.0);

        if (!windowEnds.containsKey(id)) {
            if (bonus <= 0 || isOnCooldown(attacker) || !meetsHealthGuard(target)) {
                return damage;
            }
            windowEnds.put(id, newEnd);
        } else if (bonus > 0 && refreshesOnHit()) {
            windowEnds.put(id, newEnd);
        }

        return bonus > 0 ? damage * (1.0 + bonus / 100.0) : damage;
    }

    @Override
    public void tick(Player player) {
        expireIfNeeded(player);
    }

    @Override
    public void onDisable(Player player) {
        windowEnds.remove(player.getUniqueId());
    }

    @Override
    protected double getActiveSeconds(Player player) {
        Long end = windowEnds.get(player.getUniqueId());
        if (end == null) {
            return 0.0;
        }
        return Math.max(0.0, (end - System.currentTimeMillis()) / 1000.0);
    }

    @Override
    protected String getActiveTimerColor() {
        return "§e";
    }

    private void expireIfNeeded(Player player) {
        Long end = windowEnds.get(player.getUniqueId());
        if (end != null && System.currentTimeMillis() >= end) {
            windowEnds.remove(player.getUniqueId());
            resetCooldown(player);
        }
    }
}
