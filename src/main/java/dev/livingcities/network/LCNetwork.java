package dev.livingcities.network;

import dev.livingcities.network.c2s.BankActionPayload;
import dev.livingcities.network.c2s.DiagnosticTerminalActionPayload;
import dev.livingcities.network.c2s.DialogueRequestPayload;
import dev.livingcities.network.c2s.JobActionPayload;
import dev.livingcities.network.c2s.QuestActionPayload;
import dev.livingcities.network.c2s.ShopTradePayload;
import dev.livingcities.network.s2c.CrimeStatusPayload;
import dev.livingcities.network.s2c.DialogueClosePayload;
import dev.livingcities.network.s2c.DialogueStatePayload;
import dev.livingcities.network.s2c.QuestSyncPayload;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.network.s2c.BankSyncPayload;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.network.s2c.JobCenterPayload;
import dev.livingcities.network.s2c.JobSyncPayload;
import dev.livingcities.network.s2c.OpenWorkScreenPayload;
import dev.livingcities.network.s2c.ToastPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers all LivingCities payloads and offers typed send helpers.
 * <p>
 * Conventions:
 * <ul>
 *     <li>Every payload is a record in {@code network.c2s} or {@code network.s2c} with {@code TYPE},
 *     {@code STREAM_CODEC} and a static {@code handle} method.</li>
 *     <li>Handlers run on the main thread (NeoForge default), so game state may be touched directly.</li>
 *     <li>Client-bound handlers delegate to {@link ClientPacketBridge} so no client class is loaded on a
 *     dedicated server.</li>
 *     <li>Server-bound handlers must check request validity (see {@link PayloadChecks}): the target exists,
 *     the menu is still open, the block is in reach.</li>
 * </ul>
 * Bump {@link #PROTOCOL_VERSION} whenever a payload's wire format changes.
 */
public final class LCNetwork {
    public static final String PROTOCOL_VERSION = "14";

    private LCNetwork() {
    }

    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        // Client -> server
        registrar.playToServer(DiagnosticTerminalActionPayload.TYPE, DiagnosticTerminalActionPayload.STREAM_CODEC,
                DiagnosticTerminalActionPayload::handle);
        registrar.playToServer(BankActionPayload.TYPE, BankActionPayload.STREAM_CODEC, BankActionPayload::handle);
        registrar.playToServer(ShopTradePayload.TYPE, ShopTradePayload.STREAM_CODEC, ShopTradePayload::handle);
        registrar.playToServer(DialogueRequestPayload.TYPE, DialogueRequestPayload.STREAM_CODEC, DialogueRequestPayload::handle);
        registrar.playToServer(QuestActionPayload.TYPE, QuestActionPayload.STREAM_CODEC, QuestActionPayload::handle);
        registrar.playToServer(JobActionPayload.TYPE, JobActionPayload.STREAM_CODEC, JobActionPayload::handle);
        registrar.playToServer(dev.livingcities.network.c2s.PropertyActionPayload.TYPE,
                dev.livingcities.network.c2s.PropertyActionPayload.STREAM_CODEC, dev.livingcities.network.c2s.PropertyActionPayload::handle);
        registrar.playToServer(dev.livingcities.network.c2s.FurnitureActionPayload.TYPE,
                dev.livingcities.network.c2s.FurnitureActionPayload.STREAM_CODEC, dev.livingcities.network.c2s.FurnitureActionPayload::handle);
        registrar.playToServer(dev.livingcities.network.c2s.BusinessActionPayload.TYPE,
                dev.livingcities.network.c2s.BusinessActionPayload.STREAM_CODEC, dev.livingcities.network.c2s.BusinessActionPayload::handle);
        registrar.playToServer(dev.livingcities.network.c2s.FamilyActionPayload.TYPE,
                dev.livingcities.network.c2s.FamilyActionPayload.STREAM_CODEC, dev.livingcities.network.c2s.FamilyActionPayload::handle);
        registrar.playToServer(dev.livingcities.network.c2s.PhoneActionPayload.TYPE,
                dev.livingcities.network.c2s.PhoneActionPayload.STREAM_CODEC, dev.livingcities.network.c2s.PhoneActionPayload::handle);

        // Server -> client
        registrar.playToClient(ToastPayload.TYPE, ToastPayload.STREAM_CODEC, ToastPayload::handle);
        registrar.playToClient(BankSyncPayload.TYPE, BankSyncPayload.STREAM_CODEC, BankSyncPayload::handle);
        registrar.playToClient(FeedbackPayload.TYPE, FeedbackPayload.STREAM_CODEC, FeedbackPayload::handle);
        registrar.playToClient(DialogueStatePayload.TYPE, DialogueStatePayload.STREAM_CODEC, DialogueStatePayload::handle);
        registrar.playToClient(DialogueClosePayload.TYPE, DialogueClosePayload.STREAM_CODEC, DialogueClosePayload::handle);
        registrar.playToClient(QuestSyncPayload.TYPE, QuestSyncPayload.STREAM_CODEC, QuestSyncPayload::handle);
        registrar.playToClient(WaypointPayload.TYPE, WaypointPayload.STREAM_CODEC, WaypointPayload::handle);
        registrar.playToClient(CrimeStatusPayload.TYPE, CrimeStatusPayload.STREAM_CODEC, CrimeStatusPayload::handle);
        registrar.playToClient(JobSyncPayload.TYPE, JobSyncPayload.STREAM_CODEC, JobSyncPayload::handle);
        registrar.playToClient(JobCenterPayload.TYPE, JobCenterPayload.STREAM_CODEC, JobCenterPayload::handle);
        registrar.playToClient(OpenWorkScreenPayload.TYPE, OpenWorkScreenPayload.STREAM_CODEC, OpenWorkScreenPayload::handle);
        registrar.playToClient(dev.livingcities.network.s2c.RealEstatePayload.TYPE,
                dev.livingcities.network.s2c.RealEstatePayload.STREAM_CODEC, dev.livingcities.network.s2c.RealEstatePayload::handle);
        registrar.playToClient(dev.livingcities.network.s2c.PropertyPlanPayload.TYPE,
                dev.livingcities.network.s2c.PropertyPlanPayload.STREAM_CODEC, dev.livingcities.network.s2c.PropertyPlanPayload::handle);
        registrar.playToClient(dev.livingcities.network.s2c.PropertyOfferPayload.TYPE,
                dev.livingcities.network.s2c.PropertyOfferPayload.STREAM_CODEC, dev.livingcities.network.s2c.PropertyOfferPayload::handle);
        registrar.playToClient(dev.livingcities.network.s2c.FurnitureEditStatePayload.TYPE,
                dev.livingcities.network.s2c.FurnitureEditStatePayload.STREAM_CODEC, dev.livingcities.network.s2c.FurnitureEditStatePayload::handle);
        registrar.playToClient(dev.livingcities.network.s2c.FurnitureStorePayload.TYPE,
                dev.livingcities.network.s2c.FurnitureStorePayload.STREAM_CODEC, dev.livingcities.network.s2c.FurnitureStorePayload::handle);
        registrar.playToClient(dev.livingcities.network.s2c.BusinessStatePayload.TYPE,
                dev.livingcities.network.s2c.BusinessStatePayload.STREAM_CODEC, dev.livingcities.network.s2c.BusinessStatePayload::handle);
        registrar.playToClient(dev.livingcities.network.s2c.FamilyStatePayload.TYPE,
                dev.livingcities.network.s2c.FamilyStatePayload.STREAM_CODEC, dev.livingcities.network.s2c.FamilyStatePayload::handle);
        registrar.playToClient(dev.livingcities.network.s2c.PhoneStatePayload.TYPE,
                dev.livingcities.network.s2c.PhoneStatePayload.STREAM_CODEC, dev.livingcities.network.s2c.PhoneStatePayload::handle);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    /** Client-side only: sends a payload to the connected server. */
    public static void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }
}
