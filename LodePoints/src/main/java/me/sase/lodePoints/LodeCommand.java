package me.sase.lodePoints;

import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;

import java.util.Arrays;
import java.util.HashMap;

/**
 * Handles all slash commands related to LodePoints (/lp).
 */
public class LodeCommand implements CommandExecutor {

    private final StorageManager storageManager;

    /**
     * Constructs the LodeCommand executor.
     *
     * @param storageManager The storage manager to manipulate LodePoint data.
     */
    public LodeCommand(StorageManager storageManager) {
        this.storageManager = storageManager;
    }

    /**
     * Executes the given command, returning its success.
     *
     * @param sender  Source of the command.
     * @param command Command which was executed.
     * @param label   Alias of the command which was used.
     * @param args    Passed command arguments.
     * @return True if a valid command, otherwise false.
     */
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) return true;
        Player player = (Player) sender;

        if (args.length == 0) {
            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                    "§cUsage: /lopo name <name> | /lopo rename <new_name> | /lopo cancel");
            return true;
        }

        if (args[0].equalsIgnoreCase("cancel")) {
            if (SessionManager.pendingCreates.containsKey(player.getUniqueId())) {
                cancelPendingTask(player);
                SessionManager.pendingCreates.remove(player.getUniqueId());

                HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(LodePointCore.getCoreItem());
                if (!leftover.isEmpty()) player.getWorld().dropItem(player.getLocation(), LodePointCore.getCoreItem());

                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§aAction cancelled. LodePoint Core has been returned.");
            } else if (SessionManager.pendingRenames.containsKey(player.getUniqueId())) {
                SessionManager.pendingRenames.remove(player.getUniqueId());
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§aRename action cancelled.");
            } else {
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§cYou do not have any pending actions.");
            }
            return true;
        }

        if (args.length < 2) {
            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                    "§cPlease provide a name!");
            return true;
        }

        String lodeName = String.join(" ", Arrays.copyOfRange(args, 1, args.length));

        if (args[0].equalsIgnoreCase("name")) {
            if (!SessionManager.pendingCreates.containsKey(player.getUniqueId())) {
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§cYou must activate a Lodestone with a LodePoint Core first!");
                return true;
            }

            if (storageManager.hasLode(player, lodeName)) {
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§cYou already have a LodePoint named '" + lodeName + "'!");
                return true;
            }

            cancelPendingTask(player);

            Location loc = SessionManager.pendingCreates.get(player.getUniqueId());
            storageManager.saveLode(player, lodeName, loc);
            SessionManager.pendingCreates.remove(player.getUniqueId());

            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                    "§aLodePoint §a6" + lodeName + "§a successfully");
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);

            Firework fw = (Firework) loc.getWorld().spawnEntity(loc.clone().add(0.5, 1, 0.5), EntityType.FIREWORK_ROCKET);
            FireworkMeta fwm = fw.getFireworkMeta();
            fwm.addEffect(FireworkEffect.builder().withColor(Color.AQUA).withFade(Color.WHITE).with(FireworkEffect.Type.BALL_LARGE).build());
            fwm.setPower(0);
            fw.setFireworkMeta(fwm);

            return true;
        }

        if (args[0].equalsIgnoreCase("rename")) {
            if (!SessionManager.pendingRenames.containsKey(player.getUniqueId())) {
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§cYou are not in renaming mode! Click Rename in the settings menu first.");
                return true;
            }

            if (storageManager.hasLode(player, lodeName)) {
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§cYou already have a LodePoint named '" + lodeName + "'!");
                return true;
            }

            String oldName = SessionManager.pendingRenames.get(player.getUniqueId());
            storageManager.renameLode(player, oldName, lodeName);
            SessionManager.pendingRenames.remove(player.getUniqueId());

            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                    "§aLodePoint successfully renamed to: §6" + lodeName);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            return true;
        }

        return true;
    }

    /**
     * Cancels the active timeout task for a pending creation.
     *
     * @param player The player whose task should be cancelled.
     */
    private void cancelPendingTask(Player player) {
        if (SessionManager.pendingTasks.containsKey(player.getUniqueId())) {
            int taskId = SessionManager.pendingTasks.get(player.getUniqueId());
            org.bukkit.Bukkit.getScheduler().cancelTask(taskId);
            SessionManager.pendingTasks.remove(player.getUniqueId());
        }
    }
}