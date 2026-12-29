package dev.ixpu.leaguemechanics.rune.slots.resolve;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BonePlating extends SlotRune {

    private static final class State {
        final UUID attacker;
        final long endMillis;
        int remainingAttacks;

        State(UUID attacker, long endMillis, int remainingAttacks) {
            this.attacker = attacker;
            this.endMillis = endMillis;
            this.remainingAttacks = remainingAttacks;
        }
    }

    private double reductionPercent = 30.0;
    private int attacks = 3;
    private double windowSeconds = 7.0;

    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    public BonePlating(ConfigurationSection config, CooldownGate gate) {
        super("bone-plating", RunePath.RESOLVE, RuneGroup.ROW_2, gate);

        double cooldown = 55.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.resolve.slot-2.bone-plating");
        if (section != null) {
            this.reductionPercent = section.getDouble("damage-reduction-percent", this.reductionPercent);
            this.attacks = Math.max(1, section.getInt("attacks", this.attacks));
            this.windowSeconds = section.getDouble("window-seconds", this.windowSeconds);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public double modifyIncomingPlayerDamage(Player victim, Player attacker, double damage) {
        UUID victimId = victim.getUniqueId();
        State state = states.get(victimId);

        if (state == null) {
            if (!isOnCooldown(victim)) {
                states.put(victimId, new State(attacker.getUniqueId(),
                        System.currentTimeMillis() + (long) (windowSeconds * 1000.0), attacks));
            }
            return damage;
        }

        if (System.currentTimeMillis() >= state.endMillis || !state.attacker.equals(attacker.getUniqueId())) {
            return damage;
        }

        double reduction = Math.max(0.0, Math.min(100.0, reductionPercent * levelBonus(victim)));
        state.remainingAttacks--;
        if (state.remainingAttacks <= 0) {
            states.remove(victimId);
            resetCooldown(victim);
        }

        return damage * (1.0 - reduction / 100.0);
    }

    @Override
    public void tick(Player player) {
        State state = states.get(player.getUniqueId());
        if (state != null && System.currentTimeMillis() >= state.endMillis) {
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
}
