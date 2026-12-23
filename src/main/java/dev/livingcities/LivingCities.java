package dev.livingcities;

import dev.livingcities.crime.CrimeService;
import dev.livingcities.quest.QuestService;
import com.mojang.logging.LogUtils;
import dev.livingcities.citizen.CitizenEvents;
import dev.livingcities.city.CityEvents;
import dev.livingcities.job.JobService;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.registry.LCEntities;
import dev.livingcities.datagen.LCDataGenerators;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.registry.LCRegistries;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.economy.EconomyEvents;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Common entry point of LivingCities.
 * <p>
 * This class only wires subsystems together: registries, configuration, networking, gameplay event hooks
 * and data generation.
 * It must never reference client-only classes; client wiring lives in
 * {@link dev.livingcities.client.LivingCitiesClient}.
 */
@Mod(LivingCities.MOD_ID)
public final class LivingCities {
    public static final String MOD_ID = "livingcities";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LivingCities(IEventBus modBus, ModContainer container) {
        LCRegistries.register(modBus);

        container.registerConfig(ModConfig.Type.COMMON, LCGameplayConfig.SPEC);

        modBus.addListener(LCNetwork::onRegisterPayloads);
        modBus.addListener(LCDatapackRegistries::onNewRegistry);
        modBus.addListener(LCDataGenerators::gatherData);
        modBus.addListener(LCEntities::onRegisterAttributes);

        EconomyEvents.register(NeoForge.EVENT_BUS);
        CitizenEvents.register(NeoForge.EVENT_BUS);
        QuestService.register(NeoForge.EVENT_BUS);
        CrimeService.register(NeoForge.EVENT_BUS);
        CityEvents.register(NeoForge.EVENT_BUS);
        JobService.register(NeoForge.EVENT_BUS);
        dev.livingcities.property.PropertyService.register(NeoForge.EVENT_BUS);
        dev.livingcities.furniture.FurnitureService.register(NeoForge.EVENT_BUS);
        dev.livingcities.business.BusinessService.register(NeoForge.EVENT_BUS);
        dev.livingcities.family.FamilyService.register(NeoForge.EVENT_BUS);
        dev.livingcities.phone.PhoneService.register(NeoForge.EVENT_BUS);

        LOGGER.info("LivingCities initialized (common)");
    }

    /** Creates a {@link ResourceLocation} in the mod's namespace. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
