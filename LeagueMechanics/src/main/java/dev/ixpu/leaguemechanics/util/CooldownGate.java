package dev.ixpu.leaguemechanics.util;

import org.bukkit.entity.Player;

public interface CooldownGate {
    boolean isAnyHotbarOnCooldown(Player player);
    boolean letRunesThrough(Player player);
}
