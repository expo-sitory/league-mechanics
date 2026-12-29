package dev.ixpu.leaguemechanics.rune.slots.sorcery;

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

public class GatheringStorm extends SlotRune {

    private static final class State {
        int stacks;
        long nextExpireMillis;
    }

    private int maxStacks = 9;
    private double maxAdaptiveDamagePercent = 4.0;
    private double expireAfterSeconds = 5.0;
    private double expireIntervalSeconds = 1.0;

    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    public GatheringStorm(ConfigurationSection config, CooldownGate gate) {
        super("gathering-storm", RunePath.SORCERY, RuneGroup.ROW_3, gate);

        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.sorcery.slot-3.gathering-storm");
        if (section != null) {
            this.maxStacks = Math.max(1, section.getInt("max-stacks", this.maxStacks));
            this.maxAdaptiveDamagePercent = section.getDouble("max-adaptive-damage-percent", this.maxAdaptiveDamagePercent);
            this.expireAfterSeconds = section.getDouble("expire-after-seconds", this.expireAfterSeconds);
            this.expireIntervalSeconds = Math.max(0.05, section.getDouble("expire-interval-seconds", this.expireIntervalSeconds));
        }
    }

    @Override
    public void onAttack(Player attacker, Entity target) {
        addStack(attacker, target);
    }

    @Override
    public void onProjectileHit(Player shooter, Entity hitEntity) {
        addStack(shooter, hitEntity);
    }

    @Override
    public void tick(Player player) {
        State state = states.get(player.getUniqueId());
        if (state == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (state.stacks > 0 && now >= state.nextExpireMillis) {
            state.stacks--;
            state.nextExpireMillis = now + (long) (expireIntervalSeconds * 1000.0);
        }
        if (state.stacks <= 0) {
            states.remove(player.getUniqueId());
        }
    }

    @Override
    public void onDisable(Player player) {
        states.remove(player.getUniqueId());
    }

    @Override
    public double getBonusAdaptiveDamagePercent(Player player) {
        return maxAdaptiveDamagePercent * getStacks(player) / maxStacks;
    }

    public int getStacks(Player player) {
        State state = states.get(player.getUniqueId());
        return state == null ? 0 : state.stacks;
    }

    @Override
    public String getDisplaySection(Player player) {
        int stacks = getStacks(player);
        if (stacks > 0) {
            return "§f" + icon() + " §9" + stacks + "/" + maxStacks;
        }
        return super.getDisplaySection(player);
    }

    private void addStack(Player player, Entity entity) {
        if (validTarget(player, entity) == null) {
            return;
        }
        State state = states.computeIfAbsent(player.getUniqueId(), id -> new State());
        state.stacks = Math.min(maxStacks, state.stacks + 1);
        state.nextExpireMillis = System.currentTimeMillis() + (long) (expireAfterSeconds * 1000.0);
    }
}
