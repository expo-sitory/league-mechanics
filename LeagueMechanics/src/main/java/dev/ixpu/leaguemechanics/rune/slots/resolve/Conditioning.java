package dev.ixpu.leaguemechanics.rune.slots.resolve;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Conditioning extends SlotRune {

    private enum Phase { WINDUP, ACTIVE }

    private static final class State {
        Phase phase;
        long endMillis;

        State(Phase phase, long endMillis) {
            this.phase = phase;
            this.endMillis = endMillis;
        }
    }

    private double windupSeconds = 15.0;
    private double activeSeconds = 10.0;
    private double armor = 40.0;
    private double magicResist = 40.0;

    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    public Conditioning(ConfigurationSection config, CooldownGate gate) {
        super("conditioning", RunePath.RESOLVE, RuneGroup.ROW_2, gate);

        double cooldown = 20.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.resolve.slot-2.conditioning");
        if (section != null) {
            this.windupSeconds = section.getDouble("windup-seconds", this.windupSeconds);
            this.activeSeconds = section.getDouble("active-seconds", this.activeSeconds);
            this.armor = section.getDouble("armor", this.armor);
            this.magicResist = section.getDouble("magic-resist", this.magicResist);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onAttack(Player attacker, Entity target) {
        if (validTarget(attacker, target) == null) {
            return;
        }
        trigger(attacker);
    }

    @Override
    public void onPlayerDamage(Player player, double damage) {
        trigger(player);
    }

    @Override
    public void tick(Player player) {
        State state = states.get(player.getUniqueId());
        if (state == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < state.endMillis) {
            return;
        }

        if (state.phase == Phase.WINDUP) {
            state.phase = Phase.ACTIVE;
            state.endMillis = now + activeMillis();
        } else {
            states.remove(player.getUniqueId());
            resetCooldown(player);
        }
    }

    @Override
    public void onDisable(Player player) {
        states.remove(player.getUniqueId());
    }

    @Override
    public double getBonusArmor(Player player) {
        return isActive(player) ? armor : 0.0;
    }

    @Override
    public double getBonusMagicResist(Player player) {
        return isActive(player) ? magicResist : 0.0;
    }

    @Override
    protected double getActiveSeconds(Player player) {
        State state = states.get(player.getUniqueId());
        if (state == null || state.phase != Phase.ACTIVE) {
            return 0.0;
        }
        return Math.max(0.0, (state.endMillis - System.currentTimeMillis()) / 1000.0);
    }

    @Override
    protected String getActiveTimerColor() {
        return "§a";
    }

    private void trigger(Player player) {
        State state = states.get(player.getUniqueId());
        if (state == null) {
            if (isOnCooldown(player)) {
                return;
            }
            states.put(player.getUniqueId(), new State(Phase.WINDUP, System.currentTimeMillis() + (long) (windupSeconds * 1000.0)));
            return;
        }
        if (state.phase == Phase.ACTIVE) {
            state.endMillis = System.currentTimeMillis() + activeMillis();
        }
    }

    private boolean isActive(Player player) {
        State state = states.get(player.getUniqueId());
        return state != null && state.phase == Phase.ACTIVE;
    }

    private long activeMillis() {
        return (long) (activeSeconds * 1000.0);
    }
}
