package me.sase.lodePoints;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Validates interactions with LodePoints and standard Lodestones.
 */
public class LodeValidator {

    /**
     * Checks if the clicked block is a valid material for a LodePoint.
     *
     * @param block  The block interacted with.
     * @param player The player interacting.
     * @return True if valid, false otherwise.
     */
    public static boolean isValidLodeInteraction(Block block, Player player) {
        return block.getType() == Material.LODESTONE;
    }
}