package me.sase.lodePoints;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

/**
 * Prevents players from breaking active or pending LodePoints, and prevents placing Cores.
 */
public class LodeBreakListener implements Listener {

    private final StorageManager storageManager;

    /**
     * Constructs the break listener.
     *
     * @param storageManager The storage manager.
     */
    public LodeBreakListener(StorageManager storageManager) {
        this.storageManager = storageManager;
    }

    /**
     * Listens for block breaks and cancels them if the block is a protected LodePoint.
     *
     * @param event The break event.
     */
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();

        if (block.getType() != Material.LODESTONE) return;

        if (SessionManager.pendingCreates.containsValue(block.getLocation())) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                    "§cThis Lodestone is currently being activated by someone, you cannot break it!");
            return;
        }

        if (storageManager.isLodeRegisteredGlobal(block.getLocation())) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                    "§cThis LodePoint is active! You cannot break it.");
            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                    "§7Use the 'Settings' menu to remove it.");
        }
    }

    /**
     * Prevents players from placing the LodePoint Core on the ground.
     *
     * @param event The block place event.
     */
    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (LodePointCore.isCore(event.getItemInHand())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                    "§cYou cannot place a LodePoint Core on the ground!");
        }
    }
}