package com.reedlewis.bridges.listener;

import com.reedlewis.bridges.game.Team;
import com.reedlewis.bridges.game.TeamManager;
import com.reedlewis.bridges.util.DataStore;
import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;

public class TeamAndKitSelectListener implements Listener {

    private final TeamManager teams;
    private final DataStore data;

    public TeamAndKitSelectListener(TeamManager teams, DataStore data) {
        this.teams = teams; this.data = data;
    }

    @EventHandler
    public void onInteract(PlayerInteractAtEntityEvent e) {
        Player p = e.getPlayer();
        var ent = e.getRightClicked();

        if (ent instanceof Sheep sheep) {
            // Team sheep (by color)
            DyeColor c = sheep.getColor();
            Team t = switch (c) {
                case RED -> Team.RED; case BLUE -> Team.BLUE; case GREEN -> Team.GREEN; case YELLOW -> Team.YELLOW;
                default -> null;
            };
            if (t != null && data.isInLobby(ent.getWorld())) {
                teams.setTeam(p.getUniqueId(), t);
                p.sendMessage(ChatColor.YELLOW + "You've joined " + ChatColor.BOLD + t.color + t.id.toUpperCase() + " TEAM");
                e.setCancelled(true);
            }
            return;
        }
        if (ent instanceof ArmorStand stand) {
            if (data.isInLobby(ent.getWorld()) && !stand.isSmall() && stand.getEquipment()!=null) {
                // Kit selection by item in hand of stand (very simple placeholder)
                String kit = stand.getCustomName();
                if (kit != null) {
                    p.sendMessage(ChatColor.YELLOW + "You've chosen " + ChatColor.GREEN + "" + ChatColor.BOLD + kit + " KIT");
                    e.setCancelled(true);
                }
            }
        }
    }
}
