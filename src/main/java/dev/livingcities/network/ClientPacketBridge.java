package dev.livingcities.network;

import dev.livingcities.network.s2c.BankSyncPayload;
import dev.livingcities.network.s2c.CrimeStatusPayload;
import dev.livingcities.network.s2c.DialogueClosePayload;
import dev.livingcities.network.s2c.DialogueStatePayload;
import dev.livingcities.network.s2c.QuestSyncPayload;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.network.s2c.JobCenterPayload;
import dev.livingcities.network.s2c.JobSyncPayload;
import dev.livingcities.network.s2c.OpenWorkScreenPayload;
import dev.livingcities.network.s2c.ToastPayload;

/**
 * Side-safe bridge from common client-bound payload handlers to client code.
 * <p>
 * The client mod entry point installs the real implementation. On a dedicated server the default
 * implementation is kept; it is never called because client-bound payloads are never received there.
 */
public interface ClientPacketBridge {
    void handleToast(ToastPayload payload);

    void handleBankSync(BankSyncPayload payload);

    void handleFeedback(FeedbackPayload payload);

    void handleDialogueState(DialogueStatePayload payload);

    void handleDialogueClose(DialogueClosePayload payload);

    void handleQuestSync(QuestSyncPayload payload);

    void handleWaypoint(WaypointPayload payload);

    void handleCrimeStatus(CrimeStatusPayload payload);

    void handleJobSync(JobSyncPayload payload);

    void handleJobCenter(JobCenterPayload payload);

    void handleOpenWorkScreen(OpenWorkScreenPayload payload);

    void handleRealEstate(dev.livingcities.network.s2c.RealEstatePayload payload);

    void handlePropertyPlan(dev.livingcities.network.s2c.PropertyPlanPayload payload);

    void handlePropertyOffer(dev.livingcities.network.s2c.PropertyOfferPayload payload);

    void handleFurnitureEditState(dev.livingcities.network.s2c.FurnitureEditStatePayload payload);

    void handleFurnitureStore(dev.livingcities.network.s2c.FurnitureStorePayload payload);

    void handleBusinessState(dev.livingcities.network.s2c.BusinessStatePayload payload);

    void handleFamilyState(dev.livingcities.network.s2c.FamilyStatePayload payload);

    void handlePhoneState(dev.livingcities.network.s2c.PhoneStatePayload payload);

    static ClientPacketBridge get() {
        return Holder.instance;
    }

    static void install(ClientPacketBridge bridge) {
        Holder.instance = bridge;
    }

    final class Holder {
        private static volatile ClientPacketBridge instance = new ServerSide();

        private Holder() {
        }
    }

    /** Implementation present on dedicated servers. Receiving a client-bound payload there is a programming error. */
    final class ServerSide implements ClientPacketBridge {
        @Override
        public void handleToast(ToastPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleBankSync(BankSyncPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleFeedback(FeedbackPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleDialogueState(DialogueStatePayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleDialogueClose(DialogueClosePayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleQuestSync(QuestSyncPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleWaypoint(WaypointPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleCrimeStatus(CrimeStatusPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleJobSync(JobSyncPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleJobCenter(JobCenterPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleOpenWorkScreen(OpenWorkScreenPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleRealEstate(dev.livingcities.network.s2c.RealEstatePayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handlePropertyPlan(dev.livingcities.network.s2c.PropertyPlanPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handlePropertyOffer(dev.livingcities.network.s2c.PropertyOfferPayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleFurnitureEditState(dev.livingcities.network.s2c.FurnitureEditStatePayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleFurnitureStore(dev.livingcities.network.s2c.FurnitureStorePayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleBusinessState(dev.livingcities.network.s2c.BusinessStatePayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handleFamilyState(dev.livingcities.network.s2c.FamilyStatePayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        @Override
        public void handlePhoneState(dev.livingcities.network.s2c.PhoneStatePayload payload) {
            throw unexpected(payload.type().id().toString());
        }

        private static IllegalStateException unexpected(String id) {
            return new IllegalStateException("Client-bound payload handled without a client: " + id);
        }
    }
}
