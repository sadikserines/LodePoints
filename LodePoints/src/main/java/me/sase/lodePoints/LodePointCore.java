package me.sase.lodePoints;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.Arrays;
import java.util.UUID;

/**
 * Handles the creation and registration of the custom LodePoint Core item.
 */
public class LodePointCore {

    private static final String URL_CORE = "http://textures.minecraft.net/texture/f2c61783590b6e68473005b32ec0a08bc3b95d649036b358afe77ad8af884800";

    /**
     * Generates the physical ItemStack for the LodePoint Core.
     *
     * @return A custom player head representing the Core.
     */
    public static ItemStack getCoreItem() {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();

        try {
            org.bukkit.profile.PlayerProfile profile = Bukkit.createPlayerProfile(UUID.nameUUIDFromBytes(URL_CORE.getBytes()));
            org.bukkit.profile.PlayerTextures textures = profile.getTextures();
            textures.setSkin(new java.net.URL(URL_CORE));
            profile.setTextures(textures);
            meta.setOwnerProfile(profile);
        } catch (Exception e) {
            e.printStackTrace();
        }

        meta.setDisplayName("§8§lLodePoint Core");
        meta.setLore(Arrays.asList(
                "§7A powerful magnetic core.",
                "§7Right-click on a Lodestone",
                "§7to activate a new LodePoint."
        ));
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Registers the crafting recipe for the LodePoint Core into the server.
     */
    public static void registerRecipe() {
        NamespacedKey key = new NamespacedKey(LodePoints.getInstance(), "lodepoint_core");
        Bukkit.removeRecipe(key);

        ShapedRecipe recipe = new ShapedRecipe(key, getCoreItem());

        recipe.shape(
                "NEN",
                "ELE",
                "NEN"
        );

        recipe.setIngredient('N', Material.NETHERITE_INGOT);
        recipe.setIngredient('E', Material.ENDER_PEARL);
        recipe.setIngredient('L', Material.LODESTONE);

        Bukkit.addRecipe(recipe);
    }

    /**
     * Checks if a given ItemStack is a valid LodePoint Core.
     *
     * @param item The item to check.
     * @return True if the item is a LodePoint Core, false otherwise.
     */
    public static boolean isCore(ItemStack item) {
        if (item == null || item.getType() != Material.PLAYER_HEAD) return false;
        if (!item.hasItemMeta()) return false;

        ItemMeta meta = item.getItemMeta();
        return meta.hasDisplayName() && meta.getDisplayName().equals("§8§lLodePoint Core");
    }
}