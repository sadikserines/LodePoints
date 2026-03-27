package me.sase.lodePoints;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.UUID;

/**
 * Listens for player interactions with blocks, handling GUI opening and LodePoint activation.
 */
public class LodeInteractListener implements Listener {

    private final StorageManager storageManager;
    private final GuiManager guiManager;

    /**
     * Constructs the interact listener.
     *
     * @param storageManager The storage manager.
     * @param guiManager     The GUI manager.
     */
    public LodeInteractListener(StorageManager storageManager, GuiManager guiManager) {
        this.storageManager = storageManager;
        this.guiManager = guiManager;
    }

    /**
     * Handles right-click events on Lodestones.
     *
     * @param event The interact event.
     */
    @EventHandler
    public void onLodeClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.LODESTONE) return;

        Player player = event.getPlayer();

        if (!LodeValidator.isValidLodeInteraction(block, player)) return;

        UUID owner = storageManager.getLodeOwner(block.getLocation());

        if (owner != null) {
            event.setCancelled(true);
            String lodeName = storageManager.getLodeNameByLocation(owner, block.getLocation());

            if (owner.equals(player.getUniqueId()) || storageManager.hasAccess(owner, lodeName, player.getUniqueId())) {
                guiManager.openLodeGui(player, block.getLocation(), 0);
            } else {
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§cThis LodePoint belongs to someone else and you do not have access!");
            }
        } else {
            ItemStack itemInHand = player.getInventory().getItemInMainHand();

            if (LodePointCore.isCore(itemInHand)) {
                event.setCancelled(true);

                if (SessionManager.pendingCreates.containsKey(player.getUniqueId())) {
                    player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                            ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                            "§cYou already have a LodePoint waiting to be named!");
                    player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                            ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                            "§7Either name it (§e/lopo name <name>§7) or cancel it (§e/lopo cancel§7).");
                    return;
                }

                itemInHand.setAmount(itemInHand.getAmount() - 1);
                SessionManager.pendingCreates.put(player.getUniqueId(), block.getLocation());

                int taskId = org.bukkit.Bukkit.getScheduler().runTaskLater(LodePoints.getInstance(), () -> {
                    if (SessionManager.pendingCreates.containsKey(player.getUniqueId())) {
                        SessionManager.pendingCreates.remove(player.getUniqueId());
                        SessionManager.pendingTasks.remove(player.getUniqueId());

                        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(LodePointCore.getCoreItem());
                        if (!leftover.isEmpty()) player.getWorld().dropItem(player.getLocation(), LodePointCore.getCoreItem());

                        player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                                ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                                "§cTime is up! Your LodePoint Core has been returned.");
                    }
                }, 20L * 180L).getTaskId();

                SessionManager.pendingTasks.put(player.getUniqueId(), taskId);

                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§bLodePoint Core successfully inserted!");
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§7You have 3 minutes to name it! Please open chat and type §e/lopo name <name>");
            }
            // IF NOT HOLDING CORE: Do nothing, let vanilla interaction proceed.
        }
    }
}