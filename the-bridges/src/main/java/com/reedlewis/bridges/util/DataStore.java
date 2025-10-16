package com.reedlewis.bridges.util;

import com.reedlewis.bridges.game.Team;
import com.reedlewis.bridges.world.AnchorType;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Minimal in-memory store for Bridges.
 * (We can add disk persistence later; for now this unblocks compile/run.)
 */
public class DataStore {

    // Team spawns (set automatically for Skylands by MapManager)
    private final Map<Team, Location> teamSpawns = new EnumMap<>(Team.class);

    // Lobby center
    private Location lobbyCenter;

    // Arbitrary anchors per team (e.g., bridge markers if you save them via command)
    private final Map<String, Location> anchors = new HashMap<>();

    public DataStore() {}

    /* -------------------- Lobby -------------------- */

    /** Save lobby center. */
    public void saveLobby(Location loc) {
        if (loc == null) return;
        this.lobbyCenter = loc.clone();
    }

    /** Is the given world the lobby world? */
    public boolean isInLobby(World world) {
        return lobbyCenter != null
                && lobbyCenter.getWorld() != null
                && Objects.equals(lobbyCenter.getWorld().getName(), world.getName());
    }

    /**
     * Return lobby if set; otherwise return a sensible default in the given world's spawn.
     */
    public Location getLobbyOrDefault(World fallbackWorld) {
        if (lobbyCenter != null && lobbyCenter.getWorld() != null) {
            return lobbyCenter.clone();
        }
        if (fallbackWorld == null) return null;
        Location spawn = fallbackWorld.getSpawnLocation().clone().add(0.5, 0, 0.5);
        return spawn;
    }

    /* -------------------- Team spawns -------------------- */

    /** Alias kept for older command code paths. */
    public void saveTeamSpawn(Team team, Location loc) { setTeamSpawn(team, loc); }

    /** Programmatic setter used by MapManager (hard-coded Skylands spawns). */
    public void setTeamSpawn(Team team, Location loc) {
        if (team == null || loc == null) return;
        teamSpawns.put(team, loc.clone());
    }

    public Location getTeamSpawn(Team team) {
        Location l = teamSpawns.get(team);
        return l == null ? null : l.clone();
    }

    /* -------------------- Anchors -------------------- */

    private static String key(Team team, AnchorType type) {
        String t = (team == null) ? "NONE" : team.name();
        String a = (type == null) ? "NONE" : type.name();
        return t + ":" + a;
    }

    public void saveAnchor(Team team, AnchorType type, Location loc) {
        if (loc == null) return;
        anchors.put(key(team, type), loc.clone());
    }

    public Location getAnchor(Team team, AnchorType type) {
        Location l = anchors.get(key(team, type));
        return l == null ? null : l.clone();
    }
}
