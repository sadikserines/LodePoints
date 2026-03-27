package me.sase.lodePoints;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;

/**
 * The main plugin class for LodePoints. Handles initialization, event registration, and cleanup.
 */
public final class LodePoints extends JavaPlugin {

    private static LodePoints instance;
    private StorageManager storageManager;

    /**
     * Called when the plugin is enabled.
     */
    @Override
    public void onEnable() {
        instance = this;

        LodePointCore.registerRecipe();

        storageManager = new StorageManager(this);
        GuiManager guiManager = new GuiManager(storageManager);

        getServer().getPluginManager().registerEvents(guiManager, this);
        getServer().getPluginManager().registerEvents(new LodeInteractListener(storageManager, guiManager), this);
        getServer().getPluginManager().registerEvents(new LodeBreakListener(storageManager), this);

        getCommand("lodepoint").setExecutor(new LodeCommand(storageManager));

        // Returns pending cores if a player disconnects while naming
        getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                if (SessionManager.pendingCreates.containsKey(event.getPlayer().getUniqueId())) {
                    SessionManager.pendingCreates.remove(event.getPlayer().getUniqueId());

                    if (SessionManager.pendingTasks.containsKey(event.getPlayer().getUniqueId())) {
                        org.bukkit.Bukkit.getScheduler().cancelTask(SessionManager.pendingTasks.get(event.getPlayer().getUniqueId()));
                        SessionManager.pendingTasks.remove(event.getPlayer().getUniqueId());
                    }

                    HashMap<Integer, ItemStack> leftover = event.getPlayer().getInventory().addItem(LodePointCore.getCoreItem());
                    if (!leftover.isEmpty()) event.getPlayer().getWorld().dropItem(event.getPlayer().getLocation(), LodePointCore.getCoreItem());
                }
                SessionManager.pendingRenames.remove(event.getPlayer().getUniqueId());
            }
        }, this);

        getLogger().info(ChatColor.GREEN + "LodePoints enabled! Teleportation system is ready.");
    }

    /**
     * Called when the plugin is disabled.
     */
    @Override
    public void onDisable() {
        getLogger().info(ChatColor.RED + "LodePoints disabled.");
    }

    /**
     * Gets the main plugin instance.
     *
     * @return The LodePoints instance.
     */
    public static LodePoints getInstance() {
        return instance;
    }

    /**
     * Gets the storage manager handling YML data.
     *
     * @return The StorageManager.
     */
    public StorageManager getStorageManager() {
        return storageManager;
    }
}