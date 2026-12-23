package dev.livingcities.furniture;

import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

import static dev.livingcities.furniture.FurnitureBlock.FACING;
import static dev.livingcities.furniture.FurnitureBlock.LIT;

/** Rotor cells process one batch per click. Only the two bins hold inventory. */
final class FactoryEquipment {
    private FactoryEquipment() {}

    private record Batch(Item material, int cost, Item product, int amount) {
        Batch reverse() {
            return new Batch(product, amount, material, cost);
        }
    }

    private static final List<Batch> PRESS = List.of(
            new Batch(Items.IRON_NUGGET, 9, Items.IRON_INGOT, 1),
            new Batch(Items.GOLD_NUGGET, 9, Items.GOLD_INGOT, 1),
            new Batch(Items.IRON_INGOT, 9, Items.IRON_BLOCK, 1),
            new Batch(Items.GOLD_INGOT, 9, Items.GOLD_BLOCK, 1),
            new Batch(Items.COPPER_INGOT, 9, Items.COPPER_BLOCK, 1));
    private static final List<Batch> MILL = PRESS.stream().map(Batch::reverse).toList();
    private static final List<Batch> WELD = List.of(new Batch(Items.IRON_INGOT, 6, Items.IRON_BARS, 16));

    static boolean tall(String id) {
        return id.equals("hydraulic_press") || id.equals("milling_machine");
    }

    static boolean momentary(String id) {
        return tall(id) || id.equals("arc_welder") || id.equals("factory_belt");
    }

    static boolean control(String id) {
        return id.equals("breaker_panel") || id.equals("valve_pipe");
    }

    static boolean handles(String id) {
        return control(id) || momentary(id);
    }

    private static String key(BlockState state) {
        return state.getBlock() instanceof FurnitureBlock piece ? piece.type().id() : "";
    }

    private static boolean accessible(ServerLevel level, ServerPlayer user, BlockPos pos) {
        return level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4) && level.mayInteract(user, pos);
    }

    private static boolean belt(BlockState state, Direction front) {
        return key(state).equals("factory_belt") && state.getValue(FACING) == front;
    }

    static void use(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer user, String id) {
        if (user.isSpectator() || !accessible(level, user, pos) || !handles(id)) return;
        if (control(id)) {
            boolean on = !state.getValue(LIT);
            boolean panel = id.equals("breaker_panel");
            level.setBlock(pos, state.setValue(LIT, on), Block.UPDATE_ALL);
            var sound = panel ? (on ? LCSounds.BREAKER_ON : LCSounds.BREAKER_OFF)
                    : (on ? LCSounds.VALVE_OPEN : LCSounds.VALVE_CLOSE);
            sound.play(level, pos, .4F);
            tell(user, panel ? (on ? "enabled" : "disabled") : (on ? "open" : "closed"));
            return;
        }
        if (state.getValue(LIT)) return;
        var front = state.getValue(FACING);
        BlockPos base = FurnitureBlock.mainPos(state, pos);
        if (id.equals("factory_belt")) {
            for (var side : List.of(front.getClockWise(), front.getCounterClockWise())) {
                BlockPos near = pos.relative(side);
                if (!accessible(level, user, near)) continue;
                var neighbor = level.getBlockState(near);
                if ((tall(key(neighbor)) || key(neighbor).equals("arc_welder"))
                        && FurnitureBlock.isMain(neighbor) && neighbor.getValue(FACING) == front) {
                    operate(level, near, neighbor, user);
                    return;
                }
            }
            tell(user, "layout");
            return;
        }
        var main = level.getBlockState(base);
        if (main.is(state.getBlock()) && FurnitureBlock.isMain(main)) operate(level, base, main, user);
    }

    private static void operate(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer user) {
        if (state.getValue(LIT) || !accessible(level, user, pos)) return;
        String id = key(state);
        if (tall(id) && (!accessible(level, user, pos.above())
                || !level.getBlockState(pos.above()).equals(FurnitureBlock.partnerState(state)))) return;
        Direction front = state.getValue(FACING);
        Direction left = front.getClockWise();
        BlockPos a = pos.relative(left);
        BlockPos b = pos.relative(left.getOpposite());
        if (!accessible(level, user, a) || !accessible(level, user, b)) return;
        var inlet = level.getBlockState(a);
        var outlet = level.getBlockState(b);
        boolean connected = key(inlet).equals("factory_belt") || key(outlet).equals("factory_belt");
        if (connected) {
            if (!belt(inlet, front) || !belt(outlet, front)) {
                tell(user, "layout");
                return;
            }
            if (inlet.getValue(LIT) || outlet.getValue(LIT)) return;
            for (BlockPos panel : List.of(a.above(), b.above())) {
                var fixture = level.getBlockState(panel);
                String kind = key(fixture);
                if (control(kind) && !fixture.getValue(LIT)) {
                    tell(user, kind.equals("breaker_panel") ? "disabled" : "closed");
                    return;
                }
            }
            var input = DepotEquipment.bin(level, a.relative(left), "inbound_bin", user);
            var output = DepotEquipment.bin(level, b.relative(left.getOpposite()), "dispatch_bin", user);
            if (input == null || output == null) {
                tell(user, "layout");
                return;
            }
            if (!process(id, input, output, user)) return;
            cycle(level, a, inlet);
            cycle(level, b, outlet);
            LCSounds.BELT_DRIVE.play(level, a, .31F);
        } else {
            tell(user, "test");
        }
        cycle(level, pos, state);
        var sound = switch (id) {
            case "hydraulic_press" -> LCSounds.PRESS_STROKE;
            case "milling_machine" -> LCSounds.MILL_CUT;
            default -> LCSounds.WELD_ARC;
        };
        sound.play(level, pos, .5F);
        if (id.equals("arc_welder")) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX()+.5+left.getStepX()*.25,
                    pos.getY()+.58, pos.getZ()+.5+left.getStepZ()*.25, 9, .06, .04, .06, .042);
        }
    }

    /** Never consume a modified item, even if its registry ID matches the stock material. */
    private static boolean process(String id, FurnitureStorageBlockEntity input, FurnitureStorageBlockEntity output,
                                   ServerPlayer user) {
        var batches = switch (id) {
            case "hydraulic_press" -> PRESS;
            case "milling_machine" -> MILL;
            default -> WELD;
        };
        for (var batch : batches) {
            var plain = new ItemStack(batch.material());
            int[] take = new int[input.getContainerSize()];
            int needed = batch.cost();
            for (int i = 0; i < take.length && needed > 0; i++) {
                var stock = input.getItem(i);
                if (!ItemStack.isSameItemSameComponents(stock, plain)) continue;
                take[i] = Math.min(needed, stock.getCount());
                needed -= take[i];
            }
            if (needed != 0) continue;
            var result = new ItemStack(batch.product(), batch.amount());
            if (!DepotEquipment.moveBatch(input, take, output, result)) {
                tell(user, "full");
                return false;
            }
            user.displayClientMessage(Component.translatable("message.livingcities.factory_done",
                    batch.cost(), plain.getHoverName(), result.getCount(), result.getHoverName()), true);
            return true;
        }
        tell(user, id);
        return false;
    }

    private static void cycle(ServerLevel level, BlockPos pos, BlockState state) {
        var next = state.setValue(LIT, true);
        if (tall(key(state))) level.setBlock(pos.above(), FurnitureBlock.partnerState(next), Block.UPDATE_ALL);
        level.setBlock(pos, next, Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), 28);
    }

    private static void tell(ServerPlayer user, String key) {
        user.displayClientMessage(Component.translatable("message.livingcities.factory_" + key), true);
    }
}
