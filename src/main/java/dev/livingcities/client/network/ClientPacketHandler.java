package dev.livingcities.client.network;

import dev.livingcities.client.ClientBankCache;
import dev.livingcities.client.quest.ClientQuestCache;
import dev.livingcities.client.job.ClientJobCache;
import dev.livingcities.client.screen.DialogueScreen;
import dev.livingcities.client.screen.JobCenterScreen;
import dev.livingcities.client.screen.WorkScreen;
import dev.livingcities.network.s2c.JobCenterPayload;
import dev.livingcities.network.s2c.JobSyncPayload;
import dev.livingcities.network.s2c.OpenWorkScreenPayload;
import dev.livingcities.network.s2c.CrimeStatusPayload;
import dev.livingcities.network.s2c.DialogueClosePayload;
import dev.livingcities.network.s2c.DialogueStatePayload;
import dev.livingcities.network.s2c.QuestSyncPayload;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.client.screen.FeedbackReceiver;
import dev.livingcities.config.LCClientConfig;
import dev.livingcities.network.ClientPacketBridge;
import dev.livingcities.network.s2c.BankSyncPayload;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.network.s2c.ToastPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

/** Client implementation of {@link ClientPacketBridge}. All methods run on the client main thread. */
public final class ClientPacketHandler implements ClientPacketBridge {
    private static final SystemToast.SystemToastId TOAST_ID = new SystemToast.SystemToastId(4000L);

    @Override
    public void handleToast(ToastPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (LCClientConfig.HUD.useToasts.get()) {
            SystemToast.addOrUpdate(minecraft.getToasts(), TOAST_ID, payload.title(), payload.message());
        } else if (minecraft.player != null) {
            minecraft.player.displayClientMessage(
                    Component.empty().append(payload.title()).append(": ").append(payload.message()), false);
        }
    }

    @Override
    public void handleBankSync(BankSyncPayload payload) {
        ClientBankCache.update(payload);
    }

    @Override
    public void handleFeedback(FeedbackPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof FeedbackReceiver receiver) {
            receiver.showFeedback(payload.message(), payload.success());
        } else if (minecraft.player != null) {
            minecraft.player.displayClientMessage(payload.message().copy()
                    .withStyle(payload.success() ? ChatFormatting.GREEN : ChatFormatting.RED), true);
        }
    }

    @Override
    public void handleDialogueState(DialogueStatePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof DialogueScreen screen && screen.entityId() == payload.entityId()) {
            screen.update(payload);
        } else {
            minecraft.setScreen(new DialogueScreen(payload));
        }
    }

    @Override
    public void handleDialogueClose(DialogueClosePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof DialogueScreen screen && screen.entityId() == payload.entityId()) {
            screen.closeFromServer();
        }
    }

    @Override
    public void handleQuestSync(QuestSyncPayload payload) {
        ClientQuestCache.update(payload);
    }

    @Override
    public void handleWaypoint(WaypointPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            ClientQuestCache.setWaypoint(payload, minecraft.level.getGameTime());
        }
    }

    @Override
    public void handleCrimeStatus(CrimeStatusPayload payload) {
        ClientQuestCache.updateCrime(payload);
    }

    @Override
    public void handleJobSync(JobSyncPayload payload) {
        ClientJobCache.update(payload);
    }

    @Override
    public void handleOpenWorkScreen(OpenWorkScreenPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (minecraft.screen instanceof WorkScreen screen) {
            screen.closeWhenDeskDone(payload.closeWhenDone());
        } else if (minecraft.screen == null || minecraft.screen instanceof DialogueScreen) {
            WorkScreen screen = new WorkScreen();
            screen.closeWhenDeskDone(payload.closeWhenDone());
            minecraft.setScreen(screen);
        }
    }

    @Override
    public void handleJobCenter(JobCenterPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof JobCenterScreen screen) {
            screen.update(payload);
        } else {
            minecraft.setScreen(new JobCenterScreen(payload));
        }
    }

    @Override
    public void handleRealEstate(dev.livingcities.network.s2c.RealEstatePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof dev.livingcities.client.screen.RealEstateScreen screen) {
            screen.update(payload);
        } else if (payload.focus() >= 0) {
            minecraft.setScreen(new dev.livingcities.client.screen.RealEstateScreen(payload));
        }
    }

    @Override
    public void handlePropertyPlan(dev.livingcities.network.s2c.PropertyPlanPayload payload) {
        if (Minecraft.getInstance().screen instanceof dev.livingcities.client.screen.RealEstateScreen screen) {
            screen.updatePlan(payload);
        }
    }

    /** Another player offers a property: a yes/no question, then back to whatever screen was open. */
    @Override
    public void handlePropertyOffer(dev.livingcities.network.s2c.PropertyOfferPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        net.minecraft.client.gui.screens.Screen previous = minecraft.screen;
        minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(accepted -> {
            dev.livingcities.network.LCNetwork.sendToServer(dev.livingcities.network.c2s.PropertyActionPayload.of(accepted
                    ? dev.livingcities.network.c2s.PropertyActionPayload.Action.ACCEPT_OFFER
                    : dev.livingcities.network.c2s.PropertyActionPayload.Action.DECLINE_OFFER, payload.property()));
            minecraft.setScreen(previous instanceof net.minecraft.client.gui.screens.ConfirmScreen ? null : previous);
        }, net.minecraft.network.chat.Component.translatable(dev.livingcities.lang.LCLang.PROPERTY_OFFER_TITLE),
                net.minecraft.network.chat.Component.translatable(dev.livingcities.lang.LCLang.PROPERTY_OFFER_QUESTION, payload.seller(),
                        payload.label(), dev.livingcities.economy.Money.format(payload.price(), dev.livingcities.economy.Money.localStyle()))));
    }

    @Override
    public void handleFurnitureEditState(dev.livingcities.network.s2c.FurnitureEditStatePayload payload) {
        dev.livingcities.client.furniture.ClientHomeEdit.update(payload);
    }

    @Override
    public void handleFurnitureStore(dev.livingcities.network.s2c.FurnitureStorePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof dev.livingcities.client.furniture.FurnitureStoreScreen screen) {
            screen.update(payload);
        } else {
            minecraft.setScreen(new dev.livingcities.client.furniture.FurnitureStoreScreen(payload));
        }
    }

    @Override
    public void handleBusinessState(dev.livingcities.network.s2c.BusinessStatePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof dev.livingcities.client.screen.BusinessScreen screen) {
            screen.update(payload);
        } else if (payload.open()) {
            minecraft.setScreen(new dev.livingcities.client.screen.BusinessScreen(payload));
        }
    }

    @Override
    public void handleFamilyState(dev.livingcities.network.s2c.FamilyStatePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof dev.livingcities.client.screen.FamilyScreen screen) {
            screen.update(payload);
        } else if (payload.open()) {
            minecraft.setScreen(new dev.livingcities.client.screen.FamilyScreen(payload));
        }
    }

    @Override
    public void handlePhoneState(dev.livingcities.network.s2c.PhoneStatePayload payload) {
        dev.livingcities.client.phone.ClientPhone.handle(payload);
    }
}
