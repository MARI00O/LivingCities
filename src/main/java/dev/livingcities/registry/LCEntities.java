package dev.livingcities.registry;

import dev.livingcities.content.play.RideEntity;
import dev.livingcities.LivingCities;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.entity.SeatEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All LivingCities entity types. */
public final class LCEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, LivingCities.MOD_ID);

    /**
     * A citizen. Player-sized; children and the elderly change size through the {@code minecraft:scale} attribute.
     * MISC category: citizens never count towards (or are spawned by) the natural mob caps.
     */
    public static final DeferredHolder<EntityType<?>, EntityType<CitizenEntity>> CITIZEN = ENTITIES.register("citizen",
            () -> EntityType.Builder.of(CitizenEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .eyeHeight(1.62F)
                    .vehicleAttachment(new Vec3(0.0D, 0.6D, 0.0D))
                    .clientTrackingRange(10)
                    .build(LivingCities.id("citizen").toString()));

    /** Invisible helper entity that lets citizens and players sit on benches and stairs. */
    public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT = ENTITIES.register("seat",
            () -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.01F)
                    .noSummon()
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .build(LivingCities.id("seat").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<RideEntity>> PARK_RIDE = ENTITIES.register("park_ride",
            () -> EntityType.Builder.<RideEntity>of(RideEntity::new, MobCategory.MISC)
                    .sized(.88F, .25F).noSave().noSummon().clientTrackingRange(10).updateInterval(1)
                    .build(LivingCities.id("park_ride").toString()));

    private LCEntities() {
    }

    /** Mod bus: attribute sets of living entities. */
    public static void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(CITIZEN.get(), CitizenEntity.createAttributes().build());
    }
}
