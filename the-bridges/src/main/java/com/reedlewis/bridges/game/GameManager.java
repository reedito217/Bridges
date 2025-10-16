package com.reedlewis.bridges.game;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.ui.SidebarManager;
import com.reedlewis.bridges.util.DataStore;
import com.reedlewis.bridges.world.MapManager;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.stream.Collectors;

public class GameManager {

    private final BridgesPlugin plugin;
    private final TeamManager teams;
    private final SidebarManager sidebar;
    private final MapManager maps;
    private final DataStore data;

    private GameState state = GameState.IDLE;
    private World matchWorld;
    private final Set<UUID> alive = new HashSet<>();
    private int secondsLeft = 0;

    // scoreboard timer display helper
    private BukkitRunnable timerTask;

    public GameManager(BridgesPlugin plugin, TeamManager teams, SidebarManager sidebar, MapManager maps, DataStore data) {
        this.plugin = plugin; this.teams = teams; this.sidebar=sidebar; this.maps=maps; this.data=data;
    }

    public GameState state() { return state; }
    public World matchWorld() { return matchWorld; }
    public boolean inMatchWorld(World w) { return matchWorld!=null && matchWorld.equals(w); }
    public boolean isAlive(UUID u) { return alive.contains(u); }

    public void startMatch(CommandSender sender) {
        if (state != GameState.IDLE && state != GameState.LOBBY && state != GameState.ENDED) {
            sender.sendMessage(ChatColor.RED + "Game already running.");
            return;
        }

        // Load / clone Skylands template into a fresh runtime world
        matchWorld = maps.prepareRuntimeWorldAndClearBridges();
        if (matchWorld == null) { sender.sendMessage(ChatColor.RED + "Could not load Skylands template."); return; }

        // Collect online players with teams; if no team, auto-assign round-robin
        List<Player> players = Bukkit.getOnlinePlayers().stream().collect(Collectors.toList());
        if (players.size() < 2) {
            sender.sendMessage(ChatColor.RED + "Need at least 2 players online to start.");
            return;
        }
        autoAssignTeams(players);

        // Teleport to team spawns - ensure spawn coordinates are present in data
        for (Player p : players) {
            Team t = teams.getTeam(p.getUniqueId());
            Location spawn = data.getTeamSpawn(t);
            if (spawn == null || spawn.getWorld()==null || !spawn.getWorld().getName().equals(matchWorld.getName())) {
                p.sendMessage(ChatColor.RED + "Missing spawn for team " + (t==null?"?":t.id) + ". Use /bridges setspawn first (in Skylands world).");
                return;
            }
        }
        alive.clear();
        for (Player p : players) {
            alive.add(p.getUniqueId());
            p.getInventory().clear();
            p.setGameMode(GameMode.SURVIVAL);
            p.teleport(data.getTeamSpawn(teams.getTeam(p.getUniqueId())));
            p.sendTitle(ChatColor.GOLD + plugin.getConfig().getString("titles.onMapLoad","THE BRIDGES"), "", 10, 40, 10);
            // NOTE: diamond markers are expected to be handled by prepareRuntimeWorldAndClearBridges()
        }

        sidebar.start(matchWorld, teams, alive);
        setState(GameState.FREEZE);

        // Freeze timer
        secondsLeft = plugin.getConfig().getInt("game.freezeSeconds", 10);
        startCountdown("Freeze", secondsLeft, () -> {
            // when freeze ends, go to PREP
            setState(GameState.PREP);
            secondsLeft = plugin.getConfig().getInt("game.prepSeconds", 600);
            // run prep countdown
            startPrep();
        });
    }

    private void startPrep() {
        startCountdown("BRIDGES DROP", secondsLeft, () -> {
            // when prep done: drop bridges
            setState(GameState.DROP);
            Bukkit.getOnlinePlayers().forEach(p -> p.playSound(p, Sound.ENTITY_WITHER_DEATH, 1f, 1f));
            com.reedlewis.bridges.world.BridgeBuilder.dropAll(plugin, matchWorld, data); // animated placement
            // After small buffer, start battle
            new BukkitRunnable() {
                @Override public void run() {
                    setState(GameState.BATTLE);
                }
            }.runTaskLater(plugin, 20L * 10); // small buffer
        });
    }

