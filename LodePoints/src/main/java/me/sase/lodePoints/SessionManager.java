package me.sase.lodePoints;

import org.bukkit.Location;
import java.util.HashMap;
import java.util.UUID;

/**
 * Manages active player sessions such as pending LodePoint creations and renames.
 */
public class SessionManager {

    public static final HashMap<UUID, Location> pendingCreates = new HashMap<>();

    public static final HashMap<UUID, String> pendingRenames = new HashMap<>();

    public static final HashMap<UUID, Integer> pendingTasks = new HashMap<>();
}