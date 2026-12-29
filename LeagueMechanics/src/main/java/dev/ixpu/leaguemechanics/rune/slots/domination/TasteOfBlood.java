package dev.ixpu.leaguemechanics.rune.slots.domination;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class TasteOfBlood extends SlotRune {

    private double baseHeal = 4.0;

    public TasteOfBlood(ConfigurationSection config, CooldownGate gate) {
        super("taste-of-blood", RunePath.DOMINATION, RuneGroup.ROW_1, gate);

        double cooldown = 20.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.domination.slot-1.taste-of-blood");
        if (section != null) {
            this.baseHeal = section.getDouble("base-heal", this.baseHeal);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onAttack(Player attacker, Entity target) {
        activate(attacker, target);
    }

    @Override
    public void onProjectileHit(Player shooter, Entity hitEntity) {
        activate(shooter, hitEntity);
    }

    private void activate(Player player, Entity entity) {
        if (isOnCooldown(player)) {
            return;
        }
        if (validTarget(player, entity) == null) {
            return;
        }
        if (isAtFullHealth(player)) {
            return;
        }

        double healed = healPlayer(player, baseHeal);
        if (healed <= 0) {
            return;
        }
        resetCooldown(player);

        DebugLogger.debug(player, "§f[§dSource§f] [§cTaste of Blood§f] Healed §d" + round2(healed) + " §fHP");
    }
}
