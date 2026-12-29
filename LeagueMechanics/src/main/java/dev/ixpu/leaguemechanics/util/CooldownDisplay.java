package dev.ixpu.leaguemechanics.util;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.UseCooldownComponent;

import java.util.function.Function;
import java.util.function.Predicate;

public final class CooldownDisplay {
    private static final float COMPONENT_SECONDS = 0.05f;

    private CooldownDisplay() {}

    public static void assignGroup(ItemMeta meta, NamespacedKey group) {
        UseCooldownComponent component = meta.getUseCooldown();
        component.setCooldownSeconds(COMPONENT_SECONDS);
        component.setCooldownGroup(group);
        meta.setUseCooldown(component);
    }

    private static boolean hasGroup(ItemStack item, NamespacedKey group) {
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.hasUseCooldown() && group.equals(meta.getUseCooldown().getCooldownGroup());
    }

    public static void sync(Player player, NamespacedKey group, Function<ItemStack, String> idOf, String id, double seconds) {
        sync(player, group, item -> id.equalsIgnoreCase(idOf.apply(item)), seconds);
    }

    public static void sync(Player player, NamespacedKey group, Predicate<ItemStack> matcher, double seconds) {
        ItemStack target = null;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType().isAir() || !matcher.test(item)) continue;
            if (!hasGroup(item, group)) {
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    assignGroup(meta, group);
                    item.setItemMeta(meta);
                }
            }
            if (target == null) target = item;
        }
        if (target == null) return;

        int ticks = seconds <= 0 ? 0 : (int) Math.ceil(seconds * 20.0);
        player.setCooldown(target, ticks);
    }
}
