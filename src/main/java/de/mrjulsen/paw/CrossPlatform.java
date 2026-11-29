package de.mrjulsen.paw;

import com.simibubi.create.content.contraptions.Contraption;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

/** NeoForge platform bridge for the integrated Pantographs & Wires subsystem. */
public final class CrossPlatform {
    private CrossPlatform() {}

    public static void registerConfig() {
        de.mrjulsen.paw.neoforge.CrossPlatformImpl.registerConfig();
    }

    public static double interactionRange(Player player) {
        return de.mrjulsen.paw.neoforge.CrossPlatformImpl.interactionRange(player);
    }

    public static BlockEntity getClientContraptionBlockEntity(Contraption contraption, BlockPos localPos) {
        return de.mrjulsen.paw.neoforge.CrossPlatformImpl.getClientContraptionBlockEntity(contraption, localPos);
    }
}
