package dev.ixpu.leaguemechanics.rune.slots.resolve;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.debuff.DebuffType;
import dev.ixpu.leaguemechanics.entity.player.abilities.support.SupportEffects;
import dev.ixpu.leaguemechanics.manager.PartyManager;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FontOfLife extends SlotRune {

    private double absorptionHearts = 20.0;
    private double range = 10.0;
    private double durationSeconds = 20.0;

    private record ActiveShield(NamespacedKey key, List<UUID> recipients, BukkitTask task) {}

    private final Map<UUID, ActiveShield> activeShields = new ConcurrentHashMap<>();

    public FontOfLife(ConfigurationSection config, CooldownGate gate) {
        super("font-of-life", RunePath.RESOLVE, RuneGroup.ROW_1, gate);

        double cooldown = 30.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.resolve.slot-1.font-of-life");
        if (section != null) {
            this.absorptionHearts = section.getDouble("absorption-hearts", this.absorptionHearts);
            this.range = section.getDouble("range", this.range);
            this.durationSeconds = section.getDouble("duration-seconds", this.durationSeconds);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void onCrowdControl(Player source, Player target, DebuffType type) {
        if (source == null || target == null || !source.isOnline() || source.isDead()) {
            return;
        }
        if (PartyManager.getInstance().isSameParty(source, target)) {
            return;
        }
        if (isOnCooldown(source)) {
            return;
        }

        LeagueMechanics plugin = LeagueMechanics.getInstance();
        UUID sourceId = source.getUniqueId();
        endShield(sourceId);

        NamespacedKey key = new NamespacedKey(plugin, "font_of_life_" + sourceId);
        List<UUID> recipientIds = new ArrayList<>();
        for (Player recipient : SupportEffects.partyInRange(source, range)) {
            SupportEffects.grantAbsorption(recipient, key, absorptionHearts);
            recipientIds.add(recipient.getUniqueId());
        }

        long ticks = Math.max(1L, Math.round(durationSeconds * 20.0));
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> endShield(sourceId), ticks);
        activeShields.put(sourceId, new ActiveShield(key, recipientIds, task));
        resetCooldown(source);

    }

    @Override
    public void onDisable(Player player) {
        endShield(player.getUniqueId());
    }

    private void endShield(UUID sourceId) {
        ActiveShield shield = activeShields.remove(sourceId);
        if (shield == null) {
            return;
        }
        shield.task().cancel();
        for (UUID id : shield.recipients()) {
            Player recipient = Bukkit.getPlayer(id);
            if (recipient != null && recipient.isOnline()) {
                SupportEffects.revokeAbsorption(recipient, shield.key());
            }
        }
    }
}
