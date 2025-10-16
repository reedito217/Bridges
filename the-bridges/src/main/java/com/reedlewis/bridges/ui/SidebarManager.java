package com.reedlewis.bridges.ui;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.game.GameState;
import com.reedlewis.bridges.game.Team;
import com.reedlewis.bridges.game.TeamManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

import java.util.*;

public class SidebarManager {

    private final BridgesPlugin plugin;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private Objective objective;
    private World world;
    private String title;

    public SidebarManager(BridgesPlugin plugin) { this.plugin=plugin; }

    public void start(World world, TeamManager teams, Set<UUID> alive) {
        this.world = world;
        this.title = ChatColor.GOLD + plugin.getConfig().getString("scoreboardTitle", "THE BRIDGES");
        for (Player p : Bukkit.getOnlinePlayers()) {
            var sb = Bukkit.getScoreboardManager().getNewScoreboard();
            boards.put(p.getUniqueId(), sb);
            objective = sb.registerNewObjective("bridges", Criteria.DUMMY, title);
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            p.setScoreboard(sb);
        }
        setPhase(GameState.FREEZE);
        setTimer("Freeze", 0);
        updateCounts(teams, alive);
    }

    public void setPhase(GameState s) {
        for (Scoreboard sb : boards.values()) {
            var t = sb.getTeam("phase");
            if (t == null) { t = sb.registerNewTeam("phase"); }
            t.setPrefix(ChatColor.YELLOW + "Phase: " + ChatColor.WHITE + s.name());
            setLine(sb, 6, t.getPrefix());
        }
    }

    public void setTimer(String label, int secondsLeft) {
        String mins = String.format("%d:%02d", secondsLeft/60, secondsLeft%60);
        for (Scoreboard sb : boards.values()) {
            setLine(sb, 5, ChatColor.YELLOW + label + ChatColor.WHITE + " " + mins);
        }
    }

    public void updateCounts(TeamManager teams, Set<UUID> alive) {
        Map<Team, Integer> counts = teams.counts(alive);
        for (Scoreboard sb : boards.values()) {
            setLine(sb, 4, ChatColor.RED + "Red: " + counts.get(Team.RED));
            setLine(sb, 3, ChatColor.GREEN + "Green: " + counts.get(Team.GREEN));
            setLine(sb, 2, ChatColor.BLUE + "Blue: " + counts.get(Team.BLUE));
            setLine(sb, 1, ChatColor.YELLOW + "Yellow: " + counts.get(Team.YELLOW));
        }
    }

    private void setLine(Scoreboard sb, int line, String text) {
        if (objective == null) return;
        String entry = ChatColor.values()[line].toString();
        org.bukkit.scoreboard.Team team = sb.getTeam("l"+line);
        if (team == null) team = sb.registerNewTeam("l"+line);
        if (!sb.getEntries().contains(entry)) sb.registerNewObjective("tmp"+line, Criteria.DUMMY, "tmp").unregister();
        team.addEntry(entry);
        team.setPrefix(text.length() > 32 ? text.substring(0, 32) : text);
        objective.getScore(entry).setScore(line);
    }

    public void clearAll() {
        for (Player p : Bukkit.getOnlinePlayers()) p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        boards.clear();
        objective = null;
    }
}
