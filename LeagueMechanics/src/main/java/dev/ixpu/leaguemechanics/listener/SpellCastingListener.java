package dev.ixpu.leaguemechanics.listener;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.manager.SpellCastingManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class SpellCastingListener implements Listener {
    private static final String CANNOT_MOVE = "§cSummoner spell items cannot be moved to another inventory";

    private final LeagueMechanics plugin;
    private final SpellCastingManager spells = SpellCastingManager.getInstance();

    public SpellCastingListener(LeagueMechanics plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (!spells.isSpellItem(item)) return;

        Player player = event.getPlayer();
        if (action == Action.RIGHT_CLICK_BLOCK) {
            Block block = event.getClickedBlock();
            if (block != null && block.getType().isInteractable() && !player.isSneaking()) {
                return;
            }
        }

        event.setCancelled(true);
        spells.tryCast(player, item);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!spells.isSpellItem(held)) return;

        event.setCancelled(true);
        if (event instanceof PlayerInteractAtEntityEvent) return;
        spells.tryCast(player, held);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (player.getGameMode() == GameMode.CREATIVE) return;

        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        boolean currentIsSpell = spells.isSpellItem(current);
        boolean cursorIsSpell = spells.isSpellItem(cursor);

        ClickType click = event.getClick();
        Inventory clicked = event.getClickedInventory();
        Inventory playerInv = player.getInventory();
        boolean clickedOther = clicked != null && clicked != playerInv;

        ItemStack hotbarItem = null;
        if (click == ClickType.NUMBER_KEY && event.getHotbarButton() >= 0) {
            hotbarItem = playerInv.getItem(event.getHotbarButton());
        }

        boolean deny = false;
        if (cursorIsSpell && (clickedOther || clicked == null
                || (clicked == playerInv && event.getSlot() == 40))) {
            deny = true;
        }
        if (currentIsSpell && event.isShiftClick()
                && event.getView().getTopInventory().getType() != InventoryType.CRAFTING) {
            deny = true;
        }
        if (clickedOther && spells.isSpellItem(hotbarItem)) {
            deny = true;
        }
        if (currentIsSpell && (click == ClickType.DROP || click == ClickType.CONTROL_DROP)) {
            deny = true;
        }
        if (click == ClickType.SWAP_OFFHAND
                && (currentIsSpell || spells.isSpellItem(player.getInventory().getItemInOffHand()))) {
            deny = true;
        }
        if ((cursorIsSpell && current != null && current.getType() == Material.BUNDLE)
                || (currentIsSpell && cursor != null && cursor.getType() == Material.BUNDLE)) {
            deny = true;
        }

        if (deny) {
            event.setCancelled(true);
            player.sendMessage(Component.text(CANNOT_MOVE));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (player.getGameMode() == GameMode.CREATIVE) return;
        if (!spells.isSpellItem(event.getOldCursor())) return;

        int topSize = event.getView().getTopInventory().getSize();
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < topSize) {
                event.setCancelled(true);
                player.sendMessage(Component.text(CANNOT_MOVE));
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrop(PlayerDropItemEvent event) {
        if (!spells.isSpellItem(event.getItemDrop().getItemStack())) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(Component.text("§cSummoner spell items cannot be dropped"));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (spells.isSpellItem(event.getMainHandItem()) || spells.isSpellItem(event.getOffHandItem())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Component.text("§cSummoner spell items cannot be swapped between hands"));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(spells::isSpellItem);
        event.getItemsToKeep().removeIf(spells::isSpellItem);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> spells.ensureItems(player), 2L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            spells.ensureItems(player);
            spells.refreshModels(player);
        }, 10L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        spells.forgetPlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onResourcePackStatus(PlayerResourcePackStatusEvent event) {
        PlayerResourcePackStatusEvent.Status status = event.getStatus();
        boolean finalOutcome = status == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED
                || status == PlayerResourcePackStatusEvent.Status.DECLINED
                || status == PlayerResourcePackStatusEvent.Status.FAILED_DOWNLOAD
                || status == PlayerResourcePackStatusEvent.Status.DISCARDED
                || status == PlayerResourcePackStatusEvent.Status.INVALID_URL;
        if (!finalOutcome) return;
        spells.refreshModels(event.getPlayer());
    }
}
