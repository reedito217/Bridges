package com.reedlewis.bridges.world;

import com.reedlewis.bridges.BridgesPlugin;
import com.reedlewis.bridges.util.DataStore;
import org.bukkit.World;

/**
 * Stubbed bridge builder hooks so your project compiles & runs.
 * (You likely already have build/drop logic elsewhere; wire it in later.)
 */
public final class BridgeBuilder {

    private BridgeBuilder() {}

    /** Defensive cleanup before we (re)build bridges. Safe no-op for now. */
    public static void clearBridgeLanes(World world) {
        // TODO: optional sweep of known rectangles to remove wood/fences if template had bridges
    }

    /** Trigger the animated “bridge drop”. Implement real logic later. */
    public static void dropAll(BridgesPlugin plugin, World world, DataStore data) {
        // TODO: call your real builder that uses marker pairs + animated placement.
        // Leaving as a no-op keeps game flow moving while we finish wiring.
    }
}
