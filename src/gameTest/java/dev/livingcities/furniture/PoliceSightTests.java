package dev.livingcities.furniture;

import dev.livingcities.LivingCities;
import dev.livingcities.registry.LCEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PoliceSightTests {
    @GameTest(template = "precinct")
    public static void cameraCone(GameTestHelper test) {
        var level = test.getLevel();
        var lens = Vec3.atCenterOf(test.absolutePos(new BlockPos(6, 4, 4)));
        var inside = lens.add(0, -.2, -3);
        test.assertTrue(PoliceEquipment.visible(level, lens, Direction.NORTH, inside), "No view through air");
        test.assertTrue(!PoliceEquipment.visible(level, lens, Direction.SOUTH, inside)
                && !PoliceEquipment.visible(level, lens, Direction.NORTH, lens.add(3, 0, -1))
                && !PoliceEquipment.visible(level, lens, Direction.NORTH, lens.add(0, 0, -9)), "Cone or range");
        test.setBlock(new BlockPos(6, 4, 3), Blocks.STONE);
        test.assertTrue(!PoliceEquipment.visible(level, lens, Direction.NORTH, inside), "Saw through wall");
        test.succeed();
    }

    @GameTest(template = "precinct")
    public static void survey(GameTestHelper test) {
        var level = test.getLevel();
        var terminal = test.absolutePos(new BlockPos(6, 3, 2));
        var camera = new BlockPos(8, 4, 5);
        var npc = LCEntities.CITIZEN.get().create(level);
        var feet = Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(7, 2, 1)));
        npc.moveTo(feet.x, feet.y, feet.z, 0, 0);
        npc.setNoAi(true);
        test.assertTrue(level.addFreshEntity(npc), "No test citizen");
        var first = PoliceEquipment.survey(level, terminal);
        test.assertTrue(first.cameras() == 2 && first.citizens() == 1, "Overlapping views " + first);
        test.setBlock(camera, test.getBlockState(camera).setValue(FurnitureBlock.LIT, false));
        var second = PoliceEquipment.survey(level, terminal);
        test.assertTrue(second.cameras() == 1 && second.citizens() == 1, "Disabled camera " + second);
        npc.setInvisible(true);
        test.assertTrue(PoliceEquipment.survey(level, terminal).citizens() == 0, "Hidden citizen counted");
        npc.discard();
        test.succeed();
    }
}
