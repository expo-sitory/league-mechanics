package dev.ixpu.leaguemechanics.rune.slots.precision;

import dev.ixpu.leaguemechanics.entity.player.PlayerKDA;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import dev.ixpu.leaguemechanics.util.Icons;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public class AbsorbLife extends SlotRune {

    private double baseHeal = 5.0;

    public AbsorbLife(ConfigurationSection config, CooldownGate gate) {
        super("absorb-life", RunePath.PRECISION, RuneGroup.ROW_1, gate);

        double cooldown = 20.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.precision.slot-1.absorb-life");
        if (section != null) {
            this.baseHeal = section.getDouble("base-heal", this.baseHeal);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onTakedown(Player attacker, Player victim, boolean isKill) {
        if (!isKill) {
            return;
        }
        activate(attacker);
    }

    @Override
    public void onMobKill(Player killer, LivingEntity victim) {
        if (!meetsHealthGuard(victim)) {
            return;
        }
        activate(killer);
    }

    private void activate(Player player) {
        if (isOnCooldown(player)) {
            return;
        }
        double healed = healPlayer(player, baseHeal);
        if (healed <= 0) {
            return;
        }
        resetCooldown(player);

        DebugLogger.debug(player, "§f[§dSource§f] [§aAbsorb Life§f] Healed §d" + round2(healed) + " §fHP (kill)");
    }

    public abstract static class LegendRune extends SlotRune {

        private final ConfigurationSection section;
        private final int maxStacks;
        private final int takedownsPerStack;

        protected LegendRune(String id, ConfigurationSection config, CooldownGate gate) {
            super(id, RunePath.PRECISION, RuneGroup.ROW_2, gate);
            this.section = config.getConfigurationSection("runes.primary-slots.precision.slot-2." + id);
            this.maxStacks = Math.max(1, (int) config("max-stacks", 15));
            this.takedownsPerStack = Math.max(1, (int) config("takedowns-per-stack", 1));
        }

        protected double config(String key, double fallback) {
            return section == null ? fallback : section.getDouble(key, fallback);
        }

        public int getStacks(Player player) {
            PlayerKDA kda = PlayerKDA.getInstance();
            int takedowns = Math.max(0, kda.getKills(player.getUniqueId()) + kda.getAssists(player.getUniqueId()));
            return Math.min(maxStacks, takedowns / takedownsPerStack);
        }

        protected double stackRatio(Player player) {
            return (double) getStacks(player) / maxStacks;
        }

        @Override
        public String getDisplaySection(Player player) {
            return "§f" + Icons.get("rune-slots." + getId()) + " §e" + getStacks(player);
        }
    }
}
