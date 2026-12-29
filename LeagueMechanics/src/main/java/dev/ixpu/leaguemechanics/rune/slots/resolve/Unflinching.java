package dev.ixpu.leaguemechanics.rune.slots.resolve;

import dev.ixpu.leaguemechanics.debuff.DebuffType;
import dev.ixpu.leaguemechanics.manager.DebuffManager;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class Unflinching extends SlotRune {

    private double armor = 40.0;
    private double magicResist = 40.0;

    public Unflinching(ConfigurationSection config, CooldownGate gate) {
        super("unflinching", RunePath.RESOLVE, RuneGroup.ROW_3, gate);

        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.resolve.slot-3.unflinching");
        if (section != null) {
            this.armor = section.getDouble("armor", this.armor);
            this.magicResist = section.getDouble("magic-resist", this.magicResist);
        }
    }

    @Override
    public double getBonusArmor(Player player) {
        return isCrowdControlled(player) ? armor : 0.0;
    }

    @Override
    public double getBonusMagicResist(Player player) {
        return isCrowdControlled(player) ? magicResist : 0.0;
    }

    private boolean isCrowdControlled(Player player) {
        DebuffManager debuffs = DebuffManager.getInstance();
        for (DebuffType type : DebuffType.values()) {
            if (DebuffManager.isCrowdControl(type) && debuffs.hasDebuff(player, type)) {
                return true;
            }
        }
        return false;
    }
}
