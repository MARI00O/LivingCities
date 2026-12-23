package dev.livingcities.family;

import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.content.street.TrashBinBlock;
import dev.livingcities.dialogue.DialogueContext;
import dev.livingcities.dialogue.DialogueEnv;
import dev.livingcities.dialogue.DialogueLibrary;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.furniture.FurnitureCatalog;
import dev.livingcities.property.PropertyInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import dev.livingcities.registry.LCSounds;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.FurnitureSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Family members help around the house when they are at home and awake: they pick up items lying on the floor and put
 * them into a container of the home, empty full trash bins and cook a meal at the stove (once a day, from the pantry,
 * which feeds everybody a little). Children from seven years on help too. Switched off in the family screen.
 */
public class FamilyChoresGoal extends Goal {
    private static final int MIN_AGE = 7;
    private static final int MAX_TICKS = 600;
    private static final int COOK_TICKS = 80;
    private static final double REACH = 2.2D;

    private enum Task {
        TIDY,
        TRASH,
        COOK
    }

    private final CitizenEntity citizen;
    private long nextCheck;
    @Nullable
    private Task task;
    @Nullable
    private BlockPos target;
    @Nullable
    private ItemEntity item;
    @Nullable
    private BlockPos container;
    private ItemStack carried = ItemStack.EMPTY;
    private int ticks;
    private int working;
    private boolean handSet;

