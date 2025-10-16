package com.reedlewis.bridges.commands;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.game.GameManager;
import com.reedlewis.bridges.game.TeamManager;
import com.reedlewis.bridges.util.DataStore;
import com.reedlewis.bridges.world.MapManager;
import com.reedlewis.bridges.world.SkylandsTools;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.stream.Collectors;

public class BridgesCommand implements CommandExecutor, TabCompleter {

    private final BridgesPlugin plugin;
    private final GameManager game;
    private final MapManager maps;
    private final DataStore data;
    private final TeamManager teams;

    private static final List<String> ROOT_SUBS = Arrays.asList(
            "start", "stop", "lobby", "forcestart", "forcestart", "skyland", "skylands", "test"
    );

    public BridgesCommand(BridgesPlugin plugin, GameManager game, MapManager maps, DataStore data, TeamManager teams) {
        this.plugin = plugin;
        this.game = game;
        this.maps = maps;
        this.data = data;
        this.teams = teams;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.GOLD + "The Bridges command: /bridges <sub>");
            sender.sendMessage(ChatColor.GRAY + "Subcommands: start, stop, lobby, forcestart, skyland");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("forcestart") || sub.equals("test")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(ChatColor.RED + "Only players can run this.");
                return true;
            }
            Player p = (Player) sender;
            if (!p.hasPermission("bridges.admin") && !p.isOp()) {
                p.sendMessage(ChatColor.RED + "You need permission to run this.");
                return true;
            }
            performForceStart(p);
            return true;
        }

        if (sub.equals("skyland") || sub.equals("skylands")) {
            if (args.length >= 2) {
                String sub2 = args[1].toLowerCase(Locale.ROOT);
                if (sub2.equals("forcestart")) {
                    if (!(sender instanceof Player)) {
                        sender.sendMessage(ChatColor.RED + "Only players can run this.");
                        return true;
                    }
                    Player p = (Player) sender;
                    if (!p.hasPermission("bridges.admin") && !p.isOp()) {
                        p.sendMessage(ChatColor.RED + "You need permission to run this.");
                        return true;
                    }
                    performForceStart(p);
                    return true;
                }
            }
            sender.sendMessage(ChatColor.YELLOW + "Usage: /bridges skyland forcestart");
            return true;
        }

        if (sub.equals("start")) {
            if (!sender.hasPermission("bridges.admin") && !sender.isOp()) {
                sender.sendMessage(ChatColor.RED + "No permission.");
                return true;
            }
            game.startMatch(sender);
            return true;
        }

        if (sub.equals("stop")) {
            boolean toLobby = true;
            if (!sender.hasPermission("bridges.admin") && !sender.isOp()) {
                sender.sendMessage(ChatColor.RED + "No permission.");
                return true;
            }
            game.stopMatch(toLobby);
            sender.sendMessage(ChatColor.GREEN + "Stopped match.");
            return true;
        }

        if (sub.equals("lobby")) {
            if (!sender.hasPermission("bridges.admin") && !sender.isOp()) {
                sender.sendMessage(ChatColor.RED + "No permission.");
                return true;
            }
            World lobby = com.reedlewis.bridges.world.LobbyBuilder.ensureLobby(plugin, data);
            Location center = data.getLobbyOrDefault(lobby);
            for (Player pl : Bukkit.getOnlinePlayers()) {
                pl.teleport(center);
            }
            Bukkit.broadcastMessage(ChatColor.GREEN + "Teleported everyone to the lobby.");
            return true;
        }

        sender.sendMessage(ChatColor.RED + "Unknown subcommand.");
        return true;
    }

    private void performForceStart(Player p) {
        // 1) ensure Skylands runtime exists (load or prepare)
        World runtime = maps.prepareRuntimeWorldAndClearBridges();
        if (runtime == null) {
            p.sendMessage(ChatColor.RED + "Could not load Skylands template. Check console for errors.");
            return;
        }

        // 2) remove marker diamond blocks so players don't see them during test
        SkylandsTools.clearBridgeMarkers(runtime);

        // 3) teleport player to center test location
        Location center = new Location(runtime, 0, 82, 0, 0f, 0f);
        p.teleport(center);
        p.setGameMode(GameMode.CREATIVE);

        // 4) give test compass in hand
        ItemStack compass = new ItemStack(Material.COMPASS);
        p.getInventory().setItemInMainHand(compass);

        // 5) randomize ores & re-seed chests
        p.sendMessage(ChatColor.GREEN + "Randomizing ores and loot for test...");
        SkylandsTools.randomizeOres(runtime, plugin);
        p.sendMessage(ChatColor.GREEN + "Randomized ores.");

        // 6) (re)spawn animals & start the animal spawner for testing
        p.sendMessage(ChatColor.GREEN + "Spawning animals for test (bundle of 3 every 60s, cap 9).");
        SkylandsTools.startAnimalSpawner(runtime, plugin);

        // 7) small message and instructions + 10 second test countdown -> drop bridges
        p.sendMessage(ChatColor.AQUA + "For test: Bridges will drop in 10 seconds. Use the compass to open tester UI (if available).");
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Bukkit.broadcastMessage(ChatColor.GOLD + "Bridges dropping in 10 seconds (test)...");
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Bukkit.getOnlinePlayers().forEach(pp -> pp.playSound(pp.getLocation(), Sound.ENTITY_WITHER_DEATH, 1f, 1f));
                com.reedlewis.bridges.world.BridgeBuilder.dropAll(plugin, runtime, data);
                Bukkit.broadcastMessage(ChatColor.GOLD + "Bridges dropped (test).");
            }, 20L * 10);
        }, 0L);
    }

    /* -------------------------
       Tab completion
       ------------------------- */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 0) return Collections.emptyList();

        if (args.length == 1) {
            String partial = args[0].toLowerCase(Locale.ROOT);
            return ROOT_SUBS.stream()
                    .filter(s -> s.startsWith(partial))
                    .sorted()
                    .collect(Collectors.toList());
        }

        // second argument suggestions for "skyland"
        if (args.length == 2) {
            String first = args[0].toLowerCase(Locale.ROOT);
            if (first.equals("skyland") || first.equals("skylands")) {
                return Arrays.asList("forcestart");
            }
        }

        return Collections.emptyList();
    }
}
