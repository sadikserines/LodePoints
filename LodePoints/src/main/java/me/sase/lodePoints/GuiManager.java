package me.sase.lodePoints;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Handles all graphical user interfaces (GUIs) and their respective click events.
 */
public class GuiManager implements Listener {

    private final StorageManager storageManager;
    private final String GUI_TITLE = "LodePoints";
    private final String SETTINGS_TITLE = "Lode Settings";
    private final String SHARED_SETTINGS_TITLE = "Shared Lode";
    private final String PLAYER_LIST_TITLE = "Select Player (Grant)";
    private final String REVOKE_LIST_TITLE = "Select Player (Revoke)";
    private final String CONFIRM_TITLE = "Confirm: ";
    private final int PAGE_SIZE = 28;

    private final Map<UUID, Integer> playerPages = new HashMap<>();
    private final Map<UUID, Integer> listPages = new HashMap<>();

    private final Map<UUID, Location> physicalLocMemory = new HashMap<>();
    private final Map<UUID, Location> editingLocMemory = new HashMap<>();

    private final Map<UUID, Map<Integer, AvailableLode>> slotMemory = new HashMap<>();

    private final Map<UUID, UUID> pendingFriendAction = new HashMap<>();
    private final Map<UUID, String> pendingActionType = new HashMap<>();

    private final String URL_LODESTONE = "http://textures.minecraft.net/texture/f2c61783590b6e68473005b32ec0a08bc3b95d649036b358afe77ad8af884800";
    private final String URL_SETTINGS  = "http://textures.minecraft.net/texture/db4898c14428dd2e4011d9be3760ec6bab521ae5651f6e20ad5341a0f5afce28";
    private final String URL_IRON      = "http://textures.minecraft.net/texture/126b772329cf32f8643c4928626b6a325233ff61aa9c7725873a4bd66db3d692";
    private final String URL_GOLD      = "http://textures.minecraft.net/texture/54bf893fc6defad218f7836efefbe636f1c2cc1bb650c82fccd99f2c1ee6";
    private final String URL_NETHERITE = "http://textures.minecraft.net/texture/2980fe762f48861397f0c8dc2f8d13f7c166170038e973020689192a89308f3d";
    private final String URL_BEACON    = "http://textures.minecraft.net/texture/cde33c95fec1b8d988250f5f5b3a2485742439faeaa75ed506ea01d75e17f21";
    private final String URL_REDSTONE  = "http://textures.minecraft.net/texture/bb78fa5defe72debcd9c76ab9f4e114250479bb9b44f42887bbf6f738612b";

    private final String URL_PREV_PAGE = "http://textures.minecraft.net/texture/a185c97dbb8353de652698d24b64327b793a3f32a98be67b719fbedab35e";
    private final String URL_NEXT_PAGE = "http://textures.minecraft.net/texture/31c0ededd7115fc1b23d51ce966358b27195daf26ebb6e45a66c34c69c34091";
    private final String URL_INFO_PAGE = "http://textures.minecraft.net/texture/8375534f873f7cbd516084a208bad30546008622f5e3792b36b58538aa156943";

    public GuiManager(StorageManager storageManager) {
        this.storageManager = storageManager;
    }

