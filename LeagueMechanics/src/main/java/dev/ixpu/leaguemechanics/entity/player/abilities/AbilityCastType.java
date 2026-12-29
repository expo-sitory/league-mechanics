package dev.ixpu.leaguemechanics.entity.player.abilities;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public final class AbilityCastType {

    private static AbilityCastType current;

    private final Player caster;
    private final ClassAbilities skill;
    private double effectMultiplier = 1.0;
    private boolean effectAmplified;
    private boolean crowdControlApplied;
    private boolean successful;
    private final java.util.List<Player> damagedPlayers = new java.util.ArrayList<>();

    private AbilityCastType(Player caster, ClassAbilities skill) {
        this.caster = caster;
        this.skill = skill;
    }

    public static AbilityCastType begin(Player caster, ClassAbilities skill) {
        current = new AbilityCastType(caster, skill);
        return current;
    }

    public static void end() {
        current = null;
    }

    public static AbilityCastType current() {
        return current;
    }

    public static double amplify(Player caster, double value) {
        AbilityCastType context = current;
        if (context == null || !context.caster.equals(caster) || context.effectMultiplier == 1.0) {
            return value;
        }
        if (value > 0.0) {
            context.effectAmplified = true;
        }
        return value * context.effectMultiplier;
    }
    public static void markCrowdControl(Entity target) {
        AbilityCastType context = current;
        if (context == null || context.caster.equals(target)) {
            return;
        }
        context.crowdControlApplied = true;
    }
    public static void markDamagedPlayer(Player target) {
        AbilityCastType context = current;
        if (context == null || context.caster.equals(target) || context.damagedPlayers.contains(target)) {
            return;
        }
        context.damagedPlayers.add(target);
    }
    public java.util.List<Player> getDamagedPlayers() {
        return java.util.Collections.unmodifiableList(damagedPlayers);
    }

    public Player getCaster() {
        return caster;
    }

    public ClassAbilities getSkill() {
        return skill;
    }

    public void setEffectMultiplier(double multiplier) {
        this.effectMultiplier = multiplier;
    }

    public boolean wasEffectAmplified() {
        return effectAmplified;
    }

    public boolean hasAppliedCrowdControl() {
        return crowdControlApplied;
    }

    public boolean wasSuccessful() {
        return successful;
    }

    public void setSuccessful(boolean successful) {
        this.successful = successful;
    }
}
