package dev.ixpu.leaguemechanics.rune.slots.domination;

import dev.ixpu.leaguemechanics.manager.PartyManager;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import dev.ixpu.leaguemechanics.util.DebugLogger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;

public class SixthSense extends SlotRune {

    private static final int CHECK_INTERVAL_TICKS = 10;
    private static final Title.Times TITLE_TIMES =
            Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(2000), Duration.ofMillis(500));

    private double range = 20.0;

    public SixthSense(ConfigurationSection config, CooldownGate gate) {
        super("sixth-sense", RunePath.DOMINATION, RuneGroup.ROW_2, gate);

        double cooldown = 30.0;
        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.domination.slot-2.sixth-sense");
        if (section != null) {
            this.range = section.getDouble("range", this.range);
            cooldown = section.getDouble("cooldown", cooldown);
        }
        setCooldownSeconds(cooldown);
    }

    @Override
    public void tick(Player player) {
        if (player.getTicksLived() % CHECK_INTERVAL_TICKS != 0) {
            return;
        }
        if (player.isDead() || isOnCooldown(player)) {
            return;
        }
        if (!hasInvisibleEnemyNearby(player)) {
            return;
        }

        player.showTitle(Title.title(
                Component.text("ɪɴᴠɪsɪʙʟᴇ ᴇɴᴇᴍʏ ɴᴇᴀʀʙʏ", NamedTextColor.RED),
                Component.empty(),
                TITLE_TIMES));
        resetCooldown(player);

        DebugLogger.debug(player, "§f[§dSource§f] [§5Sixth Sense§f] Invisible enemy within §d" + round2(range) + " §fblocks");
    }

    private boolean hasInvisibleEnemyNearby(Player player) {
        PartyManager parties = PartyManager.getInstance();
        double rangeSq = range * range;
        for (Player other : player.getWorld().getPlayers()) {
            if (other.equals(player) || other.isDead()) continue;
            if (other.getGameMode() == GameMode.SPECTATOR) continue;
            if (!other.hasPotionEffect(PotionEffectType.INVISIBILITY)) continue;
            if (parties.isSameParty(player, other)) continue;
            if (other.getLocation().distanceSquared(player.getLocation()) > rangeSq) continue;
            return true;
        }
        return false;
    }
}
