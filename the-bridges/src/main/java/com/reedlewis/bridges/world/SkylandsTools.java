package com.reedlewis.bridges.world;

import com.reedlewis.bridges.BridgesPlugin;
import org.bukkit.*;
import org.bukkit.entity.EntityType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class SkylandsTools {

    // team spawn coordinates you provided (fixed)
    private static final Location RED_SPAWN = new Location(null, 46, 69, -50, 90f, 0f);
    private static final Location GREEN_SPAWN = new Location(null, 50, 69, 47, -180f, 0f);
    private static final Location BLUE_SPAWN = new Location(null, -50, 69, -47, 0f, 0f);
    private static final Location YELLOW_SPAWN = new Location(null, -46, 69, 50, -90f, 0f);
    private static final List<Location> TEAM_SPAWNS = Arrays.asList(RED_SPAWN, GREEN_SPAWN, BLUE_SPAWN, YELLOW_SPAWN);

    // animal spawn task handle
    private static BukkitRunnable animalTask = null;

    // per-world ore caps so the world never becomes all-ore
    private static final int MAX_COAL = 160;    // example defaults - tune later
    private static final int MAX_IRON = 60;
    private static final int MAX_GOLD = 18;
    private static final int MAX_DIAMOND = 8;

    /**
     * Remove diamond marker blocks near each island anchors.
     * Looks for diamond blocks at Y=69 within +/-6 horizontally around expected anchor locations.
     */
    public static void clearBridgeMarkers(World w) {
        if (w == null) return;
        int radius = 6;
        int markerY = 69;
        for (Location base : TEAM_SPAWNS) {
            int cx = base.getBlockX();
            int cz = base.getBlockZ();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int x = cx + dx;
                    int z = cz + dz;
                    Location check = new Location(w, x, markerY, z);
                    if (check.getBlock().getType() == Material.DIAMOND_BLOCK) {
                        check.getBlock().setType(Material.AIR);
                    }
                }
            }
        }
    }

    /**
     * Better-behaved ore randomizer:
     * - drastically lower base probabilities compared to the first run
     * - global caps to prevent over-generation
     * - small veins only
     *
     * This scans a bounding region centered at 0, and replaces STONE blocks below y=69 with ores.
     * If your map is larger/smaller, adjust `bound`.
     */
    public static void randomizeOres(World w, BridgesPlugin plugin) {
        if (w == null) return;
        final Random rnd = new Random();

        final int bound = plugin.getConfig().getInt("map.oreScanBound", 120); // -bound..bound
        final int maxY = plugin.getConfig().getInt("map.oreMaxY", 68);

        int coalCount = 0, ironCount = 0, goldCount = 0, diamondCount = 0;

        // We'll iterate but bail early when caps reached
        for (int x = -bound; x <= bound; x++) {
            for (int z = -bound; z <= bound; z++) {
                for (int y = 2; y <= maxY; y++) {
                    if (coalCount >= MAX_COAL && ironCount >= MAX_IRON && goldCount >= MAX_GOLD && diamondCount >= MAX_DIAMOND) {
                        // all caps reached
                        return;
                    }
                    Location loc = new Location(w, x, y, z);
                    if (loc.getBlock().getType() != Material.STONE) continue;

                    double r = rnd.nextDouble() * 100.0;

                    // probabilities tuned so ores are rare
                    if (r < 0.18 && diamondCount < MAX_DIAMOND) { // 0.18%
                        loc.getBlock().setType(Material.DIAMOND_ORE);
                        diamondCount++;
                        maybeVein(w, loc, Material.DIAMOND_ORE, rnd, 1);
                    } else if (r < 0.6 && goldCount < MAX_GOLD) { // 0.42%
                        loc.getBlock().setType(Material.GOLD_ORE);
                        goldCount++;
                        maybeVein(w, loc, Material.GOLD_ORE, rnd, 1);
                    } else if (r < 3.0 && ironCount < MAX_IRON) { // 2.4%
                        loc.getBlock().setType(Material.IRON_ORE);
                        ironCount++;
                        maybeVein(w, loc, Material.IRON_ORE, rnd, 1);
                    } else if (r < 10.0 && coalCount < MAX_COAL) { // 7%
                        loc.getBlock().setType(Material.COAL_ORE);
                        coalCount++;
                        maybeVein(w, loc, Material.COAL_ORE, rnd, 2);
                    } // else leave stone
                }
            }
        }
    }

    private static void maybeVein(World w, Location base, Material ore, Random rnd, int extra) {
        for (int i = 0; i < extra; i++) {
            if (rnd.nextDouble() < 0.45) {
                int dx = rnd.nextInt(3) - 1;
                int dy = rnd.nextInt(3) - 1;
                int dz = rnd.nextInt(3) - 1;
                Location loc2 = base.clone().add(dx, dy, dz);
                if (loc2.getBlock().getType() == Material.STONE) {
                    loc2.getBlock().setType(ore);
                }
            }
        }
    }

    /**
     * Spawns exactly 3 animals at each team spawn coordinates every 60s (cap 9 across map).
     * The animals are chosen randomly from cow/sheep/pig/chicken.
     */
    public static void startAnimalSpawner(World w, BridgesPlugin plugin) {
        if (w == null) return;
        stopAnimalSpawner();

        animalTask = new BukkitRunnable() {
            private final Random rnd = new Random();

            @Override
            public void run() {
                // count existing relevant passive animals
                long count = w.getEntities().stream().filter(e ->
                        e.getType() == EntityType.COW ||
                                e.getType() == EntityType.SHEEP ||
                                e.getType() == EntityType.PIG ||
                                e.getType() == EntityType.CHICKEN
                ).count();
                if (count >= 9) return; // cap

                // spawn exactly 3 animals PER island (but ensure total cap)
                for (Location anchorTemplate : TEAM_SPAWNS) {
                    if (count >= 9) break;
                    Location anchor = anchorTemplate.clone();
                    anchor.setWorld(w);
                    // spawn 3 at exact anchor (spread slightly so they don't overlap)
                    for (int i = 0; i < 3 && count < 9; i++) {
                        double ox = (i - 1) * 0.6; // -0.6, 0, +0.6
                        Location spawn = anchor.clone().add(ox, 1, 0);
                        EntityType type = randomAnimal(rnd);
                        w.spawnEntity(spawn, type);
                        count++;
                    }
                }
            }
        };

        animalTask.runTaskTimer(plugin, 0L, 20L * 60); // every 60s, immediate first run
    }

    private static EntityType randomAnimal(Random rnd) {
        int n = rnd.nextInt(4);
        switch (n) {
            case 0: return EntityType.COW;
            case 1: return EntityType.SHEEP;
            case 2: return EntityType.PIG;
            default: return EntityType.CHICKEN;
        }
    }

    public static void spawnAnimalBundleNow(World w) {
        if (w == null) return;
        int count = (int) w.getEntities().stream().filter(e ->
                e.getType() == EntityType.COW ||
                        e.getType() == EntityType.SHEEP ||
                        e.getType() == EntityType.PIG ||
                        e.getType() == EntityType.CHICKEN
        ).count();
        if (count >= 9) return;
        Random rnd = new Random();
        for (Location anchorTemplate : TEAM_SPAWNS) {
            if (count >= 9) break;
            Location anchor = anchorTemplate.clone();
            anchor.setWorld(w);
            for (int i = 0; i < 3 && count < 9; i++) {
                double ox = (i - 1) * 0.6;
                Location spawn = anchor.clone().add(ox, 1, 0);
                w.spawnEntity(spawn, randomAnimal(rnd));
                count++;
            }
        }
    }

    public static void stopAnimalSpawner() {
        if (animalTask != null) {
            animalTask.cancel();
            animalTask = null;
        }
    }
}
