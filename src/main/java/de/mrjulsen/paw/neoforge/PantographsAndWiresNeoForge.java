package de.mrjulsen.paw.neoforge;

import de.mrjulsen.paw.PantographsAndWires;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;

/** Boots the imported subsystem inside Loconautics' single NeoForge mod container. */
public final class PantographsAndWiresNeoForge {
    private static ModContainer modContainer;

    private PantographsAndWiresNeoForge() {}

    public static void initialize(ModContainer container, IEventBus modEventBus) {
        modContainer = container;
        PantographsAndWires.REGISTRATE.registerEventListeners(modEventBus);
        PantographsAndWires.init();
    }

    public static ModContainer getModContainer() {
        return modContainer;
    }
}
