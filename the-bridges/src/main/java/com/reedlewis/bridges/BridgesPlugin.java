package com.reedlewis.bridges;

import org.bukkit.plugin.java.JavaPlugin;

import com.reedlewis.bridges.commands.BridgesCommand;
import com.reedlewis.bridges.game.GameManager;
import com.reedlewis.bridges.game.TeamManager;
import com.reedlewis.bridges.listener.BuildAndRuleListener;
import com.reedlewis.bridges.listener.DeathAndWinListener;
import com.reedlewis.bridges.listener.FreezeMoveListener;
import com.reedlewis.bridges.listener.TeamAndKitSelectListener;
import com.reedlewis.bridges.listener.KitListener;
import com.reedlewis.bridges.ui.SidebarManager;
import com.reedlewis.bridges.util.DataStore;
import com.reedlewis.bridges.world.MapManager;
import com.reedlewis.bridges.kits.KitManager;

public final class BridgesPlugin extends JavaPlugin {

    private static BridgesPlugin instance;

    private DataStore data;
    private TeamManager teams;
    private SidebarManager sidebar;
    private MapManager maps;
    private GameManager game;
    private KitManager kits;

    public static BridgesPlugin get() { return instance; }

    @Override public void onEnable() {
        instance = this;

        saveDefaultConfig(); // keep resources config.yml

        // initialize core objects
        // NOTE: your DataStore currently has a no-arg constructor; use that to match your codebase.
        this.data = new DataStore();
        this.teams = new TeamManager();
        this.sidebar = new SidebarManager(this);
        this.maps = new MapManager(this);
        this.game = new GameManager(this, teams, sidebar, maps, data);
        this.kits = new KitManager(this, game, data, teams);

        // Command
        var cmd = new BridgesCommand(this, game, maps, data, teams);
        getCommand("bridges").setExecutor(cmd);
        getCommand("bridges").setTabCompleter(cmd);

        // Listeners
        getServer().getPluginManager().registerEvents(new TeamAndKitSelectListener(teams, data), this);
        getServer().getPluginManager().registerEvents(new FreezeMoveListener(game), this);
        getServer().getPluginManager().registerEvents(new BuildAndRuleListener(this, game, data, teams), this);
        getServer().getPluginManager().registerEvents(new DeathAndWinListener(this, game, teams, data), this);
        getServer().getPluginManager().registerEvents(new KitListener(this, kits, game, data, teams), this);

        getLogger().info("TheBridges enabled");
    }

    @Override public void onDisable() {
        if (sidebar != null) sidebar.clearAll();
        getLogger().info("TheBridges disabled");
    }

    public DataStore data() { return data; }
    public TeamManager teams() { return teams; }
    public SidebarManager sidebar() { return sidebar; }
    public MapManager maps() { return maps; }
    public GameManager game() { return game; }
    public KitManager kits() { return kits; }
}
