package dev.ixpu.leaguemechanics.rune.slots.domination;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class GrislyMementos extends SlotRune {

    private double reductionPercent = 20.0;

    public GrislyMementos(ConfigurationSection config, CooldownGate gate) {
        super("grisly-mementos", RunePath.DOMINATION, RuneGroup.ROW_2, gate);

        double cooldown = 60.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.domination.slot-2.grisly-mementos");
        if (section != null) {
            this.reductionPercent = section.getDouble("cooldown-reduction-percent", this.reductionPercent);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onTakedown(Player attacker, Player victim, boolean isKill) {
        if (isOnCooldown(attacker)) {
            return;
        }
        double fraction = Math.max(0.0, Math.min(100.0, reductionPercent)) / 100.0;

        boolean reduced = reduceAllCooldowns(attacker, fraction);

        if (!reduced) {
            return;
        }
        resetCooldown(attacker);

        DebugLogger.debug(attacker, "§f[§dSource§f] [§4Grisly Mementos§f] Active cooldowns reduced by §d" + round2(reductionPercent) + "% §f(" + (isKill ? "kill" : "assist") + ")");
    }
}
