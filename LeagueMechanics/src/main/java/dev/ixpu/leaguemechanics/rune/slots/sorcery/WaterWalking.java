package dev.ixpu.leaguemechanics.rune.slots.sorcery;

import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.SlotRune;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WaterWalking extends SlotRune {

    private static final int RESEND_INTERVAL_TICKS = 20;
    private static final int SCAN_DEPTH = 4;

    private record Pos(int x, int y, int z) {}

    private static final class State {
        UUID worldId;
        Set<Pos> fakeBlocks = new HashSet<>();
        int ticks;
    }

    private int radius = 2;
    private BlockData fakeBlock = Material.ICE.createBlockData();

    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    public WaterWalking(ConfigurationSection config, CooldownGate gate) {
        super("water-walking", RunePath.SORCERY, RuneGroup.ROW_3, gate);

        ConfigurationSection section = config.getConfigurationSection("runes.primary-slots.sorcery.slot-3.water-walking");
        if (section != null) {
            this.radius = Math.max(0, section.getInt("radius", this.radius));
            Material material = Material.matchMaterial(section.getString("material", "ICE"));
            if (material != null && material.isBlock()) {
                this.fakeBlock = material.createBlockData();
            }
        }
    }

    @Override
    public void tick(Player player) {
        if (!player.isOnline() || player.isDead() || player.isSneaking() || player.getGameMode() == GameMode.SPECTATOR) {
            clear(player);
            return;
        }

        State state = states.computeIfAbsent(player.getUniqueId(), id -> new State());
        World world = player.getWorld();
        if (state.worldId != null && !state.worldId.equals(world.getUID())) {
            state.fakeBlocks.clear();
        }
        state.worldId = world.getUID();

        Set<Pos> desired = findWaterSurface(player, world);

        for (Pos pos : desired) {
            if (!state.fakeBlocks.contains(pos)) {
                sendFake(player, world, pos);
            }
        }
        for (Pos pos : state.fakeBlocks) {
            if (!desired.contains(pos)) {
                restore(player, world, pos);
            }
        }
        state.fakeBlocks = desired;

        if (++state.ticks % RESEND_INTERVAL_TICKS == 0) {
            for (Pos pos : desired) {
                sendFake(player, world, pos);
            }
        }
    }

    @Override
    public void onDisable(Player player) {
        clear(player);
    }

    private Set<Pos> findWaterSurface(Player player, World world) {
        Set<Pos> surface = new HashSet<>();
        Location location = player.getLocation();
        int feetX = location.getBlockX();
        int feetY = location.getBlockY();
        int feetZ = location.getBlockZ();

        for (int x = feetX - radius; x <= feetX + radius; x++) {
            for (int z = feetZ - radius; z <= feetZ + radius; z++) {
                for (int y = feetY; y > feetY - SCAN_DEPTH; y--) {
                    Material type = world.getBlockAt(x, y, z).getType();
                    if (type == Material.WATER) {
                        if (y < feetY) {
                            surface.add(new Pos(x, y, z));
                        }
                        break;
                    }
                    if (!type.isAir()) {
                        break;
                    }
                }
            }
        }
        return surface;
    }

    private void clear(Player player) {
        State state = states.remove(player.getUniqueId());
        if (state == null || !player.isOnline() || state.worldId == null) {
            return;
        }
        World world = player.getWorld();
        if (!state.worldId.equals(world.getUID())) {
            return;
        }
        for (Pos pos : state.fakeBlocks) {
            restore(player, world, pos);
        }
    }

    private void sendFake(Player player, World world, Pos pos) {
        player.sendBlockChange(new Location(world, pos.x(), pos.y(), pos.z()), fakeBlock);
    }

    private void restore(Player player, World world, Pos pos) {
        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
        player.sendBlockChange(block.getLocation(), block.getBlockData());
    }
}
