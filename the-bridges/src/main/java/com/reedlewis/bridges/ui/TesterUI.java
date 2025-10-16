package com.reedlewis.bridges.ui;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.world.SkylandsTools;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Arrays;

public class TesterUI {

    private static final String TITLE = ChatColor.DARK_GREEN + "Skylands Tester";

    public static void openFor(Player p, World runtime) {
        Inventory inv = Bukkit.createInventory(null, 9, TITLE);

        inv.setItem(1, named(Material.GREEN_WOOL, ChatColor.GREEN + "Start 10s Drop"));
        inv.setItem(3, named(Material.CHEST, ChatColor.YELLOW + "Rerandomize Ores"));
        inv.setItem(4, named(Material.PIG_SPAWN_EGG, ChatColor.AQUA + "Spawn Animals Now"));
        inv.setItem(5, named(Material.BARRIER, ChatColor.RED + "End Test (Return)"));

        p.openInventory(inv);
    }

    public static void handleClick(InventoryClickEvent ev) {
        if (ev.getView().getTitle() == null) return;
        if (!ev.getView().getTitle().equals(TITLE)) return;
        ev.setCancelled(true);
        if (!(ev.getWhoClicked() instanceof Player)) return;
        Player p = (Player) ev.getWhoClicked();
        ItemStack clicked = ev.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        String name = clicked.getItemMeta() != null ? clicked.getItemMeta().getDisplayName() : "";

        World runtime = p.getWorld();

        if (name.contains("Start 10s Drop")) {
            p.sendMessage(ChatColor.GOLD + "Starting test countdown: bridges will drop in 10 seconds...");
            // broadcast short countdown titles locally
            new BukkitRunnable() {
                int t = 10;
                @Override public void run() {
                    if (t <= 0) {
                        runtime.getPlayers().forEach(pl -> pl.playSound(pl.getLocation(), Sound.ENTITY_WITHER_DEATH, 1f, 1f));
                        com.reedlewis.bridges.world.BridgeBuilder.dropAll(BridgesPlugin.get(), runtime, BridgesPlugin.get().data());
                        cancel();
                        p.closeInventory();
                        return;
                    }
                    runtime.getPlayers().forEach(pl -> pl.sendTitle(ChatColor.GOLD + "BRIDGES DROP: " + t, "", 0, 20, 0));
                    t--;
                }
            }.runTaskTimer(BridgesPlugin.get(), 0L, 20L);
        } else if (name.contains("Rerandomize Ores")) {
            p.sendMessage(ChatColor.GREEN + "Re-randomizing ores...");
            SkylandsTools.randomizeOres(runtime, BridgesPlugin.get());
            p.closeInventory();
        } else if (name.contains("Spawn Animals Now")) {
            p.sendMessage(ChatColor.GREEN + "Spawning animal bundles now...");
            SkylandsTools.spawnAnimalBundleNow(runtime);
            p.closeInventory();
        } else if (name.contains("End Test")) {
            p.sendMessage(ChatColor.YELLOW + "Ending test: teleporting you back to normal world.");
            SkylandsTools.stopAnimalSpawner();
            // teleport back to server default world spawn (overworld)
            World over = Bukkit.getWorlds().get(0);
            p.teleport(over.getSpawnLocation());
            p.setGameMode(GameMode.SURVIVAL);
            p.closeInventory();
        }
    }

    private static ItemStack named(Material m, String name) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(ChatColor.GRAY + "Click to run"));
        it.setItemMeta(meta);
        return it;
    }
}