    private void startCountdown(String label, int seconds, Runnable onComplete) {
        if (timerTask != null) timerTask.cancel();

        secondsLeft = seconds;
        timerTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (secondsLeft <= 0) {
                    sidebar.setTimer(label, 0);
                    this.cancel();
                    onComplete.run();
                    return;
                }
                sidebar.setTimer(label, secondsLeft);
                secondsLeft--;
            }
        };
        timerTask.runTaskTimer(plugin, 0L, 20L);
    }

    public void markDead(Player p) {
        alive.remove(p.getUniqueId());
        sidebar.updateCounts(teams, alive);
        checkWin();
    }

    private void checkWin() {
        Map<Team, Integer> cnt = teams.counts(alive);
        long teamsAlive = cnt.values().stream().filter(v -> v>0).count();
        if (teamsAlive <= 1 && state != GameState.ENDED && state != GameState.IDLE) {
            Team winner = null;
            for (var e : cnt.entrySet()) if (e.getValue() > 0) winner = e.getKey();
            announceWin(winner);
        }
    }

    private void announceWin(Team winner) {
        setState(GameState.ENDED);
        String fmt = plugin.getConfig().getString("titles.onWinFormat", "%player% has won!");
        String name = winner==null ? "Nobody" : winner.color + winner.id.toUpperCase();
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendTitle(ChatColor.GOLD + name + ChatColor.RESET + " wins!", "", 10, 60, 10);
            for (int i=0; i<4; i++) {
                var fw = matchWorld.spawn(p.getLocation().clone().add(0,2,0), org.bukkit.entity.Firework.class);
                var meta = fw.getFireworkMeta();
                meta.addEffect(org.bukkit.FireworkEffect.builder()
                        .with(org.bukkit.FireworkEffect.Type.BALL_LARGE)
                        .withColor(org.bukkit.Color.fromRGB(255, 200, 40))
                        .flicker(true).trail(true).build());
                meta.setPower(1);
                fw.setFireworkMeta(meta);
            }
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            World lobby = com.reedlewis.bridges.world.LobbyBuilder.ensureLobby(plugin, data);
            Location center = data.getLobbyOrDefault(lobby);
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.getInventory().clear();
                p.teleport(center);
                p.setGameMode(GameMode.SURVIVAL);
            }
            if (matchWorld != null) {
                Bukkit.unloadWorld(matchWorld, false);
                matchWorld = null;
            }
            alive.clear();
            setState(GameState.IDLE);
            sidebar.clearAll();
        }, 20 * 10);
    }

    public void stopMatch(boolean toLobby) {
        if (state == GameState.IDLE) return;
        setState(GameState.IDLE);
        sidebar.clearAll();
        if (toLobby) {
            World lobby = com.reedlewis.bridges.world.LobbyBuilder.ensureLobby(plugin, data);
            Location center = data.getLobbyOrDefault(lobby);
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.getInventory().clear();
                p.teleport(center);
                p.setGameMode(GameMode.SURVIVAL);
            }
        }
        if (matchWorld != null) {
            Bukkit.unloadWorld(matchWorld, false);
            matchWorld = null;
        }
        alive.clear();
    }

    private void autoAssignTeams(List<Player> players) {
        List<Team> order = Arrays.asList(Team.RED, Team.GREEN, Team.BLUE, Team.YELLOW);
        int i=0;
        for (Player p : players) {
            if (teams.getTeam(p.getUniqueId())==null) {
                teams.setTeam(p.getUniqueId(), order.get(i % order.size()));
                i++;
            }
        }
    }

    public void setState(GameState s) { this.state = s; sidebar.setPhase(s); }
}
