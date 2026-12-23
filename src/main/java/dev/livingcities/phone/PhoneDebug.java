package dev.livingcities.phone;

import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.quest.QuestService;
import dev.livingcities.registry.LCItems;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.SocialService;
import dev.livingcities.time.GameCalendar;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Operator helpers behind {@code /lc phone …} (testing without waiting). */
public final class PhoneDebug {
    private PhoneDebug() {
    }

    public static List<String> status(ServerPlayer player) {
        List<String> lines = new ArrayList<>();
        PhoneProfile profile = PhoneService.profile(player);
        ItemStack phone = PhoneService.findPhone(player);
        if (phone.isEmpty()) {
            lines.add("No phone in the inventory.");
        } else {
            PhoneState state = SmartphoneItem.state(phone);
            PhoneCase phoneCase = PhoneCase.byOrdinal(state.phoneCase());
            lines.add("Phone: " + PhoneService.tierOf(phone).id() + ", battery " + state.percent() + "%, case "
                    + (phoneCase == null ? "none" : phoneCase.id()));
        }
        lines.add("Number " + profile.number + ", " + profile.threads.size() + " conversations (" + profile.unreadMessages()
                + " unread), " + profile.calls.size() + " calls, " + profile.pins.size() + " pins");
        lines.add("Orders on the way: " + profile.orders.size() + ", meetings: " + profile.meetups.size()
                + ", sharing location with " + profile.sharingWith.size() + " player(s)");
        PhoneCalls.Session call = PhoneCalls.session(player.getUUID());
        if (call != null) {
            lines.add("In a call with " + call.key() + " (state " + call.state() + ")");
        }
        return lines;
    }

    public static void give(ServerPlayer player, PhoneTier tier) {
        ItemStack stack = new ItemStack(switch (tier) {
            case LITE -> LCItems.SMARTPHONE_LITE.get();
            case PLUS -> LCItems.SMARTPHONE_PLUS.get();
            case PRO -> LCItems.SMARTPHONE_PRO.get();
        });
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** Sets the battery of the phone the player uses; returns false without a phone. */
    public static boolean charge(ServerPlayer player, int percent) {
        ItemStack phone = PhoneService.findPhone(player);
        if (phone.isEmpty()) {
            return false;
        }
        SmartphoneItem.setState(phone, SmartphoneItem.state(phone).withCharge(percent * 10));
        return true;
    }

    /**
     * The best friend among known citizens texts the player now: {@code chat}, {@code quest} or {@code invite}.
     * Returns the citizen's name, or {@code null} if the player knows nobody.
     */
    @Nullable
    public static Component text(ServerPlayer player, String kind) {
        MinecraftServer server = player.server;
        CitizenRecord best = null;
        int friendship = Integer.MIN_VALUE;
        for (Map.Entry<CitizenId, RelationshipData> entry : SocialService.data(server).relationshipsOf(player.getUUID()).entrySet()) {
            CitizenRecord record = CitizenManager.get(server, entry.getKey()).orElse(null);
            if (record != null && PhoneContacts.knows(player, record) && !record.temporary() && !record.passerby()
                    && entry.getValue().friendship() > friendship) {
                friendship = entry.getValue().friendship();
                best = record;
            }
        }
        if (best == null) {
            return null;
        }
        long now = server.overworld().getGameTime();
        PhoneProfile profile = PhoneService.profile(player);
        String key = PhoneContacts.citizenKey(best.id());
        Component title = dev.livingcities.dialogue.DialogueService.nameOf(server, best, player);
        switch (kind) {
            case "quest" -> {
                ResourceLocation quest = QuestService.remoteOffer(player, best, player.getRandom());
                if (quest != null) {
                    PhoneMessages.questOffer(player, best, quest);
                } else {
                    PhoneMessages.deliver(server, profile, key, title, PhoneMessage.text(now, false,
                            Component.translatable(LCPhoneLang.CALL_HELP_NONE)));
                }
            }
            case "invite" -> {
                PhoneCalls.Meeting place = PhoneCalls.meetingPlace(server, best);
                if (place != null) {
                    long start = now + 600L;
                    PhoneMessages.deliver(server, profile, key, title, new PhoneMessage(now, false,
                            Component.translatable(LCPhoneLang.MSG_INVITE, place.label()), PhoneMessage.Kind.INVITE,
                            place.pos().getX() + "," + place.pos().getY() + "," + place.pos().getZ() + "," + start + ","
                                    + (start + dev.livingcities.config.LCGameplayConfig.PHONE.meetupWindowTicks.get()), PhoneMessage.OPEN));
                }
            }
            default -> PhoneMessages.deliver(server, profile, key, title, PhoneMessage.text(now, false,
                    Component.translatable(LCPhoneLang.pick(LCPhoneLang.MSG_SMALLTALK, player.getRandom()), player.getGameProfile().getName())));
        }
        return title;
    }

    /** Generates today's city news again. */
    public static void news(MinecraftServer server) {
        PhoneService.data(server).setNewsDay(-1L);
        PhoneNews.onNewDay(server, GameCalendar.day(server));
    }

    /** Makes every order of the player due now; returns how many. */
    public static int deliverNow(ServerPlayer player) {
        PhoneProfile profile = PhoneService.profile(player);
        long now = player.server.overworld().getGameTime();
        List<PhoneProfile.Order> orders = List.copyOf(profile.orders);
        profile.orders.clear();
        for (PhoneProfile.Order order : orders) {
            PhoneProfile.Order due = new PhoneProfile.Order(order.id, order.items, order.mode, order.property, now, order.total);
            profile.orders.add(due);
        }
        return orders.size();
    }
}
