package org.roview.randywinterclassic26.test;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.Identifier;

/**
 * Xaero's library finishes loading only on a dedicated server or a client. The headless test server is neither and
 * crashes on start, so finish the load for it before Xaero needs it. A real server doesn't go through this.
 */
public class XaeroTestSetup implements ModInitializer {
	private static final Identifier EARLY = Identifier.fromNamespaceAndPath("randywinterclassic26-test", "load_xaero");

	@Override
	public void onInitialize() {
		// Many tests wear the Shrimp Charm side by side; only ThroneTests turns the one-Viltrumite rules on.
		org.roview.randywinterclassic26.charm.ShrimpThrone.setEnforced(false);
		ServerLifecycleEvents.SERVER_STARTING.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE);
		ServerLifecycleEvents.SERVER_STARTING.register(EARLY, server -> {
			if (server instanceof GameTestServer) {
				try {
					Object lib = Class.forName("xaero.lib.XaeroLib").getField("INSTANCE").get(null);
					lib.getClass().getMethod("tryLoadLaterServer").invoke(lib);
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException("Xaero's library changed how it loads", e);
				}
			}
		});
	}
}
