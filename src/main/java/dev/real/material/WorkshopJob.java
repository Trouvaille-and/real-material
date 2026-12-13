package dev.real.material;

import java.util.ArrayList;
import java.util.List;
import dev.real.material.api.MaterialApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class WorkshopJob extends BlockEntity {
    private int fuelTicks;
    private double peakK = 293.15;
    private int remaining;
    private double minimumK;
    private List<ItemStack> inputs = List.of();
    private List<ItemStack> outputs = List.of();

    WorkshopJob(BlockPos pos, BlockState block) { super(RealMaterial.JOB.get(), pos, block); }

    double temperatureK() {
        return MaterialApi.temperatureK(getLevel(), getBlockPos(), fuelTicks > 0 ? peakK : 293.15);
    }

    void fuel(double celsius) {
        peakK = celsius + 273.15;
        fuelTicks = 500;
        setChanged();
    }

    boolean running() { return remaining > 0; }
    int remaining() { return remaining; }

    void start(int ticks, List<ItemStack> raw, List<ItemStack> result, double minimum) {
        remaining = ticks;
        minimumK = minimum;
        inputs = raw;
        outputs = result;
        setChanged();
    }

    static void tick(Level level, BlockPos pos, BlockState state, WorkshopJob job) {
        if (job.fuelTicks > 0) {
            job.fuelTicks--;
            job.setChanged();
        }
        if (!job.running() || job.temperatureK() + 0.001 < job.minimumK) return;
        if (--job.remaining == 0) job.inputs = List.of();
        job.setChanged();
    }

    boolean collect(Player player) {
        if (running() || outputs.isEmpty()) return false;
        var batch = outputs;
        outputs = List.of();
        setChanged();
        batch.forEach(stack -> {
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        });
        return true;
    }

    List<ItemStack> breakDrops() { return running() ? inputs : outputs; }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("data_version", 1);
        tag.putInt("fuel_ticks", fuelTicks);
        tag.putDouble("peak_k", peakK);
        tag.putInt("remaining", remaining);
        tag.putDouble("minimum_k", minimumK);
        tag.put("inputs", writeStacks(inputs, registries));
        tag.put("outputs", writeStacks(outputs, registries));
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.getInt("data_version") > 1) throw new IllegalStateException("Unsupported material workshop data version");
        fuelTicks = tag.getInt("fuel_ticks");
        peakK = tag.getDouble("peak_k");
        remaining = tag.getInt("remaining");
        minimumK = tag.getDouble("minimum_k");
        inputs = readStacks(tag.getList("inputs", Tag.TAG_COMPOUND), registries);
        outputs = readStacks(tag.getList("outputs", Tag.TAG_COMPOUND), registries);
    }

    private static ListTag writeStacks(List<ItemStack> stacks, HolderLookup.Provider registries) {
        var result = new ListTag();
        for (ItemStack stack : stacks) result.add(stack.save(registries));
        return result;
    }

    private static List<ItemStack> readStacks(ListTag tags, HolderLookup.Provider registries) {
        List<ItemStack> result = new ArrayList<>();
        for (Tag tag : tags) ItemStack.parse(registries, tag).ifPresent(result::add);
        return result;
    }
}
