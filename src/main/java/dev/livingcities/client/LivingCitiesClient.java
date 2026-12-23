package dev.livingcities.client;

import dev.livingcities.client.job.ClientJobCache;
import dev.livingcities.client.job.JobHud;
import dev.livingcities.client.quest.ClientQuestCache;
import dev.livingcities.client.quest.QuestHud;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import dev.livingcities.LivingCities;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.client.citizen.CitizenRenderer;
import dev.livingcities.client.citizen.CitizenSkinCache;
import dev.livingcities.client.network.ClientPacketHandler;
import dev.livingcities.client.screen.AtmScreen;
import dev.livingcities.client.screen.DiagnosticTerminalScreen;
import dev.livingcities.client.screen.ShopScreen;
import dev.livingcities.config.LCClientConfig;
import dev.livingcities.network.ClientPacketBridge;
import dev.livingcities.registry.LCEntities;
import dev.livingcities.registry.LCMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only entry point. Loaded by FML only on the physical client. */
@Mod(value = LivingCities.MOD_ID, dist = Dist.CLIENT)
public final class LivingCitiesClient {
    public LivingCitiesClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, LCClientConfig.SPEC);
        // "Config" button in the Mods list opens NeoForge's generated, translated configuration screen.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        ClientPacketBridge.install(new ClientPacketHandler());

        CitizenNames.setClientLanguage(() -> Minecraft.getInstance().getLanguageManager().getSelected());

        modBus.addListener(LivingCitiesClient::registerScreens);
        modBus.addListener(LivingCitiesClient::registerRenderers);
        modBus.addListener(GarmentRailRenderer::registerModels);
        modBus.addListener(LivingCitiesClient::registerReloadListeners);
        modBus.addListener(LCKeyMappings::register);
        modBus.addListener(LivingCitiesClient::registerGuiLayers);
        NeoForge.EVENT_BUS.addListener(LCKeyMappings::onClientTick);
        NeoForge.EVENT_BUS.addListener(dev.livingcities.client.furniture.ClientHomeEdit::onInteraction);
        NeoForge.EVENT_BUS.addListener(dev.livingcities.client.furniture.ClientHomeEdit::render);
        // Stage 11: smartphone camera, navigation line.
        NeoForge.EVENT_BUS.addListener(dev.livingcities.client.phone.NavigationLine::render);
        NeoForge.EVENT_BUS.addListener(dev.livingcities.client.phone.PhoneCamera::onFov);
        NeoForge.EVENT_BUS.addListener(dev.livingcities.client.phone.PhoneCamera::onScroll);
        NeoForge.EVENT_BUS.addListener(dev.livingcities.client.phone.PhoneCamera::onClick);
        NeoForge.EVENT_BUS.addListener(dev.livingcities.client.phone.PhoneCamera::onHand);
        NeoForge.EVENT_BUS.addListener(dev.livingcities.client.phone.PhoneCamera::onFramePre);
        NeoForge.EVENT_BUS.addListener(dev.livingcities.client.phone.PhoneCamera::onFramePost);
        modBus.addListener(LivingCitiesClient::registerItemColors);
        modBus.addListener(LivingCitiesClient::clientSetup);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            ClientBankCache.clear();
            CitizenSkinCache.clear();
            ClientQuestCache.clear();
            ClientJobCache.clear();
            dev.livingcities.client.furniture.ClientHomeEdit.clear();
            dev.livingcities.client.phone.ClientPhone.clear();
        });
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(LCMenus.DIAGNOSTIC_TERMINAL.get(), DiagnosticTerminalScreen::new);
        event.register(LCMenus.ATM.get(), AtmScreen::new);
        event.register(LCMenus.SHOP.get(), ShopScreen::new);
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LivingCities.id("quest_marker"), new QuestHud());
        event.registerAboveAll(LivingCities.id("job_shift"), new JobHud());
        event.registerAboveAll(LivingCities.id("home_edit"), new dev.livingcities.client.furniture.HomeEditHud());
        event.registerAboveAll(LivingCities.id("phone"), new dev.livingcities.client.phone.PhoneHud());
    }

    /** Phone items: layer 0 of a phone in a case takes the case colour (Stage 11). */
    private static void registerItemColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
        for (var phone : dev.livingcities.registry.LCItems.smartphones()) {
            event.register((stack, tintIndex) -> {
                if (tintIndex != 0) {
                    return -1;
                }
                dev.livingcities.phone.PhoneCase phoneCase = dev.livingcities.phone.PhoneCase.byOrdinal(
                        dev.livingcities.phone.SmartphoneItem.state(stack).phoneCase());
                return phoneCase == null ? -1 : phoneCase.color();
            }, phone.get());
        }
    }

    private static void clientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (var phone : dev.livingcities.registry.LCItems.smartphones()) {
                net.minecraft.client.renderer.item.ItemProperties.register(phone.get(), LivingCities.id("case"),
                        (stack, level, entity, seed) -> dev.livingcities.phone.SmartphoneItem.state(stack).phoneCase() >= 0 ? 1.0F : 0.0F);
            }
        });
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(dev.livingcities.registry.LCBlockEntities.RAIL.get(), GarmentRailRenderer::new);
        event.registerEntityRenderer(LCEntities.CITIZEN.get(), CitizenRenderer::new);
        event.registerEntityRenderer(LCEntities.PARK_RIDE.get(), PlayRideRenderer::new);
        event.registerEntityRenderer(LCEntities.SEAT.get(), NoopRenderer::new);
    }

    private static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        // Composed citizen skins are built from resource-pack textures; rebuild them after a reload.
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            CitizenSkinCache.clear();
            dev.livingcities.client.phone.PhoneLanguage.clear();
        });
    }
}
