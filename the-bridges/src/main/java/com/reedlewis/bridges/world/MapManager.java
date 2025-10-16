package com.reedlewis.bridges.world;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.game.Team;
import com.reedlewis.bridges.util.FileUtil;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;

import java.io.File;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

public class MapManager {

    private final BridgesPlugin plugin;

    public MapManager(BridgesPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Clones the Skylands template into a fresh runtime world and clears any prebuilt bridges.
     */
    public World prepareRuntimeWorldAndClearBridges() {
        String folder = plugin.getConfig().getString(
                "map.templateFolder", "plugins/TheBridges/maps/Skylands");
        File src = new File(folder);
        if (!src.exists() || !new File(src, "level.dat").exists()) {
            plugin.getLogger().severe("Skylands template missing: " + src.getPath());
            return null;
        }

        String worldName = "bridges_runtime_" + System.currentTimeMillis();
        World world = cloneWorld(src, worldName);
        if (world == null) return null;

        // Defensive sweep: remove any wood in the lanes (in case template had bridges).
        BridgeBuilder.clearBridgeLanes(world);
        return world;
    }

    /** Minimal folder copy + create World from that folder. */
    private World cloneWorld(File templateFolder, String newName) {
        try {
            File dest = new File(Bukkit.getWorldContainer(), newName);
            FileUtil.copyFolder(templateFolder.toPath(), dest.toPath());

            WorldCreator wc = new WorldCreator(newName)
                    .environment(World.Environment.NORMAL)
                    .type(WorldType.NORMAL)
                    .generateStructures(false);
            return Bukkit.createWorld(wc);
        } catch (Exception ex) {
            plugin.getLogger().severe("Failed to clone world: " + ex.getMessage());
            ex.printStackTrace();
            return null;
        }
    }

    /** For our build, every runtime world created here is treated as Skylands. */
    public boolean isSkylands(World w) {
        return w != null;
    }

    /** Hard-coded Skylands team spawns (your coordinates, with yaw/pitch). */
    public Map<Team, Location> getSkylandsSpawns(World w) {
        Map<Team, Location> map = new EnumMap<>(Team.class);
        map.put(Team.RED,    new Location(w,   46, 69, -50,   90f,   0f));
        map.put(Team.GREEN,  new Location(w,   50, 69,  47, -180f,   0f));
        map.put(Team.BLUE,   new Location(w,  -50, 69, -47,    0f,   0f));
        map.put(Team.YELLOW, new Location(w,  -46, 69,  50,  -90f,   0f));
        return map;
    }

    /** Center of the loot island (used for connectors & tester teleport). */
    public Location getCenter(World w) {
        int y = plugin.getConfig().getInt("map.centerY", 69);
        return new Location(w, 0.5, y, 0.5);
    }

    /** Randomize ores on the islands (coal/iron/gold/diamond only). */
    public void randomizeOres(World w) {
        // approximate island centers (adjust if needed)
        int[][] centers = {
                {  90, -90},   // RED (jungle)
                {  90,  90},   // GREEN (desert)
                { -90, -90},   // BLUE (snow)
                { -90,  90}    // YELLOW (mushroom)
        };
        Random r = new Random();
        for (int[] c : centers) {
            replaceStoneWithOres(w, c[0], c[1], 36, 36, r);
        }
    }

    private void replaceStoneWithOres(World w, int cx, int cz, int rx, int rz, Random r) {
        int baseY = 45;     // ore band start
        int height = 25;    // up to ~70
        for (int x = cx - rx; x <= cx + rx; x++) {
            for (int z = cz - rz; z <= cz + rz; z++) {
                for (int y = baseY; y <= baseY + height; y++) {
                    Block b = w.getBlockAt(x, y, z);
                    Material type = b.getType();
                    if (type == Material.STONE || type == Material.DEEPSLATE) {
                        int roll = r.nextInt(1000);
                        if (roll < 8)            b.setType(Material.DIAMOND_ORE);
                        else if (roll < 45)      b.setType(Material.GOLD_ORE);
                        else if (roll < 250)     b.setType(Material.IRON_ORE);
                        else if (roll < 520)     b.setType(Material.COAL_ORE);
                        // else: leave stone
                    }
                }
            }
        }
    }

    /** Quick test spawner: drops a small batch of passive mobs on each island. */
    public void spawnAnimalsNow(World w, int perIsland) {
        Location[] pads = new Location[] {
                new Location(w,  92.5, 72, -92.5),
                new Location(w,  92.5, 72,  92.5),
                new Location(w, -92.5, 72, -92.5),
                new Location(w, -92.5, 72,  92.5)
        };
        EntityType[] table = { EntityType.COW, EntityType.SHEEP, EntityType.CHICKEN, EntityType.PIG };
        Random r = new Random();
        for (Location pad : pads) {
            for (int i = 0; i < perIsland; i++) {
                w.spawnEntity(pad, table[r.nextInt(table.length)]);
            }
        }
    }
}
