package dev.ixpu.leaguemechanics.rune.slots;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.entity.player.abilities.fighter.UndyingRage;
import dev.ixpu.leaguemechanics.manager.DamageManager;
import dev.ixpu.leaguemechanics.manager.KillSourceTracker;
import dev.ixpu.leaguemechanics.util.CooldownHandler;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.util.Icons;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Objects;

public abstract class SlotRune extends CooldownHandler {

    private static final double MIN_TARGET_MAX_HEALTH = 20;

    private final CooldownGate gate;
    private final String iconKey;

    protected SlotRune(String id, RunePath path, RuneGroup group, CooldownGate gate) {
        super(id, path, group);
        this.gate = gate;
        this.iconKey = "rune-slots." + id;
    }

    protected LivingEntity validTarget(Player player, Entity entity) {
        if (!(entity instanceof LivingEntity target)) {
            return null;
        }
        if (!meetsHealthGuard(target)) {
            return null;
        }
        if (gate != null && !gate.letRunesThrough(player)) {
            return null;
        }
        return target;
    }

    protected boolean meetsHealthGuard(LivingEntity target) {
        return target.getMaxHealth() >= MIN_TARGET_MAX_HEALTH;
    }

    protected double levelBonus(Player player) {
        return DamageManager.levelBasedBonusForLevel(PlayerStats.getOrCreate(player).getLeagueLevel());
    }

    protected double dealBonusTrueDamage(Player player, LivingEntity target, double baseAmount) {
        DamageManager damageManager = new DamageManager(LeagueMechanics.getInstance().getStatsManager());
        damageManager.enableTrueDamage();
        double damage = damageManager.DamageCalculation(player, target, 0, 0, baseAmount * levelBonus(player), 0);

        if (target instanceof Player victim) {
            KillSourceTracker.getInstance().setSource(victim, player);
        }
        target.damage(damage);
        return damage;
    }

    protected boolean isAtFullHealth(Player player) {
        double maxHealth = Objects.requireNonNull(player.getAttribute(Attribute.MAX_HEALTH)).getValue();
        return player.getHealth() >= maxHealth;
    }

    protected double healPlayer(Player player, double baseAmount) {
        return healPlayerRaw(player, baseAmount * levelBonus(player));
    }

    protected double healPlayerRaw(Player player, double amount) {
        if (UndyingRage.isActive(player)) {
            return 0;
        }
        double maxHealth = Objects.requireNonNull(player.getAttribute(Attribute.MAX_HEALTH)).getValue();
        double currentHealth = player.getHealth();
        if (currentHealth >= maxHealth) {
            return 0;
        }
        double heal = amount * PlayerStats.getOrCreate(player).getEffectiveHealingMultiplier(player);
        double newHealth = Math.min(maxHealth, currentHealth + heal);
        player.setHealth(newHealth);
        return newHealth - currentHealth;
    }

    protected String icon() {
        String icon = Icons.get(iconKey);
        if (icon.isEmpty()) {
            icon = Icons.get(iconKey.replace("-", "").replace("runeslots", "rune-slots"));
        }
        return icon;
    }

    protected double getActiveSeconds(Player player) {
        return 0.0;
    }

    protected String getActiveTimerColor() {
        return "§a";
    }

    @Override
    public String getDisplaySection(Player player) {
        String icon = icon();
        double activeSeconds = getActiveSeconds(player);
        if (activeSeconds > 0.0) {
            return "§f" + icon + " " + getActiveTimerColor() + String.format(Locale.ROOT, "(%.1fs)", activeSeconds);
        }
        if (isOnCooldown(player)) {
            return "§7" + icon + " §7" + getCooldownDisplay(player);
        }
        return "§f" + icon;
    }

    protected static double round2(double value) {
        return Math.ceil(value * 100) / 100.0;
    }
}
