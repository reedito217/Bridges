package com.reedlewis.bridges.listener;

import com.reedlewis.bridges.game.GameManager;
import com.reedlewis.bridges.game.GameState;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public class FreezeMoveListener implements Listener {
    private final GameManager game;
    public FreezeMoveListener(GameManager game) { this.game = game; }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (game.state()== GameState.FREEZE && game.inMatchWorld(e.getPlayer().getWorld())) {
            if (e.getFrom().getX()!=e.getTo().getX() || e.getFrom().getY()!=e.getTo().getY() || e.getFrom().getZ()!=e.getTo().getZ()) {
                e.setTo(e.getFrom());
            }
        }
    }
}
