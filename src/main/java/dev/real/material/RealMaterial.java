package dev.real.material;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

@Mod(RealMaterial.ID)
public final class RealMaterial {
    public static final String ID = "real_material";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final Map<String, Supplier<? extends Item>> PRODUCTS = new LinkedHashMap<>();

    static final Supplier<Workshop> CRUCIBLE = machine("crucible_furnace");
    static final Supplier<Workshop> KILN = machine("kiln");
    static final Supplier<Workshop> CASTING = machine("casting_table");
    static final Supplier<Workshop> ANVIL = machine("workshop_anvil");
    static final Supplier<Workshop> DRAWING = machine("drawplate");
    static final Supplier<Block> WALL = BLOCKS.registerSimpleBlock("mortared_bricks", BlockBehaviour.Properties.of().strength(3.5f, 9).requiresCorrectToolForDrops());
    static final Supplier<BlockEntityType<WorkshopJob>> JOB = ENTITIES.register("workshop_job", () ->
            BlockEntityType.Builder.of(WorkshopJob::new, CRUCIBLE.get(), KILN.get(), CASTING.get(), ANVIL.get(), DRAWING.get()).build(null));

    public RealMaterial(IEventBus bus) {
        ITEMS.registerSimpleBlockItem("mortared_bricks", WALL);
        for (String name : new String[]{"tin_ingot", "zinc_ingot", "rough_copper", "impure_copper", "copper_oxide",
                "slag", "bronze_ingot", "brass_ingot", "steel_ingot", "limestone", "soda_ash", "unfired_pot",
                "ceramic_pot", "clinker", "cement", "mortar", "ingot_mold", "pipe_mold", "tool_head_mold",
                "bronze_plate", "bronze_wire", "bronze_pipe", "bronze_tool_head", "bronze_blade"}) {
            PRODUCTS.put(name, ITEMS.registerSimpleItem(name));
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        });
    }

    private static Supplier<Workshop> machine(String name) {
        var block = BLOCKS.register(name, () -> new Workshop(name, BlockBehaviour.Properties.of().strength(3.5f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
        ITEMS.registerSimpleBlockItem(name, block);
        return block;
    }

    public static Item item(String name) {
        return PRODUCTS.get(name).get();
    }
}
