package me.sase.lodePoints;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Handles all YML database operations including saving, loading, renaming, and sharing LodePoints.
 */
public class StorageManager {

    private final LodePoints plugin;
    private File file;
    private FileConfiguration config;

    /**
     * Initializes the StorageManager and ensures the file exists.
     *
     * @param plugin The main plugin instance.
     */
    public StorageManager(LodePoints plugin) {
        this.plugin = plugin;
        createFile();
    }

    /**
     * Creates the internal lodepoints.yml file if it does not exist.
     */
    private void createFile() {
        file = new File(plugin.getDataFolder(), "lodepoints.yml");
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        config = YamlConfiguration.loadConfiguration(file);
    }

    /**
     * Saves the current configuration to the disk.
     */
    public void saveConfig() {
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Saves a new LodePoint to the database.
     *
     * @param player   The owner.
     * @param lodeName The name of the point.
     * @param loc      The physical location.
     */
    public void saveLode(Player player, String lodeName, Location loc) {
        String path = "players." + player.getUniqueId() + "." + lodeName;
        config.set(path + ".world", loc.getWorld().getName());
        config.set(path + ".x", loc.getX());
        config.set(path + ".y", loc.getY());
        config.set(path + ".z", loc.getZ());
        config.set(path + ".yaw", loc.getYaw());
        config.set(path + ".pitch", loc.getPitch());
        saveConfig();
    }

    /**
     * Retrieves all LodePoint names belonging to a player.
     *
     * @param player The player.
     * @return A list of names.
     */
    public List<String> getLodeNames(Player player) {
        String path = "players." + player.getUniqueId();
        if (!config.contains(path)) return new ArrayList<>();
        Set<String> keys = config.getConfigurationSection(path).getKeys(false);
        return new ArrayList<>(keys);
    }

    /**
     * Retrieves the exact Location of a specific LodePoint.
     *
     * @param player   The owner.
     * @param lodeName The name of the point.
     * @return The Location, or null if not found.
     */
    public Location getLodeLocation(Player player, String lodeName) {
        String path = "players." + player.getUniqueId() + "." + lodeName;
        if (!config.contains(path)) return null;

        String worldName = config.getString(path + ".world");
        double x = config.getDouble(path + ".x");
        double y = config.getDouble(path + ".y");
        double z = config.getDouble(path + ".z");
        float yaw = (float) config.getDouble(path + ".yaw");
        float pitch = (float) config.getDouble(path + ".pitch");

        return new Location(Bukkit.getWorld(worldName), x, y, z, yaw, pitch);
    }

    /**
     * Checks if a player owns a LodePoint with the specified name.
     *
     * @param player   The player.
     * @param lodeName The name of the point.
     * @return True if exists, otherwise false.
     */
    public boolean hasLode(Player player, String lodeName) {
        return config.contains("players." + player.getUniqueId() + "." + lodeName);
    }

    /**
     * Checks if a specific location is registered as a LodePoint by ANY player.
     *
     * @param loc The physical location.
     * @return True if registered, otherwise false.
     */
    public boolean isLodeRegisteredGlobal(Location loc) {
        return getLodeOwner(loc) != null;
    }

    /**
     * Retrieves the UUID of the owner of a specific LodePoint location.
     *
     * @param loc The physical location.
     * @return The UUID of the owner, or null if unclaimed.
     */
    public UUID getLodeOwner(Location loc) {
        if (config.getConfigurationSection("players") == null) return null;
        for (String uuidStr : config.getConfigurationSection("players").getKeys(false)) {
            String path = "players." + uuidStr;
            if (config.getConfigurationSection(path) == null) continue;

            for (String name : config.getConfigurationSection(path).getKeys(false)) {
                String key = path + "." + name;
                if (loc.getWorld().getName().equals(config.getString(key + ".world")) &&
                        loc.getBlockX() == config.getInt(key + ".x") &&
                        loc.getBlockY() == config.getInt(key + ".y") &&
                        loc.getBlockZ() == config.getInt(key + ".z")) {
                    return UUID.fromString(uuidStr);
                }
            }
        }
        return null;
    }

    /**
     * Retrieves the name of a LodePoint based on its location and owner.
     *
     * @param ownerId The UUID of the owner.
     * @param loc     The physical location.
     * @return The name of the LodePoint, or null.
     */
    public String getLodeNameByLocation(UUID ownerId, Location loc) {
        String path = "players." + ownerId;
        if (config.getConfigurationSection(path) == null) return null;
        for (String name : config.getConfigurationSection(path).getKeys(false)) {
            String key = path + "." + name;
            if (loc.getWorld().getName().equals(config.getString(key + ".world")) &&
                    loc.getBlockX() == config.getInt(key + ".x") &&
                    loc.getBlockY() == config.getInt(key + ".y") &&
                    loc.getBlockZ() == config.getInt(key + ".z")) {
                return name;
            }
        }
        return null;
    }

    /**
     * Deletes a LodePoint from the database.
     *
     * @param player   The owner.
     * @param lodeName The name of the point.
     */
    public void deleteLode(Player player, String lodeName) {
        config.set("players." + player.getUniqueId() + "." + lodeName, null);
        saveConfig();
    }

    /**
     * Renames an existing LodePoint while preserving its data and friend access.
     *
     * @param player  The owner.
     * @param oldName The old name.
     * @param newName The new name.
     */
    public void renameLode(Player player, String oldName, String newName) {
        String oldPath = "players." + player.getUniqueId() + "." + oldName;
        String newPath = "players." + player.getUniqueId() + "." + newName;

        config.set(newPath + ".world", config.getString(oldPath + ".world"));
        config.set(newPath + ".x", config.getDouble(oldPath + ".x"));
        config.set(newPath + ".y", config.getDouble(oldPath + ".y"));
        config.set(newPath + ".z", config.getDouble(oldPath + ".z"));
        config.set(newPath + ".yaw", config.getDouble(oldPath + ".yaw"));
        config.set(newPath + ".pitch", config.getDouble(oldPath + ".pitch"));

        if (config.contains(oldPath + ".friends")) {
            config.set(newPath + ".friends", config.getStringList(oldPath + ".friends"));
        }

        config.set(oldPath, null);
        saveConfig();
    }

    /**
     * Grants usage access of a LodePoint to another player.
     *
     * @param owner    The owner's UUID.
     * @param lodeName The name of the point.
     * @param friend   The UUID of the player receiving access.
     */
    public void grantAccess(UUID owner, String lodeName, UUID friend) {
        String path = "players." + owner + "." + lodeName + ".friends";
        List<String> friends = config.getStringList(path);
        if (!friends.contains(friend.toString())) {
            friends.add(friend.toString());
            config.set(path, friends);
            saveConfig();
        }
    }

    /**
     * Checks if a player has permission to use a specific LodePoint.
     *
     * @param owner                The owner's UUID.
     * @param lodeName             The name of the point.
     * @param playerWhoWantsAccess The UUID of the player trying to access.
     * @return True if permitted, otherwise false.
     */
    public boolean hasAccess(UUID owner, String lodeName, UUID playerWhoWantsAccess) {
        if (owner.equals(playerWhoWantsAccess)) return true;
        String path = "players." + owner + "." + lodeName + ".friends";
        List<String> friends = config.getStringList(path);
        return friends.contains(playerWhoWantsAccess.toString());
    }

    /**
     * Gets a list of player UUIDs that have access to a specific LodePoint.
     *
     * @param owner    The owner's UUID.
     * @param lodeName The name of the point.
     * @return A list of UUID strings.
     */
    public List<String> getFriends(UUID owner, String lodeName) {
        String path = "players." + owner + "." + lodeName + ".friends";
        if (config.contains(path)) {
            return config.getStringList(path);
        }
        return new ArrayList<>();
    }

    /**
     * Revokes access of a LodePoint from a player.
     *
     * @param owner    The owner's UUID.
     * @param lodeName The name of the point.
     * @param friend   The UUID of the player losing access.
     */
    public void revokeAccess(UUID owner, String lodeName, UUID friend) {
        String path = "players." + owner + "." + lodeName + ".friends";
        List<String> friends = config.getStringList(path);
        if (friends.contains(friend.toString())) {
            friends.remove(friend.toString());
            config.set(path, friends);
            saveConfig();
        }
    }

    /**
     * Retrieves all LodePoints a player has access to (both owned and shared).
     *
     * @param player The player requesting access.
     * @return A consolidated list of available LodePoints.
     */
    public List<AvailableLode> getAvailableLodes(Player player) {
        List<AvailableLode> ownLodes = new ArrayList<>();
        List<AvailableLode> sharedLodes = new ArrayList<>();

        if (config.getConfigurationSection("players") == null) return ownLodes;

        for (String uuidStr : config.getConfigurationSection("players").getKeys(false)) {
            UUID ownerId = UUID.fromString(uuidStr);
            String path = "players." + uuidStr;
            if (config.getConfigurationSection(path) == null) continue;

            for (String lodeName : config.getConfigurationSection(path).getKeys(false)) {
                String key = path + "." + lodeName;

                boolean isOwner = ownerId.equals(player.getUniqueId());
                boolean isFriend = false;

                if (!isOwner && config.contains(key + ".friends")) {
                    isFriend = config.getStringList(key + ".friends").contains(player.getUniqueId().toString());
                }

                if (isOwner || isFriend) {
                    Location loc = new Location(
                            Bukkit.getWorld(config.getString(key + ".world")),
                            config.getDouble(key + ".x"),
                            config.getDouble(key + ".y"),
                            config.getDouble(key + ".z"),
                            (float) config.getDouble(key + ".yaw"),
                            (float) config.getDouble(key + ".pitch")
                    );

                    AvailableLode lode = new AvailableLode(lodeName, ownerId, loc);

                    if (isOwner) {
                        ownLodes.add(lode);
                    } else {
                        sharedLodes.add(lode);
                    }
                }
            }
        }

        ownLodes.addAll(sharedLodes);
        return ownLodes;
    }
}