    public void openLodeGui(Player player, Location currentLoc, int page) {
        playerPages.put(player.getUniqueId(), page);

        if (currentLoc != null) {
            physicalLocMemory.put(player.getUniqueId(), currentLoc);
        }

        slotMemory.put(player.getUniqueId(), new HashMap<>());

        Location physicalLoc = physicalLocMemory.get(player.getUniqueId());
        String lodeNameHeader = "Unknown";
        if (physicalLoc != null) {
            UUID owner = storageManager.getLodeOwner(physicalLoc);
            if (owner != null) {
                lodeNameHeader = storageManager.getLodeNameByLocation(owner, physicalLoc);
            }
        }

        Inventory gui = Bukkit.createInventory(null, 54, GUI_TITLE + " (" + lodeNameHeader + ")");
        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) gui.setItem(i, filler);
        }

        List<AvailableLode> allLodes = storageManager.getAvailableLodes(player);
        List<AvailableLode> displayLodes = new ArrayList<>();

        Location currentLocForFilter = physicalLocMemory.get(player.getUniqueId());

        for (AvailableLode lode : allLodes) {
            if (!isSameLocation(currentLocForFilter, lode.getLocation())) {
                displayLodes.add(lode);
            }
        }

        int totalLodes = displayLodes.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalLodes / PAGE_SIZE));
        if (page < 0) page = 0;
        if (page >= totalPages) page = totalPages - 1;

        int startIndex = page * PAGE_SIZE;
        int endIndex = Math.min(startIndex + PAGE_SIZE, totalLodes);

        if (page > 0) gui.setItem(2, createCustomHead("§e< Previous Page", URL_PREV_PAGE));
        else gui.setItem(2, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));

        gui.setItem(4, createCustomHead("§aPage [" + (page + 1) + "/" + totalPages + "]", URL_INFO_PAGE));

        if (endIndex < totalLodes) gui.setItem(6, createCustomHead("§eNext Page >", URL_NEXT_PAGE));
        else gui.setItem(6, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));

        gui.setItem(49, createCustomHead("§6Current Lode Settings", URL_SETTINGS, "§7Click to manage the point", "§7you are currently standing on"));

        int slotIndex = 10;
        for (int i = startIndex; i < endIndex; i++) {
            AvailableLode lode = displayLodes.get(i);

            if (slotIndex % 9 == 0) slotIndex++;
            if (slotIndex % 9 == 8) slotIndex += 2;
            if (slotIndex >= 44) break;

            String displayName = lode.getName();
            if (!lode.getOwner().equals(player.getUniqueId())) {
                String ownerName = Bukkit.getOfflinePlayer(lode.getOwner()).getName();
                displayName += " §7(" + ownerName + ")";
            }

            ItemStack icon = createCustomHead("§e" + displayName, URL_LODESTONE,
                    "§7Left Click to §eTeleport§7!",
                    "",
                    "§6Right Click §8► §7Open Settings",
                    "§8[X: " + lode.getLocation().getBlockX() + ", Y: " + lode.getLocation().getBlockY() + ", Z: " + lode.getLocation().getBlockZ() + "]");

            gui.setItem(slotIndex, icon);
            slotMemory.get(player.getUniqueId()).put(slotIndex, lode);
            slotIndex++;
        }
        player.openInventory(gui);
    }

    public void openSettingsGui(Player player) {
        Location editingLoc = editingLocMemory.get(player.getUniqueId());
        String lodeName = storageManager.getLodeNameByLocation(player.getUniqueId(), editingLoc);
        if (lodeName == null) lodeName = "Unknown";

        Inventory gui = Bukkit.createInventory(null, 54, SETTINGS_TITLE + " (" + lodeName + ")");

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) gui.setItem(i, filler);
        }

        gui.setItem(21, createCustomHead("§eSet Access", URL_GOLD, "§7Manage who can use this point.", "", "§eLeft Click §8► §7Grant Access", "§cRight Click §8► §7Revoke Access"));
        gui.setItem(23, createCustomHead("§bChange Icon", URL_BEACON, "§7Change the display icon (Coming soon)"));
        gui.setItem(29, createCustomHead("§aRename", URL_IRON, "§7Rename this LodePoint"));
        gui.setItem(33, createCustomHead("§cRemove LodePoint", URL_NETHERITE, "§7Deactivates the LodePoint and returns the Core"));

        gui.setItem(49, createCustomHead("§cGo Back", URL_REDSTONE, "§7Return to main menu"));

        player.openInventory(gui);
    }

    public void openSharedSettingsGui(Player player) {
        Location editingLoc = editingLocMemory.get(player.getUniqueId());
        UUID owner = storageManager.getLodeOwner(editingLoc);
        String lodeName = "Unknown";
        if (owner != null) {
            lodeName = storageManager.getLodeNameByLocation(owner, editingLoc);
        }

        Inventory gui = Bukkit.createInventory(null, 54, SHARED_SETTINGS_TITLE + " (" + lodeName + ")");

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) gui.setItem(i, filler);
        }

        gui.setItem(31, createCustomHead("§8Remove Access", URL_NETHERITE, "§7Disconnect yourself from this LodePoint."));
        gui.setItem(49, createCustomHead("§cGo Back", URL_REDSTONE, "§7Return to main menu"));

        player.openInventory(gui);
    }

    public void openPlayerSelectGui(Player player, int page) {
        listPages.put(player.getUniqueId(), page);
        Inventory gui = Bukkit.createInventory(null, 54, PLAYER_LIST_TITLE);

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) gui.setItem(i, filler);
        }

        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        players.remove(player);

        int total = players.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / PAGE_SIZE));
        if (page < 0) page = 0;
        if (page >= totalPages) page = totalPages - 1;

        int startIndex = page * PAGE_SIZE;
        int endIndex = Math.min(startIndex + PAGE_SIZE, total);

        if (page > 0) gui.setItem(2, createCustomHead("§e< Previous Page", URL_PREV_PAGE));
        else gui.setItem(2, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));

        gui.setItem(4, createCustomHead("§aPage [" + (page + 1) + "/" + totalPages + "]", URL_INFO_PAGE));

        if (endIndex < total) gui.setItem(6, createCustomHead("§eNext Page >", URL_NEXT_PAGE));
        else gui.setItem(6, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));

        gui.setItem(49, createCustomHead("§cGo Back", URL_REDSTONE, "§7Return to settings"));

        int slotIndex = 10;
        for (int i = startIndex; i < endIndex; i++) {
            Player target = players.get(i);
            if (slotIndex % 9 == 0) slotIndex++;
            if (slotIndex % 9 == 8) slotIndex += 2;
            if (slotIndex >= 44) break;

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(target);
            meta.setDisplayName("§e" + target.getName());
            head.setItemMeta(meta);

            gui.setItem(slotIndex, head);
            slotIndex++;
        }
        player.openInventory(gui);
    }

    public void openRevokeSelectGui(Player player, int page) {
        Location editingLoc = editingLocMemory.get(player.getUniqueId());
        String lodeName = storageManager.getLodeNameByLocation(player.getUniqueId(), editingLoc);
        List<String> friends = storageManager.getFriends(player.getUniqueId(), lodeName);

        if (friends == null || friends.isEmpty()) {
            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                    "§cYou haven't granted access to anyone for this LodePoint yet.");
            player.closeInventory();
            return;
        }

        listPages.put(player.getUniqueId(), page);
        Inventory gui = Bukkit.createInventory(null, 54, REVOKE_LIST_TITLE);

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) gui.setItem(i, filler);
        }

        int total = friends.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / PAGE_SIZE));
        if (page < 0) page = 0;
        if (page >= totalPages) page = totalPages - 1;

        int startIndex = page * PAGE_SIZE;
        int endIndex = Math.min(startIndex + PAGE_SIZE, total);

        if (page > 0) gui.setItem(2, createCustomHead("§e< Previous Page", URL_PREV_PAGE));
        else gui.setItem(2, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));

        gui.setItem(4, createCustomHead("§aPage [" + (page + 1) + "/" + totalPages + "]", URL_INFO_PAGE));

        if (endIndex < total) gui.setItem(6, createCustomHead("§eNext Page >", URL_NEXT_PAGE));
        else gui.setItem(6, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));

        gui.setItem(49, createCustomHead("§cGo Back", URL_REDSTONE, "§7Return to settings"));

        int slotIndex = 10;
        for (int i = startIndex; i < endIndex; i++) {
            String uuidStr = friends.get(i);
            if (slotIndex % 9 == 0) slotIndex++;
            if (slotIndex % 9 == 8) slotIndex += 2;
            if (slotIndex >= 44) break;

            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(UUID.fromString(uuidStr));

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(offlinePlayer);
            meta.setDisplayName("§c" + (offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown Player"));
            head.setItemMeta(meta);

            gui.setItem(slotIndex, head);
            slotIndex++;
        }
        player.openInventory(gui);
    }

    public void openConfirmGui(Player player, String targetName) {
        Inventory gui = Bukkit.createInventory(null, 54, CONFIRM_TITLE + targetName);
        String action = pendingActionType.getOrDefault(player.getUniqueId(), "GRANT");

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");

        String yesLore = "";
        if (action.equals("GRANT")) yesLore = "§7Grant access to player " + targetName;
        else if (action.equals("REVOKE")) yesLore = "§7Revoke access from player " + targetName;
        else if (action.equals("SELF_REVOKE")) yesLore = "§7Leave this LodePoint (" + targetName + ")";

        ItemStack yesItem = createItem(Material.LIME_STAINED_GLASS_PANE, "§aYes", yesLore);
        ItemStack noItem = createItem(Material.RED_STAINED_GLASS_PANE, "§cNo", "§7Cancel");

        for (int i = 0; i < 54; i++) {
            int row = i / 9;
            int col = i % 9;

            if (row == 0 || row == 5 || col == 0 || col == 8) {
                gui.setItem(i, filler);
            }
            else if ((row == 2 || row == 3) && (col == 2 || col == 3)) {
                gui.setItem(i, yesItem);
            }
            else if ((row == 2 || row == 3) && (col == 5 || col == 6)) {
                gui.setItem(i, noItem);
            }
        }

        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();

        if (!title.startsWith(GUI_TITLE) && !title.startsWith(SETTINGS_TITLE) && !title.startsWith(SHARED_SETTINGS_TITLE) &&
                !title.startsWith(PLAYER_LIST_TITLE) && !title.startsWith(REVOKE_LIST_TITLE) &&
                !title.startsWith(CONFIRM_TITLE)) return;

        event.setCancelled(true);

        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();
        Material type = clickedItem.getType();
        int slot = event.getRawSlot();

        Location physicalLoc = physicalLocMemory.get(player.getUniqueId());

        // A) MAIN MENU
        if (title.startsWith(GUI_TITLE)) {
            int currentPage = playerPages.getOrDefault(player.getUniqueId(), 0);

            if (slot == 2 && type == Material.PLAYER_HEAD) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                openLodeGui(player, null, currentPage - 1);
            }
            else if (slot == 6 && type == Material.PLAYER_HEAD) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                openLodeGui(player, null, currentPage + 1);
            }
            else if (slot == 49) {
                if (physicalLoc != null) {
                    UUID owner = storageManager.getLodeOwner(physicalLoc);
                    if (owner != null) {
                        editingLocMemory.put(player.getUniqueId(), physicalLoc);
                        if (owner.equals(player.getUniqueId())) {
                            openSettingsGui(player);
                        } else {
                            openSharedSettingsGui(player);
                        }
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1f, 1f);
                    }
                } else {
                    player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                            ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                            "§cYou are not physically standing on a LodePoint right now!");
                }
            }
            else if (type == Material.PLAYER_HEAD && slot >= 10 && slot <= 43) {
                Map<Integer, AvailableLode> memory = slotMemory.get(player.getUniqueId());
                if (memory != null && memory.containsKey(slot)) {
                    AvailableLode targetLode = memory.get(slot);

                    if (event.isRightClick()) {
                        editingLocMemory.put(player.getUniqueId(), targetLode.getLocation());

                        if (targetLode.getOwner().equals(player.getUniqueId())) {
                            openSettingsGui(player);
                        } else {
                            openSharedSettingsGui(player);
                        }
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1f, 1f);
                    }
                    else if (event.isLeftClick()) {
                        player.closeInventory();
                        playerPages.remove(player.getUniqueId());

                        Location departureLoc = player.getLocation().clone();

                        physicalLocMemory.remove(player.getUniqueId());
                        editingLocMemory.remove(player.getUniqueId());
                        slotMemory.remove(player.getUniqueId());

                        Location teleportLoc = targetLode.getLocation().clone().add(0.5, 1.0, 0.5);
                        teleportLoc.setYaw(player.getLocation().getYaw());
                        teleportLoc.setPitch(player.getLocation().getPitch());

                        player.teleport(teleportLoc);

                        departureLoc.getWorld().playSound(departureLoc, Sound.BLOCK_FIRE_EXTINGUISH, 0.3f, 1.5f);

                        teleportLoc.getWorld().playSound(teleportLoc, Sound.BLOCK_FIRE_EXTINGUISH, 0.3f, 1.5f);

                        player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                                ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                                "§aTeleported to §e" + targetLode.getName());

                        Bukkit.getScheduler().runTaskLater(LodePoints.getInstance(), () -> {
                            departureLoc.getWorld().spawnParticle(Particle.CLOUD, departureLoc.clone().add(0, 1, 0), 40, 0.4, 0.5, 0.4, 0.05);
                            departureLoc.getWorld().spawnParticle(Particle.SMOKE, departureLoc.clone().add(0, 1, 0), 30, 0.3, 0.5, 0.3, 0.05);

                            teleportLoc.getWorld().spawnParticle(Particle.CLOUD, teleportLoc.clone().add(0, 1, 0), 40, 0.4, 0.5, 0.4, 0.05);
                            teleportLoc.getWorld().spawnParticle(Particle.SMOKE, teleportLoc.clone().add(0, 1, 0), 30, 0.3, 0.5, 0.3, 0.05);
                        }, 1L);
                    }
                }
            }
        }

        // B) SETTINGS MENU (Own Lode)
        else if (title.startsWith(SETTINGS_TITLE)) {
            Location editingLoc = editingLocMemory.get(player.getUniqueId());
            String lodeName = storageManager.getLodeNameByLocation(player.getUniqueId(), editingLoc);

            if (slot == 49 && type == Material.PLAYER_HEAD) {
                openLodeGui(player, null, 0);
            }
            else if (slot == 29 && type == Material.PLAYER_HEAD) {
                player.closeInventory();
                SessionManager.pendingRenames.put(player.getUniqueId(), lodeName);
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§aLodePoint renaming to §6" + lodeName);
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§7Please open chat and type §e/lopo rename <new_name>");
            }
            else if (slot == 33 && type == Material.PLAYER_HEAD) {
                storageManager.deleteLode(player, lodeName);
                player.closeInventory();

                HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(LodePointCore.getCoreItem());
                if (!leftover.isEmpty()) player.getWorld().dropItem(player.getLocation(), LodePointCore.getCoreItem());

                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§aLodePoint successfully deactivated! Core returned.");
                player.playSound(player.getLocation(), Sound.BLOCK_STONE_BREAK, 1f, 1f);
            }
            else if (slot == 21 && type == Material.PLAYER_HEAD) {
                if (event.isLeftClick()) {
                    pendingActionType.put(player.getUniqueId(), "GRANT");
                    openPlayerSelectGui(player, 0);
                } else if (event.isRightClick()) {
                    pendingActionType.put(player.getUniqueId(), "REVOKE");
                    openRevokeSelectGui(player, 0);
                }
            }
            else if (slot == 23 && type == Material.PLAYER_HEAD) {
                player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                        ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                        "§eIcon changing feature will be added soon!");
                player.closeInventory();
            }
        }

        // C) SHARED SETTINGS MENU
        else if (title.startsWith(SHARED_SETTINGS_TITLE)) {
            Location editingLoc = editingLocMemory.get(player.getUniqueId());

            if (slot == 49 && type == Material.PLAYER_HEAD) {
                openLodeGui(player, null, 0);
            }
            else if (slot == 31 && type == Material.PLAYER_HEAD) {
                UUID owner = storageManager.getLodeOwner(editingLoc);
                if (owner != null) {
                    String lodeName = storageManager.getLodeNameByLocation(owner, editingLoc);
                    pendingActionType.put(player.getUniqueId(), "SELF_REVOKE");
                    openConfirmGui(player, lodeName);
                }
            }
        }

        // D) PLAYER SELECT LISTS
        else if (title.startsWith(PLAYER_LIST_TITLE) || title.startsWith(REVOKE_LIST_TITLE)) {
            int currentPage = listPages.getOrDefault(player.getUniqueId(), 0);

            if (slot == 2 && type == Material.PLAYER_HEAD) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                if (title.startsWith(PLAYER_LIST_TITLE)) openPlayerSelectGui(player, currentPage - 1);
                else openRevokeSelectGui(player, currentPage - 1);
            }
            else if (slot == 6 && type == Material.PLAYER_HEAD) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                if (title.startsWith(PLAYER_LIST_TITLE)) openPlayerSelectGui(player, currentPage + 1);
                else openRevokeSelectGui(player, currentPage + 1);
            }
            else if (slot == 49 && type == Material.PLAYER_HEAD) {
                openSettingsGui(player);
            }
            else if (type == Material.PLAYER_HEAD && slot >= 10 && slot <= 43) {
                SkullMeta meta = (SkullMeta) clickedItem.getItemMeta();
                if (meta != null && meta.getOwningPlayer() != null) {
                    OfflinePlayer target = meta.getOwningPlayer();
                    if (target != null && target.getName() != null) {
                        pendingFriendAction.put(player.getUniqueId(), target.getUniqueId());
                        openConfirmGui(player, target.getName());
                    }
                }
            }
        }

        // E) CONFIRM MENU
        else if (title.startsWith(CONFIRM_TITLE)) {
            String action = pendingActionType.get(player.getUniqueId());
            Location editingLoc = editingLocMemory.get(player.getUniqueId());

            if (type == Material.LIME_STAINED_GLASS_PANE) {
                if (action != null && editingLoc != null) {

                    if (action.equals("SELF_REVOKE")) {
                        UUID owner = storageManager.getLodeOwner(editingLoc);
                        if (owner != null) {
                            String lodeName = storageManager.getLodeNameByLocation(owner, editingLoc);
                            storageManager.revokeAccess(owner, lodeName, player.getUniqueId());
                            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                                    "§aYou have disconnected from this LodePoint!");
                            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_BREAK, 1f, 1f);
                            openLodeGui(player, null, 0);
                        }
                        return;
                    }

                    UUID targetId = pendingFriendAction.get(player.getUniqueId());
                    if (targetId != null) {
                        String lodeName = storageManager.getLodeNameByLocation(player.getUniqueId(), editingLoc);

                        if (action.equals("GRANT")) {
                            storageManager.grantAccess(player.getUniqueId(), lodeName, targetId);
                            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                                    "§aAccess successfully granted!");
                        } else if (action.equals("REVOKE")) {
                            storageManager.revokeAccess(player.getUniqueId(), lodeName, targetId);
                            player.sendMessage(ChatColor.DARK_GRAY + " " + ChatColor.BOLD + "LodePoints" +
                                    ChatColor.WHITE + ChatColor.BOLD + " ▶ " +
                                    "§aAccess successfully revoked!");
                        }
                        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
                    }
                }
                player.closeInventory();
            }
            else if (type == Material.RED_STAINED_GLASS_PANE) {
                if ("SELF_REVOKE".equals(action)) {
                    openSharedSettingsGui(player);
                } else {
                    openSettingsGui(player);
                }
            }
        }
    }

    private ItemStack createItem(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createCustomHead(String name, String textureUrl, String... lore) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();

        try {
            org.bukkit.profile.PlayerProfile profile = Bukkit.createPlayerProfile(UUID.nameUUIDFromBytes(textureUrl.getBytes()));
            org.bukkit.profile.PlayerTextures textures = profile.getTextures();
            textures.setSkin(new java.net.URL(textureUrl));
            profile.setTextures(textures);
            meta.setOwnerProfile(profile);
        } catch (Exception e) {
            e.printStackTrace();
        }

        meta.setDisplayName(name);
        if (lore.length > 0) meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    private boolean isSameLocation(Location loc1, Location loc2) {
        if (loc1 == null || loc2 == null) return false;
        return loc1.getWorld().getName().equals(loc2.getWorld().getName()) &&
                loc1.getBlockX() == loc2.getBlockX() &&
                loc1.getBlockY() == loc2.getBlockY() &&
                loc1.getBlockZ() == loc2.getBlockZ();
    }
}