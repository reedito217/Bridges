package com.reedlewis.bridges.listener;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.game.GameManager;
import com.reedlewis.bridges.game.TeamManager;
import com.reedlewis.bridges.util.DataStore;
import com.reedlewis.bridges.game.Team;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.Bukkit;

public class DeathAndWinListener implements Listener {

    private final BridgesPlugin plugin;
    private final GameManager game;
    private final TeamManager teams;
    private final DataStore data;

    public DeathAndWinListener(BridgesPlugin plugin, GameManager game, TeamManager teams, DataStore data) {
        this.plugin = plugin;
        this.game = game;
        this.teams = teams;
        this.data = data;
    }

    @EventHandler
    public void onDamage(EntityDamageEvent ev) {
        if (!(ev.getEntity() instanceof Player)) return;
        Player p = (Player) ev.getEntity();
        if (p.getWorld().getName().equalsIgnoreCase("lobby")) {
            if (p.getLocation().getY() <= -24) {
                ev.setCancelled(true);
                World lobby = p.getServer().getWorld("lobby");
                Location center = data.getLobbyOrDefault(lobby);
                p.teleport(center);
                p.setFallDistance(0);
            }
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent ev) {
        Player p = ev.getEntity();
        if (game.inMatchWorld(p.getWorld())) {
            if (game.state() == com.reedlewis.bridges.game.GameState.PREP || game.state() == com.reedlewis.bridges.game.GameState.FREEZE) {
                Team t = teams.getTeam(p.getUniqueId());
                Location spawn = data.getTeamSpawn(t);
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    p.spigot().respawn();
                    p.teleport(spawn);
                    p.setGameMode(GameMode.SURVIVAL);
                }, 2L);
            } else {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    p.spigot().respawn();
                    p.setGameMode(GameMode.SPECTATOR);
                    World w = plugin.getServer().getWorld(p.getWorld().getName());
                    if (w != null) p.teleport(new Location(w, 0, 90, 0));
                }, 2L);
            }
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent ev) {
        Player p = ev.getPlayer();
        if (p.getWorld().getName().equalsIgnoreCase("lobby")) {
            if (ev.getRespawnLocation().getY() <= -24) {
                World lobby = p.getServer().getWorld("lobby");
                Location center = data.getLobbyOrDefault(lobby);
                ev.setRespawnLocation(center);
            }
        }
    }
}
