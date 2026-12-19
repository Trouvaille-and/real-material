package dev.real.material;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(RealMaterial.ID)
@PrefixGameTestTemplate(false)
public final class IronReductionGameTest {
    @GameTest(template = "test_empty", timeoutTicks = 250)
    public static void reductionsRequireHeatAndCharcoalAndYieldIron(GameTestHelper helper) {
        var workshop = RealMaterial.CRUCIBLE.get();
        var localPos = new BlockPos(1, 1, 1);
        helper.setBlock(localPos, workshop);
        var pos = helper.absolutePos(localPos);
        var level = helper.getLevel();
        var state = level.getBlockState(pos);
        var job = (WorkshopJob) level.getBlockEntity(pos);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hand = InteractionHand.MAIN_HAND;
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var ore = new ItemStack(Items.RAW_IRON);
        player.setItemInHand(hand, ore);

        workshop.useItemOn(ore, state, level, pos, player, hand, hit);
        helper.assertTrue(!job.running() && ore.getCount() == 1, "Unheated ore started an iron batch");
        job.fuel(1575);
        workshop.useItemOn(ore, state, level, pos, player, hand, hit);
        helper.assertTrue(!job.running() && ore.getCount() == 1, "Iron batch started without charcoal");

        var charcoal = new ItemStack(Items.CHARCOAL);
        player.getInventory().setItem(1, charcoal);
        job.fuel(1250);
        workshop.useItemOn(ore, state, level, pos, player, hand, hit);
        helper.assertTrue(!job.running() && ore.getCount() == 1 && charcoal.getCount() == 1,
                "Coal temperature started iron reduction");
        job.fuel(1575);
        workshop.useItemOn(ore, state, level, pos, player, hand, hit);
        helper.assertTrue(job.running() && ore.isEmpty() && charcoal.isEmpty(),
                "Heated crucible did not consume ore and charcoal to start iron reduction");

        helper.succeedWhen(() -> {
            helper.assertTrue(!job.running(), "Iron batch is still processing");
            workshop.useWithoutItem(state, level, pos, player, hit);
            helper.assertTrue(player.getInventory().contains(new ItemStack(Items.IRON_INGOT)),
                    "Iron reduction did not produce an iron ingot");
            helper.assertTrue(player.getInventory().contains(new ItemStack(RealMaterial.item("slag"))),
                    "Iron reduction did not produce slag");
        });
    }
}
