package dev.ixpu.leaguemechanics.rune.slots.resolve;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.Icons;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Demolish extends SlotRune {

    private static final int MAX_STACKS = 3;

    private int blocksPerStack = 10;
    private double hasteSeconds = 10.0;
    private int hasteAmplifier = 1;

    private static final class State {
        int blocks;
        int stacks;
        long hasteEndMillis;
    }

    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    public Demolish(ConfigurationSection config, CooldownGate gate) {
        super("demolish", RunePath.RESOLVE, RuneGroup.ROW_1, gate);

        double cooldown = 60.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.resolve.slot-1.demolish");
        if (section != null) {
            this.blocksPerStack = Math.max(1, section.getInt("blocks-per-stack", this.blocksPerStack));
            this.hasteSeconds = section.getDouble("haste-seconds", this.hasteSeconds);
            this.hasteAmplifier = Math.max(0, section.getInt("haste-amplifier", this.hasteAmplifier));
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onBlockBreak(Player player, int blocksBroken) {
        State state = states.computeIfAbsent(player.getUniqueId(), id -> new State());
        long now = System.currentTimeMillis();

        if (state.hasteEndMillis > 0) {
            if (now < state.hasteEndMillis) {
                state.hasteEndMillis = now + hasteMillis();
                applyHaste(player);
                return;
            }
            endHaste(player, state);
        }
        if (isOnCooldown(player)) {
            return;
        }

        state.blocks += Math.max(1, blocksBroken);
        while (state.blocks >= blocksPerStack && state.stacks < MAX_STACKS) {
            state.blocks -= blocksPerStack;
            state.stacks++;
        }
        if (state.stacks < MAX_STACKS) {
            return;
        }

        state.stacks = 0;
        state.blocks = 0;
        state.hasteEndMillis = now + hasteMillis();
        applyHaste(player);

    }

    @Override
    public void tick(Player player) {
        State state = states.get(player.getUniqueId());
        if (state != null && state.hasteEndMillis > 0 && System.currentTimeMillis() >= state.hasteEndMillis) {
            endHaste(player, state);
        }
    }

    @Override
    public void onDisable(Player player) {
        State state = states.remove(player.getUniqueId());
        if (state != null && state.hasteEndMillis > 0) {
            PotionEffect haste = player.getPotionEffect(PotionEffectType.HASTE);
            if (haste != null && haste.getAmplifier() == hasteAmplifier) {
                player.removePotionEffect(PotionEffectType.HASTE);
            }
        }
    }

    @Override
    protected double getActiveSeconds(Player player) {
        State state = states.get(player.getUniqueId());
        if (state == null || state.hasteEndMillis <= 0) {
            return 0.0;
        }
        return Math.max(0.0, (state.hasteEndMillis - System.currentTimeMillis()) / 1000.0);
    }

    @Override
    public String getDisplaySection(Player player) {
        if (getActiveSeconds(player) <= 0.0 && !isOnCooldown(player)) {
            State state = states.get(player.getUniqueId());
            if (state != null && state.stacks > 0) {
                return "§f" + Icons.get("rune-slots.demolish") + " §2" + state.stacks + "/" + MAX_STACKS;
            }
        }
        return super.getDisplaySection(player);
    }

    private void endHaste(Player player, State state) {
        state.hasteEndMillis = 0;
        resetCooldown(player);
    }

    private long hasteMillis() {
        return (long) (hasteSeconds * 1000.0);
    }

    private void applyHaste(Player player) {
        int ticks = Math.max(1, (int) Math.round(hasteSeconds * 20.0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, ticks, hasteAmplifier, false, false, true));
    }
}
