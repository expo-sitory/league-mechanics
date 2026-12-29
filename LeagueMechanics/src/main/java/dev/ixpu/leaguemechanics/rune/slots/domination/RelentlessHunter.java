package dev.ixpu.leaguemechanics.rune.slots.domination;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class RelentlessHunter extends HunterRune {

    private final double movementSpeedPerStack;

    public RelentlessHunter(ConfigurationSection config, CooldownGate gate) {
        super("relentless-hunter", config, gate);
        this.movementSpeedPerStack = config("movement-speed-per-stack", 3.0);
    }

    @Override
    public double getBonusMovementSpeed(Player player) {
        return movementSpeedPerStack * getStacks(player);
    }

    @Override
    public void onTakedown(Player attacker, Player victim, boolean isKill) {
        if (isKill) {
            LeagueMechanics.getInstance().getPlayerEventListener().applyMovementSpeed(attacker);
        }
    }

    @Override
    public void onEnable(Player player) {
        refreshMovementSpeedNextTick(player);
    }

    @Override
    public void onDisable(Player player) {
        refreshMovementSpeedNextTick(player);
    }

    private void refreshMovementSpeedNextTick(Player player) {
        LeagueMechanics plugin = LeagueMechanics.getInstance();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                plugin.getPlayerEventListener().applyMovementSpeed(player);
            }
        });
    }
}