    public FamilyChoresGoal(CitizenEntity citizen) {
        this.citizen = citizen;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(citizen.level() instanceof ServerLevel level)) {
            return false;
        }
        long now = level.getGameTime();
        if (now < nextCheck) {
            return false;
        }
        nextCheck = now + LCGameplayConfig.FAMILY.choreIntervalTicks.get() + citizen.getRandom().nextInt(100);
        CitizenRecord record = citizen.record();
        if (record == null || !record.isFamilyMember() || record.age() < MIN_AGE || citizen.isSleeping()
                || citizen.talkingWith().isPresent() || citizen.following() != null || citizen.visit() != null) {
            return false;
        }
        CitizenActivity activity = citizen.activity();
        if (activity != CitizenActivity.AT_HOME && activity != CitizenActivity.IDLE && activity != CitizenActivity.RESTING) {
            return false;
        }
        Household household = FamilyService.householdOf(level.getServer(), record.id());
        PropertyInfo home = household == null || !household.chores ? null : FamilyService.homeInfo(level.getServer(), household);
        if (home == null || !home.area().isInside(citizen.blockPosition())) {
            return false;
        }
        return plan(level, household, home);
    }

    /** Picks the most useful chore: tidy up, then the trash, then cooking. */
    private boolean plan(ServerLevel level, Household household, PropertyInfo home) {
        BoundingBox area = home.area();
        AABB box = new AABB(area.minX(), area.minY(), area.minZ(), area.maxX() + 1, area.maxY() + 1, area.maxZ() + 1);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box, entity -> entity.isAlive() && !entity.hasPickUpDelay());
        if (!items.isEmpty()) {
            BlockPos chest = findContainer(level, area);
            if (chest != null) {
                items.sort(java.util.Comparator.comparingDouble(entity -> entity.distanceToSqr(citizen)));
                task = Task.TIDY;
                item = items.get(0);
                container = chest;
                target = item.blockPosition();
                return true;
            }
        }
        BlockPos stove = null;
        BlockPos trash = null;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = area.minY(); y <= area.maxY() && trash == null; y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    if (state.getBlock() instanceof TrashBinBlock && state.getValue(TrashBinBlock.FILL) > 0) {
                        trash = cursor.immutable();
                    } else if (stove == null && FurnitureCatalog.byState(state).filter(e -> e.type().id().equals("stove")).isPresent()) {
                        stove = cursor.immutable();
                    }
                }
            }
        }
        if (trash != null) {
            task = Task.TRASH;
            target = trash;
            return true;
        }
        double hour = dev.livingcities.time.GameCalendar.hourOf(level.getDayTime());
        boolean mealTime = hour >= 17.0D && hour < 20.0D;
        if (stove != null && mealTime && household.cookedDay != FamilyService.today(level.getServer())
                && household.pantry >= LCGameplayConfig.FAMILY.mealCost.get()) {
            task = Task.COOK;
            target = stove;
            return true;
        }
        return false;
    }

    @Nullable
    private static BlockPos findContainer(ServerLevel level, BoundingBox area) {
        for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++) {
            for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity blockEntity : new ArrayList<>(chunk.getBlockEntities().values())) {
                    if (blockEntity instanceof Container chest && area.isInside(blockEntity.getBlockPos()) && hasRoom(chest)) {
                        return blockEntity.getBlockPos();
                    }
                }
            }
        }
        return null;
    }

    private static boolean hasRoom(Container container) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void start() {
        ticks = 0;
        working = 0;
        if (citizen.isPassenger()) {
            citizen.stopRiding();
        }
        moveTo(target);
    }

    @Override
    public boolean canContinueToUse() {
        return task != null && target != null && ticks < MAX_TICKS && !citizen.isSleeping()
                && citizen.talkingWith().isEmpty() && citizen.visit() == null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (!(citizen.level() instanceof ServerLevel level) || target == null || task == null) {
            return;
        }
        if (task == Task.TIDY && carried.isEmpty() && item != null) {
            if (!item.isAlive()) {
                finish();
                return;
            }
            target = item.blockPosition();
        }
        Vec3 center = Vec3.atBottomCenterOf(target);
        citizen.getLookControl().setLookAt(center.x, center.y + 0.5D, center.z);
        if (citizen.position().distanceToSqr(center) > REACH * REACH) {
            if (citizen.getNavigation().isDone() || ticks % 40 == 0) {
                moveTo(target);
            }
            return;
        }
        citizen.getNavigation().stop();
        switch (task) {
            case TIDY -> tidy(level);
            case TRASH -> emptyTrash(level);
            case COOK -> cook(level);
        }
    }

    private void tidy(ServerLevel level) {
        if (carried.isEmpty()) {
            if (item == null || !item.isAlive() || container == null) {
                finish();
                return;
            }
            carried = item.getItem().copy();
            item.discard();
            citizen.setItemSlot(EquipmentSlot.MAINHAND, carried.copyWithCount(1));
            handSet = true;
            level.playSound(null, citizen.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.4F, 1.0F);
            target = container;
            moveTo(target);
            return;
        }
        if (container != null && level.getBlockEntity(container) instanceof Container chest) {
            ItemStack rest = HopperBlockEntity.addItem(null, chest, carried, null);
            chest.setChanged();
            if (!rest.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(level, citizen.getX(), citizen.getY(), citizen.getZ(), rest);
            }
            if (level.getBlockState(container).getBlock() instanceof FurnitureBlock piece) {
                FurnitureSounds.storage(piece.type().id(), false).play(level, container, 0.3F);
            } else {
                level.playSound(null, container, level.getBlockState(container).getSoundType(level, container, citizen).getHitSound(), SoundSource.BLOCKS, 0.3F, 1.0F);
            }
        } else {
            net.minecraft.world.Containers.dropItemStack(level, citizen.getX(), citizen.getY(), citizen.getZ(), carried);
        }
        carried = ItemStack.EMPTY;
        remark(level, DialogueContext.FAMILY_CHORE);
        finish();
    }

    private void emptyTrash(ServerLevel level) {
        BlockState state = level.getBlockState(target);
        if (state.getBlock() instanceof TrashBinBlock) {
            level.setBlock(target, state.setValue(TrashBinBlock.FILL, 0), 3);
            LCSounds.BIN_EMPTY.play(level, target, 0.36F);
            remark(level, DialogueContext.FAMILY_CHORE);
        }
        finish();
    }

    private void cook(ServerLevel level) {
        working++;
        if (working == 1) {
            citizen.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOWL));
            handSet = true;
        }
        if (working % 10 == 0) {
            level.sendParticles(ParticleTypes.SMOKE, target.getX() + 0.5D, target.getY() + 1.1D, target.getZ() + 0.5D, 3, 0.2D, 0.05D, 0.2D, 0.01D);
        }
        if (working % 30 == 0) {
            LCSounds.SIZZLE.play(level, target, 0.33F);
        }
        if (working < COOK_TICKS) {
            return;
        }
        CitizenRecord record = citizen.record();
        Household household = record == null ? null : FamilyService.householdOf(level.getServer(), record.id());
        int cost = LCGameplayConfig.FAMILY.mealCost.get();
        if (household != null && household.pantry >= cost && household.cookedDay != FamilyService.today(level.getServer())) {
            household.pantry -= cost;
            household.cookedDay = FamilyService.today(level.getServer());
            for (Household.Member member : household.members()) {
                member.addNeed(FamilyNeed.FOOD, 15);
                member.addNeed(FamilyNeed.ATTENTION, 5);
            }
            remark(level, DialogueContext.FAMILY_COOKED);
        }
        finish();
    }

    /** Tells the owner about the chore if they are close. */
    private void remark(ServerLevel level, DialogueContext context) {
        CitizenRecord record = citizen.record();
        if (record == null || record.family().isEmpty() || citizen.getRandom().nextInt(3) != 0 && context == DialogueContext.FAMILY_CHORE) {
            return;
        }
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(record.family().get());
        if (owner != null && owner.level() == level && owner.distanceToSqr(citizen) < 12.0D * 12.0D) {
            Component name = DialogueService.nameOf(citizen, record, owner);
            DialogueService.chat(owner, name, DialogueLibrary.say(context, DialogueEnv.of(owner, citizen, record), name));
        }
    }

    private void moveTo(@Nullable BlockPos pos) {
        if (pos != null) {
            citizen.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.55D);
        }
    }

    private void finish() {
        task = null;
    }

    @Override
    public void stop() {
        if (!carried.isEmpty() && citizen.level() instanceof ServerLevel level) {
            net.minecraft.world.Containers.dropItemStack(level, citizen.getX(), citizen.getY(), citizen.getZ(), carried);
        }
        carried = ItemStack.EMPTY;
        task = null;
        target = null;
        item = null;
        container = null;
        citizen.getNavigation().stop();
        if (handSet) {
            handSet = false;
            citizen.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }
}
