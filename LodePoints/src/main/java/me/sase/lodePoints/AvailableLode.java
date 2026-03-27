package me.sase.lodePoints;

import org.bukkit.Location;
import java.util.UUID;

/**
 * Represents a LodePoint that is available for a player to teleport to or manage.
 */
public class AvailableLode {
    private final String name;
    private final UUID owner;
    private final Location location;

    /**
     * Constructs a new AvailableLode instance.
     *
     * @param name     The name of the LodePoint.
     * @param owner    The UUID of the player who owns this LodePoint.
     * @param location The physical location of the LodePoint.
     */
    public AvailableLode(String name, UUID owner, Location location) {
        this.name = name;
        this.owner = owner;
        this.location = location;
    }

    /**
     * Gets the name of the LodePoint.
     *
     * @return The name string.
     */
    public String getName() {
        return name;
    }

    /**
     * Gets the UUID of the owner.
     *
     * @return The owner's UUID.
     */
    public UUID getOwner() {
        return owner;
    }

    /**
     * Gets the location of the LodePoint.
     *
     * @return The Location object.
     */
    public Location getLocation() {
        return location;
    }
}