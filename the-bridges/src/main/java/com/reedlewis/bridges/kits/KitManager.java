package com.reedlewis.bridges.kits;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.game.GameManager;
import com.reedlewis.bridges.game.TeamManager;
import com.reedlewis.bridges.util.DataStore;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class KitManager {

    private final BridgesPlugin plugin;
    private final GameManager game;
    private final DataStore data;
    private final TeamManager teams;

    // player -> chosen kit
    private final Map<UUID, Kit> chosen = new ConcurrentHashMap<>();

    // cooldowns / generators
    // apple timers: map player -> current stored apples count (generated)
    private final Map<UUID, Integer> appleCount = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> arrowCount = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> tntCount = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> seismicCount = new ConcurrentHashMap<>();

    private BukkitTask regenTask;

    public KitManager(BridgesPlugin plugin, GameManager game, DataStore data, TeamManager teams) {
        this.plugin = plugin;
        this.game = game;
        this.data = data;
        this.teams = teams;
        startRegenTask();
    }

    public void setKit(Player p, Kit k) {
        chosen.put(p.getUniqueId(), k);
        // ensure initial counts
        if (k == Kit.APPLE) appleCount.put(p.getUniqueId(), 1); // start with 1 apple, server will clear inventory on match start though
        if (k == Kit.ARCHER) arrowCount.put(p.getUniqueId(), 0);
        if (k == Kit.BOMBER) tntCount.put(p.getUniqueId(), 0);
        if (k == Kit.DESTRUCTOR) seismicCount.put(p.getUniqueId(), 0);
    }

    public Kit getKit(UUID uuid) { return chosen.get(uuid); }

    private void startRegenTask() {
        // central regen scheduler: ticks once per second to manage timers
        regenTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // run tasks per second: count seconds and apply every N seconds rules
            // We implement simple counters by tracking internal counters and executing regeneration when appropriate
            // Simpler approach: every player iterate and increment local counters using System.currentTimeMillis or scheduled repeating counters
        }, 20L, 20L);
    }

    // Helper get/consume methods

    public int getAppleCount(UUID u) { return appleCount.getOrDefault(u, 0); }
    public void giveApple(UUID u) { appleCount.put(u, Math.min(16, getAppleCount(u) + 1)); }
    public boolean consumeApple(UUID u) {
        int c = getAppleCount(u);
        if (c <= 0) return false;
        appleCount.put(u, c - 1);
        return true;
    }

    public int getArrowCount(UUID u) { return arrowCount.getOrDefault(u, 0); }
    public void giveArrow(UUID u) { arrowCount.put(u, Math.min(3, getArrowCount(u) + 1)); }
    public boolean consumeArrow(UUID u) {
        int c = getArrowCount(u);
        if (c <= 0) return false;
        arrowCount.put(u, c - 1);
        return true;
    }

    public int getTntCount(UUID u) { return tntCount.getOrDefault(u, 0); }
    public void giveTnt(UUID u) { tntCount.put(u, Math.min(2, getTntCount(u) + 1)); }
    public boolean consumeTnt(UUID u) {
        int c = getTntCount(u);
        if (c <= 0) return false;
        tntCount.put(u, c - 1);
        return true;
    }

    public int getSeismicCount(UUID u) { return seismicCount.getOrDefault(u, 0); }
    public void giveSeismic(UUID u) { seismicCount.put(u, Math.min(2, getSeismicCount(u) + 1)); }
    public boolean consumeSeismic(UUID u) {
        int c = getSeismicCount(u);
        if (c <= 0) return false;
        seismicCount.put(u, c - 1);
        return true;
    }

    // tear down
    public void shutdown() {
        if (regenTask != null) regenTask.cancel();
    }
}
