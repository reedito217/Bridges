package com.reedlewis.bridges.commands;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.ui.TesterUI;
import com.reedlewis.bridges.world.MapManager;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class SkylandsForceStartCommand implements CommandExecutor {

    private final BridgesPlugin plugin;
    private final MapManager maps;

    public SkylandsForceStartCommand(BridgesPlugin plugin, MapManager maps) {
        this.plugin = plugin;
        this.maps = maps;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage(ChatColor.RED + "Players only.");
            return true;
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("skyland") && args[1].equalsIgnoreCase("forcestart")) {
            World w = maps.prepareRuntimeWorldAndClearBridges();
            if (w == null) { p.sendMessage(ChatColor.RED + "Could not load Skylands."); return true; }

            // Randomize ores for this fresh run
            maps.randomizeOres(w);

            // Teleport to test height at center
            Location test = maps.getCenter(w).clone();
            test.setY(82.0);
            p.setGameMode(GameMode.CREATIVE);
            p.teleport(test);

            // Give test compass
            ItemStack comp = new ItemStack(Material.COMPASS);
            ItemMeta meta = comp.getItemMeta();
            meta.setDisplayName(ChatColor.AQUA + "Skylands Tester");
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            meta.getPersistentDataContainer().set(TesterUI.TEST_KEY, TesterUI.KEY_TYPE, 1);
            comp.setItemMeta(meta);
            p.getInventory().addItem(comp);

            // Tell them how to use it
            p.sendMessage(ChatColor.YELLOW + "Right-click the compass to open the tester.");
            // Store the world in UI for actions
            TesterUI.bindWorld(p.getUniqueId(), w.getName());

            return true;
        }
        return false;
    }
}
