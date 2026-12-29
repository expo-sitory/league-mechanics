package dev.ixpu.leaguemechanics.rune.slots.sorcery;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class Celerity extends SlotRune {

    private double bonusMovementSpeed = 17.0;

    public Celerity(ConfigurationSection config, CooldownGate gate) {
        super("celerity", RunePath.SORCERY, RuneGroup.ROW_2, gate);

        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.sorcery.slot-2.celerity");
        if (section != null) {
            this.bonusMovementSpeed = section.getDouble("bonus-movement-speed", this.bonusMovementSpeed);
        }
    }

    @Override
    public double getBonusMovementSpeed(Player player) {
        return bonusMovementSpeed;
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
