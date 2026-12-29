package dev.ixpu.leaguemechanics.rune.slots.sorcery;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.entity.player.abilities.AbilityCastType;
import dev.ixpu.leaguemechanics.entity.player.abilities.ClassAbilities;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class NimbusCloak extends SlotRune {

    private record Boost(double startSpeed, long startMillis, long endMillis) {}

    private double baseMovementSpeed = 15.0;
    private double decaySeconds = 3.0;

    private final Map<UUID, Boost> boosts = new ConcurrentHashMap<>();

    public NimbusCloak(ConfigurationSection config, CooldownGate gate) {
        super("nimbus-cloak", RunePath.SORCERY, RuneGroup.ROW_1, gate);

        double cooldown = 20.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.sorcery.slot-1.nimbus-cloak");
        if (section != null) {
            this.baseMovementSpeed = section.getDouble("base-movement-speed", this.baseMovementSpeed);
            this.decaySeconds = Math.max(0.05, section.getDouble("decay-seconds", this.decaySeconds));
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onAbilityCast(Player caster, ClassAbilities skill, AbilityCastType context) {
        if (isOnCooldown(caster)) {
            return;
        }

        long now = System.currentTimeMillis();
        double startSpeed = baseMovementSpeed * levelBonus(caster);
        boosts.put(caster.getUniqueId(), new Boost(startSpeed, now, now + (long) (decaySeconds * 1000.0)));
        applySpeed(caster, startSpeed);
        resetCooldown(caster);

    }

    @Override
    public void tick(Player player) {
        Boost boost = boosts.get(player.getUniqueId());
        if (boost == null) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now >= boost.endMillis()) {
            boosts.remove(player.getUniqueId());
            applySpeed(player, 0.0);
            return;
        }

        double remaining = (double) (boost.endMillis() - now) / (boost.endMillis() - boost.startMillis());
        applySpeed(player, boost.startSpeed() * remaining);
    }

    @Override
    public void onDisable(Player player) {
        if (boosts.remove(player.getUniqueId()) != null) {
            applySpeed(player, 0.0);
        }
    }

    @Override
    protected double getActiveSeconds(Player player) {
        Boost boost = boosts.get(player.getUniqueId());
        if (boost == null) {
            return 0.0;
        }
        return Math.max(0.0, (boost.endMillis() - System.currentTimeMillis()) / 1000.0);
    }

    @Override
    protected String getActiveTimerColor() {
        return "§9";
    }

    private void applySpeed(Player player, double movementSpeed) {
        PlayerStats.getOrCreate(player).setTemporaryMSModification(movementSpeed);
        LeagueMechanics.getInstance().getPlayerEventListener().applyMovementSpeed(player);
    }
}
