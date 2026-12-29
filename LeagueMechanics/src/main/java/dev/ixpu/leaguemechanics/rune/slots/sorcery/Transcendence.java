package dev.ixpu.leaguemechanics.rune.slots.sorcery;

import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class Transcendence extends SlotRune {

    private int firstHasteLevel = 5;
    private double firstHaste = 5.0;
    private int secondHasteLevel = 8;
    private double secondHaste = 5.0;
    private int takedownLevel = 11;
    private double takedownReductionPercent = 20.0;

    public Transcendence(ConfigurationSection config, CooldownGate gate) {
        super("transcendence", RunePath.SORCERY, RuneGroup.ROW_2, gate);

        double cooldown = 30.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.sorcery.slot-2.transcendence");
        if (section != null) {
            this.firstHasteLevel = section.getInt("first-ability-haste-level", this.firstHasteLevel);
            this.firstHaste = section.getDouble("first-ability-haste", this.firstHaste);
            this.secondHasteLevel = section.getInt("second-ability-haste-level", this.secondHasteLevel);
            this.secondHaste = section.getDouble("second-ability-haste", this.secondHaste);
            this.takedownLevel = section.getInt("takedown-level", this.takedownLevel);
            this.takedownReductionPercent = section.getDouble("takedown-cooldown-reduction-percent", this.takedownReductionPercent);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public double getBonusAbilityHaste(Player player) {
        int level = leagueLevel(player);
        double haste = 0.0;
        if (level >= firstHasteLevel) {
            haste += firstHaste;
        }
        if (level >= secondHasteLevel) {
            haste += secondHaste;
        }
        return haste;
    }

    @Override
    public void onTakedown(Player attacker, Player victim, boolean isKill) {
        if (leagueLevel(attacker) < takedownLevel || isOnCooldown(attacker)) {
            return;
        }
        double fraction = Math.max(0.0, Math.min(100.0, takedownReductionPercent)) / 100.0;
        if (!reduceAllCooldowns(attacker, fraction)) {
            return;
        }
        resetCooldown(attacker);

    }

    private int leagueLevel(Player player) {
        return PlayerStats.getOrCreate(player).getLeagueLevel();
    }
}
