package me.sase.lodePoints;

import org.bukkit.Location;
import org.bukkit.Bukkit;

/**
 * A serializable representation of a Bukkit Location for LodePoints.
 */
public class LodeLocation {
    private final String name;
    private final String worldName;
    private final double x, y, z;
    private final float yaw, pitch;

    /**
     * Constructs a LodeLocation from a standard Bukkit Location.
     *
     * @param name The name of the location.
     * @param loc  The Bukkit Location.
     */
    public LodeLocation(String name, Location loc) {
        this.name = name;
        this.worldName = loc.getWorld().getName();
        this.x = loc.getX();
        this.y = loc.getY();
        this.z = loc.getZ();
        this.yaw = loc.getYaw();
        this.pitch = loc.getPitch();
    }

    /**
     * Converts this LodeLocation back into a Bukkit Location.
     *
     * @return The Bukkit Location.
     */
    public Location getLocation() {
        return new Location(Bukkit.getWorld(worldName), x, y, z, yaw, pitch);
    }

    /**
     * Gets the name of this location.
     *
     * @return The name string.
     */
    public String getName() {
        return name;
    }
}