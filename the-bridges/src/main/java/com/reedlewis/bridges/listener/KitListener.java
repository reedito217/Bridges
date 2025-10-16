package com.reedlewis.bridges.listener;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.game.GameManager;
import com.reedlewis.bridges.game.TeamManager;
import com.reedlewis.bridges.kits.Kit;
import com.reedlewis.bridges.kits.KitManager;
import com.reedlewis.bridges.util.DataStore;
import com.reedlewis.bridges.ui.TesterUI;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.UUID;

public class KitListener implements Listener {

    private final BridgesPlugin plugin;
    private final KitManager kits;
    private final GameManager game;
    private final DataStore data;
    private final TeamManager teams;

    public KitListener(BridgesPlugin plugin, KitManager kits, GameManager game, DataStore data, TeamManager teams) {
        this.plugin = plugin;
        this.kits = kits;
        this.game = game;
        this.data = data;
        this.teams = teams;
    }

    // Right click / left click handling for special kit items
    @EventHandler
    public void onInteract(PlayerInteractEvent ev) {
        Player p = ev.getPlayer();
        UUID id = p.getUniqueId();
        ItemStack item = ev.getItem();
        if (item == null) return;

        // Compass -> open tester GUI (right click) if world is a Skylands runtime
        if (item.getType() == Material.COMPASS && (ev.getAction()==Action.RIGHT_CLICK_AIR || ev.getAction()==Action.RIGHT_CLICK_BLOCK)) {
            World w = p.getWorld();
            // check that this world is a runtime Skylands: we check that it has the chest at 0,69,0 or name contains "skylands" or as you set up
            // Simpler: allow if world contains a block at 0,69,0 that isn't air
            Location centerCheck = new Location(w, 0, 69, 0);
            if (!w.getName().toLowerCase().contains("sky") && centerCheck.getBlock().getType() == Material.AIR) {
                p.sendMessage(ChatColor.YELLOW + "Tester GUI only available while in Skylands runtime world.");
                return;
            }
            ev.setCancelled(true);
            TesterUI.openFor(p, w);
            return;
        }

        // APPLE - left click while holding APPLE => throw
        if ((ev.getAction()==Action.LEFT_CLICK_AIR || ev.getAction()==Action.LEFT_CLICK_BLOCK) && item.getType() == Material.APPLE) {
            Kit k = kits.getKit(id);
            if (k == Kit.APPLE) {
                ev.setCancelled(true);
                if (!kits.consumeApple(id)) {
                    p.sendMessage(ChatColor.GRAY + "No apples available.");
                    return;
                }
                Snowball snow = p.launchProjectile(Snowball.class);
                snow.setVelocity(p.getLocation().getDirection().multiply(1.2));
                snow.setCustomName("bridges.apple.throw");
                p.getWorld().playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.5f, 1.0f);
            }
        }

        // BOMBER - left click with TNT to throw
        if ((ev.getAction()==Action.LEFT_CLICK_AIR || ev.getAction()==Action.LEFT_CLICK_BLOCK) && item.getType() == Material.TNT) {
            Kit k = kits.getKit(id);
            if (k == Kit.BOMBER) {
                ev.setCancelled(true);
                if (!kits.consumeTnt(id)) {
                    p.sendMessage(ChatColor.GRAY + "No TNT available.");
                    return;
                }
                TNTPrimed tnt = p.getWorld().spawn(p.getEyeLocation().add(p.getLocation().getDirection().multiply(1.0)), TNTPrimed.class);
                tnt.setVelocity(p.getLocation().getDirection().multiply(0.6).add(new Vector(0, 0.2, 0)));
            }
        }

        // MINER radar: right-click with pickaxe
        if ((ev.getAction()==Action.RIGHT_CLICK_AIR || ev.getAction()==Action.RIGHT_CLICK_BLOCK) && item.getType().name().toLowerCase().contains("pickaxe")) {
            Kit k = kits.getKit(id);
            if (k == Kit.MINER) {
                ev.setCancelled(true);
                int range = 12;
                boolean found = false;
                for (int dx = -range; dx <= range && !found; dx++) {
                    for (int dy = -4; dy <= 4 && !found; dy++) {
                        for (int dz = -range; dz <= range && !found; dz++) {
                            Location check = p.getLocation().clone().add(dx, dy, dz);
                            Material m = check.getBlock().getType();
                            if (m == Material.COAL_ORE || m == Material.IRON_ORE || m == Material.GOLD_ORE || m == Material.DIAMOND_ORE) {
                                found = true;
                            }
                        }
                    }
                }
                if (found) {
                    p.sendMessage(ChatColor.GREEN + "Ore detected nearby!");
                    p.getWorld().playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.7f, 1.0f);
                } else {
                    p.sendMessage(ChatColor.RED + "No ore found in range.");
                    p.getWorld().playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.8f);
                }
            }
        }
    }

    // apple projectile hit handling
    @EventHandler
    public void onProjectileHit(ProjectileHitEvent ev) {
        Projectile proj = ev.getEntity();
        if (!(proj instanceof Snowball)) return;
        if (!"bridges.apple.throw".equals(proj.getCustomName())) return;
        if (ev.getHitEntity() instanceof Player) {
            Player victim = (Player) ev.getHitEntity();
            if (proj.getShooter() instanceof Player) {
                Player shooter = (Player) proj.getShooter();
                victim.damage(4.0, shooter); // 4 hp (2 hearts)
                victim.getWorld().playSound(victim.getLocation(), Sound.ENTITY_PLAYER_HURT, 0.6f, 1.0f);
            }
        }
    }
}
