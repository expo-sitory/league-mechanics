package dev.ixpu.leaguemechanics.entity.player.spells;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

public class Flash extends SummonerSpell {
    private static final double STEP = 0.25;
    private static final double MIN_DISTANCE = 1.0;
    private static final double MIN_HORIZONTAL_LOOK = 0.1;

    public Flash(LeagueMechanics plugin) {
        super(plugin, "flash", "Flash", "leaguemechanics:flash", "minecraft:ender_pearl");
    }

    @Override
    public String getTimerColor() {
        return "§e";
    }

    @Override
    public double getDefaultCooldownSeconds() {
        return 300.0;
    }

    @Override
    public List<String> getDescription() {
        return List.of(
                "§7Blink in the direction you are looking.",
                "§7Can't blink straight up or down, and can",
                "§7pass through walls up to §f" + trim(getMaxWallThickness()) + " §7blocks thick.");
    }

    private double getRange() {
        return Math.max(1.0, cfg("range", 8.0));
    }

    private double getMaxWallThickness() {
        return Math.max(0.0, cfg("max-wall-thickness", 7.0));
    }

    @Override
    public boolean cast(Player caster) {
        Location start = caster.getLocation();
        Vector direction = start.getDirection().setY(0.0);
        if (direction.length() < MIN_HORIZONTAL_LOOK) {
            caster.sendMessage(Component.text("§cYou can't flash straight up or down."));
            return false;
        }
        direction.normalize();

        World world = start.getWorld();
        double range = getRange();
        double maxWall = getMaxWallThickness();
        double best = 0.0;
        double solidRun = 0.0;

        for (double distance = STEP; distance <= range + 1.0E-6; distance += STEP) {
            Location probe = start.clone().add(direction.clone().multiply(distance));
            if (!world.getWorldBorder().isInside(probe)
                    || !world.isChunkLoaded(probe.getBlockX() >> 4, probe.getBlockZ() >> 4)) {
                break;
            }
            if (isBlocked(probe)) {
                solidRun += STEP;
                if (solidRun > maxWall + 1.0E-6) break;
            } else {
                solidRun = 0.0;
                if (!isHazard(probe)) best = distance;
            }
        }

        if (best < MIN_DISTANCE) {
            caster.sendMessage(Component.text("§cThere's nowhere to flash to."));
            return false;
        }

        Location destination = start.clone().add(direction.clone().multiply(best));
        world.spawnParticle(Particle.PORTAL, start.clone().add(0, 1, 0), 40, 0.3, 0.5, 0.3, 0.2);
        world.playSound(start, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
        caster.teleport(destination);
        world.spawnParticle(Particle.PORTAL, destination.clone().add(0, 1, 0), 40, 0.3, 0.5, 0.3, 0.2);
        world.playSound(destination, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);
        return true;
    }

    /** The feet or head space of a standing player at this spot is inside a solid block. */
    private boolean isBlocked(Location location) {
        return !location.getBlock().isPassable() || !location.clone().add(0, 1, 0).getBlock().isPassable();
    }

    private boolean isHazard(Location location) {
        org.bukkit.Material feet = location.getBlock().getType();
        org.bukkit.Material head = location.clone().add(0, 1, 0).getBlock().getType();
        return feet == org.bukkit.Material.LAVA || head == org.bukkit.Material.LAVA
                || feet == org.bukkit.Material.FIRE || feet == org.bukkit.Material.SOUL_FIRE;
    }

    private static String trim(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
