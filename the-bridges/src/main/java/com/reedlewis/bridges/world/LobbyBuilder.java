package com.reedlewis.bridges.world;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.util.DataStore;
import org.bukkit.*;
import org.bukkit.entity.ArmorStand;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class LobbyBuilder {

    public static World ensureLobby(BridgesPlugin plugin, DataStore data) {
        // attempt to load or create lobby world named "lobby"
        World lobby = plugin.getServer().getWorld("lobby");
        if (lobby == null) {
            WorldCreator wc = new WorldCreator("lobby");
            wc.environment(World.Environment.NORMAL);
            lobby = plugin.getServer().createWorld(wc);
        }
        // create default lobby center if not present in data
        Location center = data.getLobbyOrDefault(lobby);
        populateKitSelectors(lobby, center);
        return lobby;
    }

    /**
     * Spawn armor-stand-based kit selectors in a ring around center.
     * This is intentionally simple: it spawns one selector per kit in a semi-circle facing the center.
     */
    public static void populateKitSelectors(World lobby, Location center) {
        if (lobby == null || center == null) return;

        String[] kitNames = new String[] {
                "Apple", "Beserker", "Brawler", "Archer", "Miner", "Bomber", "Destructor"
        };

        int n = kitNames.length;
        double radius = 6.5;
        for (int i = 0; i < n; i++) {
            double angle = Math.toRadians(180 + (i * (180.0 / (n - 1)))); // semi circle
            double x = center.getX() + Math.cos(angle) * radius;
            double z = center.getZ() + Math.sin(angle) * radius;
            double y = center.getY();

            // avoid spawning duplicates: check for armor stand with this custom name nearby
            boolean exists = lobby.getNearbyEntities(new Location(lobby, x, y, z), 1.0, 1.0).stream()
                    .filter(e -> e instanceof ArmorStand)
                    .anyMatch(e -> kitNames[i].equals(e.getCustomName()));
            if (exists) continue;

            ArmorStand stand = (ArmorStand) lobby.spawn(new Location(lobby, x, y, z), ArmorStand.class, s -> {
                s.setCustomName(kitNames[i]);
                s.setCustomNameVisible(true);
                s.setGravity(false);
                s.setInvulnerable(true);
                s.setVisible(false);
                s.setMarker(false);
                s.setArms(true);
            });

            // give the stand a named item that players can click
            ItemStack display = new ItemStack(Material.BOOK);
            ItemMeta meta = display.getItemMeta();
            meta.setDisplayName(ChatColor.GREEN + kitNames[i] + " Kit");
            display.setItemMeta(meta);
            stand.getEquipment().setItemInMainHand(display);
        }
    }
}
