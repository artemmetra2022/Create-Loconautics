package de.mrjulsen.paw.datagen;

import com.tterrag.registrate.providers.*;
import de.mrjulsen.paw.PantographsAndWires;
import de.mrjulsen.paw.registry.MastMaterial;
import de.mrjulsen.paw.registry.ModBlockTags;
import de.mrjulsen.paw.registry.ModItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * The upstream project's pre-generated data resources are included in this mod. The original
 * platform-specific model/tag generator implementations were not part of its NeoForge source
 * set, so these methods intentionally leave the bundled JSON resources authoritative.
 */
public final class DataGen {
    private DataGen() {}

    public static void register() {
        PantographsAndWires.REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS, ModBlockTags::register);
        PantographsAndWires.REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS, ModItemTags::register);
    }

    public static <T extends Block> void simpleHorizontalBlock(DataGenContext<Block, T> context, RegistrateBlockstateProvider provider, String existingModelPath) {}
    public static <T extends Block> void tensioningDeviceBlock(DataGenContext<Block, T> context, RegistrateBlockstateProvider provider, String baseModelPath) {}
    public static <T extends Block> void insulatorBlock(DataGenContext<Block, T> context, RegistrateBlockstateProvider provider, String baseModelPath, String baseModelName) {}
    public static <T extends Block> void oxidizingMastBlock(DataGenContext<Block, T> context, RegistrateBlockstateProvider provider, MastMaterial material, String basePath, String baseModelName) {}
    public static <T extends Block> void powerLineBracketBlock(DataGenContext<Block, T> context, RegistrateBlockstateProvider provider, String basePath) {}
    public static <T extends Block> void cantileverBracket(DataGenContext<Block, T> context, RegistrateBlockstateProvider provider) {}
    public static <T extends Block> void cantileverBracketAtPost(DataGenContext<Block, T> context, RegistrateBlockstateProvider provider) {}
    public static <T extends Block> void registrationArm(DataGenContext<Block, T> context, RegistrateBlockstateProvider provider, String baseModel) {}
    public static void oxidizingItemModel(DataGenContext<Item, BlockItem> context, RegistrateItemModelProvider provider, String prefix, String modelPath) {}
    public static <E extends ItemLike, R extends E> void existingItemModel(DataGenContext<E, R> context, RegistrateItemModelProvider provider, String model) {}
    public static <E extends ItemLike, R extends E> void itemModel(DataGenContext<E, R> context, RegistrateItemModelProvider provider, String model) {}
    public static <T> void registerTags(RegistrateTagsProvider<T> provider, List<TagEntry<T>> registry) {}
}
