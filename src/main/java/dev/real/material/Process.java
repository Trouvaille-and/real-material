package dev.real.material;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

record Process(String id, String station, double celsius, int ticks, List<Part> inputs, List<Part> outputs) {
    record Part(Supplier<? extends Item> item, int amount) {
        ItemStack stack() { return new ItemStack(item.get(), amount); }
    }

    private static Part part(Item item, int count) { return new Part(() -> item, count); }
    private static Part part(String item, int count) { return new Part(() -> RealMaterial.item(item), count); }

    static List<Process> all() {
        return Recipes.ALL;
    }

    private static final class Recipes {
        static final List<Process> ALL = List.of(
            smelt("raw_copper", Items.RAW_COPPER),
            smelt("copper_ore", Items.COPPER_ORE),
            smelt("deepslate_copper_ore", Items.DEEPSLATE_COPPER_ORE),
            reduceIron("raw_iron", Items.RAW_IRON),
            reduceIron("iron_ore", Items.IRON_ORE),
            reduceIron("deepslate_iron_ore", Items.DEEPSLATE_IRON_ORE),
            new Process("bronze", "crucible_furnace", 950, 120, List.of(part("rough_copper",9),part("tin_ingot",1)), List.of(part("bronze_ingot",10))),
            new Process("brass", "crucible_furnace", 930, 120, List.of(part(Items.COPPER_INGOT,7),part("zinc_ingot",3)), List.of(part("brass_ingot",10))),
            new Process("steel", "crucible_furnace", 1500, 160, List.of(part(Items.IRON_INGOT,9),part(Items.CHARCOAL,1)), List.of(part("steel_ingot",9))),
            new Process("pot", "kiln", 900, 100, List.of(part("unfired_pot",1)), List.of(part("ceramic_pot",1))),
            new Process("glass", "kiln", 1200, 140, List.of(part(Items.SAND,3),part("limestone",1),part("soda_ash",1)), List.of(part(Items.GLASS,3))),
            new Process("cement_clinker", "kiln", 1450, 160, List.of(part("limestone",3),part(Items.CLAY_BALL,1)), List.of(part("clinker",2))),
            new Process("pipe", "casting_table", 950, 80, List.of(part("pipe_mold",1),part("bronze_ingot",2)), List.of(part("pipe_mold",1),part("bronze_pipe",1))),
            new Process("head", "casting_table", 950, 80, List.of(part("tool_head_mold",1),part("bronze_ingot",2)), List.of(part("tool_head_mold",1),part("bronze_tool_head",1))),
            new Process("ingot", "casting_table", 1100, 80, List.of(part("ingot_mold",1),part("rough_copper",1)), List.of(part("ingot_mold",1),part(Items.COPPER_INGOT,1))),
            new Process("plate", "workshop_anvil", 600, 70, List.of(part("bronze_ingot",1)), List.of(part("bronze_plate",1))),
            new Process("blade", "workshop_anvil", 600, 80, List.of(part("bronze_plate",1)), List.of(part("bronze_blade",1))),
            new Process("wire", "drawplate", 20, 50, List.of(part("bronze_plate",1)), List.of(part("bronze_wire",4)))
        );
    }

    private static Process smelt(String id, Item ore) {
        return new Process(id, "crucible_furnace", 1100, 100, List.of(part(ore, 1), part(Items.CHARCOAL, 1)),
                List.of(part("rough_copper", 1), part("slag", 1)));
    }

    private static Process reduceIron(String id, Item ore) {
        return new Process(id, "crucible_furnace", 1400, 140, List.of(part(ore, 1), part(Items.CHARCOAL, 1)),
                List.of(part(Items.IRON_INGOT, 1), part("slag", 1)));
    }

    boolean smeltingCopper() {
        return id.equals("raw_copper") || id.endsWith("copper_ore");
    }
}
