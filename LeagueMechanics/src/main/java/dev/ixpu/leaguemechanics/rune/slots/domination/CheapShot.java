package dev.ixpu.leaguemechanics.rune.slots.domination;

import dev.ixpu.leaguemechanics.debuff.DebuffType;
import dev.ixpu.leaguemechanics.manager.DebuffManager;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public class CheapShot extends SlotRune {

    private double baseTrueDamage = 10.0;

    public CheapShot(ConfigurationSection config, CooldownGate gate) {
        super("cheap-shot", RunePath.DOMINATION, RuneGroup.ROW_1, gate);

        double cooldown = 4.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.domination.slot-1.cheap-shot");
        if (section != null) {
            this.baseTrueDamage = section.getDouble("base-true-damage", this.baseTrueDamage);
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
        LivingEntity target = validTarget(player, entity);
        if (target == null) {
            return;
        }
        if (!(target instanceof Player victim) || !hasCrowdControl(victim)) {
            return;
        }

        double damage = dealBonusTrueDamage(player, target, baseTrueDamage);
        resetCooldown(player);

        DebugLogger.debug(player, "§f[§dSource§f] [§eCheap Shot§f] Dealt §d" + round2(damage) + " §fbonus true damage (target crowd controlled)");
    }

    private boolean hasCrowdControl(Player victim) {
        DebuffManager debuffs = DebuffManager.getInstance();
        for (DebuffType type : DebuffType.values()) {
            if (DebuffManager.isCrowdControl(type) && debuffs.hasDebuff(victim, type)) {
                return true;
            }
        }
        return false;
    }
}
