package com.reedlewis.bridges.game;

import java.util.*;

public class TeamManager {
    private final Map<UUID, Team> teamOf = new HashMap<>();

    public void setTeam(UUID uuid, Team team) { teamOf.put(uuid, team); }
    public Team getTeam(UUID uuid) { return teamOf.get(uuid); }
    public void clear() { teamOf.clear(); }

    public Map<Team, Integer> counts(Collection<UUID> players) {
        EnumMap<Team, Integer> map = new EnumMap<>(Team.class);
        for (var t : Team.values()) map.put(t, 0);
        for (var id : players) {
            Team t = teamOf.get(id);
            if (t!=null) map.put(t, map.get(t)+1);
        }
        return map;
    }
}
