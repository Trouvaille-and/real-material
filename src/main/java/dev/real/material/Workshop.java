package dev.real.material;

import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import com.mojang.serialization.MapCodec;
import dev.real.material.api.MaterialApi;

final class Workshop extends BaseEntityBlock {
    private final String station;

    Workshop(String station, Properties properties) {
        super(properties);
        this.station = station;
    }

    @Override protected MapCodec<Workshop> codec() {
        return simpleCodec(properties -> new Workshop(station, properties));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WorkshopJob(pos, state);
    }

    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, RealMaterial.JOB.get(), WorkshopJob::tick);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level instanceof ServerLevel && level.getBlockEntity(pos) instanceof WorkshopJob job) {
            job.breakDrops().forEach(stack -> Block.popResource(level, pos, stack));
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof WorkshopJob job) {
            if (job.collect(player)) return ItemInteractionResult.CONSUME;
            Item item = stack.getItem();
            if (!station.equals("drawplate") && (item == Items.CHARCOAL || item == Items.COAL || item == Items.BLAZE_ROD || item == Items.DRIED_KELP_BLOCK)) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                job.fuel(item == Items.BLAZE_ROD ? 1575 : item == Items.COAL ? 1250 : item == Items.CHARCOAL ? 1120 : 950);
                status(player, job);
            } else if (!busy(player, job)) {
                start(player, stack, job);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof WorkshopJob job && !job.collect(player)) {
            if (!busy(player, job)) status(player, job);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void status(Player player, WorkshopJob job) {
        message(player, "temperature", String.format(Locale.ROOT, "%.0f", job.temperatureK() - 273.15),
                MaterialApi.temperatureSource(job.getLevel(), job.getBlockPos()));
    }

    private static boolean busy(Player player, WorkshopJob job) {
        if (!job.running()) return false;
        message(player, "working", (job.remaining() + 19) / 20);
        return true;
    }

    private void start(Player player, ItemStack held, WorkshopJob job) {
        for (Process process : Process.all()) {
            if (!process.station().equals(station) || !held.is(process.inputs().getFirst().item().get())) continue;
            boolean reducing = !process.smeltingCopper() || count(player, Items.CHARCOAL) >= 1;
            List<Process.Part> parts = reducing ? process.inputs() : process.inputs().subList(0, 1);
            if (!parts.stream().allMatch(part -> count(player, part.item().get()) >= part.amount())) {
                message(player, "ingredients");
                return;
            }
            double celsius = job.temperatureK() - 273.15;
            if (celsius + 0.001 < process.celsius() && (!process.smeltingCopper() || celsius < 900)) {
                message(player, "cold", (int) process.celsius());
                return;
            }
            List<ItemStack> inputs = player.getAbilities().instabuild ? List.of() : parts.stream().map(Process.Part::stack).toList();
            List<ItemStack> outputs = process.outputs().stream().map(Process.Part::stack).toList();
            if (!reducing) {
                outputs = List.of(new ItemStack(RealMaterial.item("copper_oxide")), new ItemStack(RealMaterial.item("slag")));
            } else if (process.smeltingCopper() && celsius + 0.001 < process.celsius()) {
                outputs = List.of(new ItemStack(RealMaterial.item("impure_copper")), new ItemStack(RealMaterial.item("slag")));
            }
            inputs.forEach(stack -> consume(player, stack.getItem(), stack.getCount()));
            job.start(process.ticks(), inputs, outputs, (celsius + 0.001 >= process.celsius() ? process.celsius() : 900) + 273.15);
            message(player, "working", (process.ticks() + 19) / 20);
            return;
        }
        message(player, "no_process");
    }

    private static int count(Player player, Item item) {
        return player.getInventory().items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void consume(Player player, Item item, int amount) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.is(item)) continue;
            int taken = Math.min(stack.getCount(), amount);
            stack.shrink(taken);
            amount -= taken;
            if (amount == 0) break;
        }
        player.getInventory().setChanged();
    }

    static void message(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("real_material." + key, args), true);
    }
}
