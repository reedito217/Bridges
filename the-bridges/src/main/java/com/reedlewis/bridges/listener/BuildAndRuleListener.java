package com.reedlewis.bridges.listener;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.game.GameManager;
import com.reedlewis.bridges.game.GameState;
import com.reedlewis.bridges.game.Team;
import com.reedlewis.bridges.game.TeamManager;
import com.reedlewis.bridges.util.DataStore;
import com.reedlewis.bridges.world.AnchorType;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;

public class BuildAndRuleListener implements Listener {

    private final BridgesPlugin plugin;
    private final GameManager game;
    private final DataStore data;
    private final TeamManager teams;

    public BuildAndRuleListener(BridgesPlugin plugin, GameManager game, DataStore data, TeamManager teams) {
        this.plugin=plugin; this.game=game; this.data=data; this.teams=teams;
    }

    @EventHandler public void onJoin(PlayerJoinEvent e) {
        // keep normal join — no auto-send to lobby (config says autoSendOnJoin: false)
    }

    @EventHandler public void onPlace(BlockPlaceEvent e) {
        if (!game.inMatchWorld(e.getBlock().getWorld())) return;

        // Ban enchanting table entirely
        if (e.getBlock().getType() == Material.ENCHANTING_TABLE) {
            e.setCancelled(true);
            e.getPlayer().sendMessage(ChatColor.RED + "Enchantment tables are disabled in The Bridges.");
            return;
        }

        // Before drop: can't build over the void (block below is air)
        if (game.state()== GameState.FREEZE || game.state()== GameState.PREP) {
            Block below = e.getBlock().getLocation().clone().add(0,-1,0).getBlock();
            if (below.getType() == Material.AIR) {
                e.setCancelled(true);
                e.getPlayer().sendMessage(ChatColor.RED + "You can't build into the void before the bridges drop.");
            }
        }
    }

    @EventHandler public void onInventoryOpen(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        if (!game.inMatchWorld(p.getWorld())) return;
        // If player tries to open a chest at mid before game starts: instant death
        if (game.state()==GameState.FREEZE || game.state()==GameState.PREP) {
            var center = data.getAnchor(null, AnchorType.CENTER);
            int r = plugin.getConfig().getInt("game.midNoEntryRadius", 12);
            if (center!=null && center.getWorld().equals(p.getWorld())) {
                if (p.getLocation().distanceSquared(center) <= r*r) {
                    p.getWorld().strikeLightningEffect(p.getLocation());
                    p.setHealth(0.0);
                    p.sendMessage(ChatColor.RED + "You opened mid too early!");
                }
            }
        }
    }

    @EventHandler public void onFriendlyFire(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        if (!(e.getDamager() instanceof Player dam)) return;
        if (!game.inMatchWorld(victim.getWorld())) return;
        Team tv = teams.getTeam(victim.getUniqueId());
        Team td = teams.getTeam(dam.getUniqueId());
        if (tv != null && tv == td) {
            e.setCancelled(true); // friendly fire off
        }
    }
}
