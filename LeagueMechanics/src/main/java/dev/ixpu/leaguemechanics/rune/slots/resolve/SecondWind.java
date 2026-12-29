package dev.ixpu.leaguemechanics.rune.slots.resolve;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SecondWind extends SlotRune {

    private static final class State {
        long endMillis;
        long lastTickMillis;

        State(long endMillis, long lastTickMillis) {
            this.endMillis = endMillis;
            this.lastTickMillis = lastTickMillis;
        }
    }

    private double missingHealthPercent = 2.0;
    private double durationSeconds = 5.0;

    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    public SecondWind(ConfigurationSection config, CooldownGate gate) {
        super("second-wind", RunePath.RESOLVE, RuneGroup.ROW_2, gate);

        double cooldown = 20.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.resolve.slot-2.second-wind");
        if (section != null) {
            this.missingHealthPercent = section.getDouble("missing-health-percent", this.missingHealthPercent);
            this.durationSeconds = Math.max(0.05, section.getDouble("duration-seconds", this.durationSeconds));
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public double modifyIncomingPlayerDamage(Player victim, Player attacker, double damage) {
        long now = System.currentTimeMillis();
        long end = now + durationMillis();
        State state = states.get(victim.getUniqueId());
        if (state != null) {
            state.endMillis = end;
        } else if (!isOnCooldown(victim)) {
            states.put(victim.getUniqueId(), new State(end, now));
        }
        return damage;
    }

    @Override
    public void tick(Player player) {
        State state = states.get(player.getUniqueId());
        if (state == null) {
            return;
        }

        long now = System.currentTimeMillis();
        long healUntil = Math.min(now, state.endMillis);
        long elapsed = Math.max(0L, healUntil - state.lastTickMillis);
        state.lastTickMillis = now;

        if (elapsed > 0 && !player.isDead()) {
            double maxHealth = Objects.requireNonNull(player.getAttribute(Attribute.MAX_HEALTH)).getValue();
            double missing = Math.max(0.0, maxHealth - player.getHealth());
            double amount = missing * (missingHealthPercent / 100.0) * ((double) elapsed / durationMillis());
            if (amount > 0) {
                healPlayerRaw(player, amount);
            }
        }

        if (now >= state.endMillis) {
            states.remove(player.getUniqueId());
            resetCooldown(player);
        }
    }

    @Override
    public void onDisable(Player player) {
        states.remove(player.getUniqueId());
    }

    @Override
    protected double getActiveSeconds(Player player) {
        State state = states.get(player.getUniqueId());
        if (state == null) {
            return 0.0;
        }
        return Math.max(0.0, (state.endMillis - System.currentTimeMillis()) / 1000.0);
    }

    @Override
    protected String getActiveTimerColor() {
        return "§a";
    }

    private long durationMillis() {
        return (long) (durationSeconds * 1000.0);
    }
}
