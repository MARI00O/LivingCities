package dev.livingcities.client.screen;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.client.citizen.CityWardrobe;
import dev.livingcities.citizen.Gender;
import dev.livingcities.economy.Money;
import dev.livingcities.family.FamilyNeed;
import dev.livingcities.family.FamilyRole;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.FamilyActionPayload;
import dev.livingcities.network.s2c.FamilyStatePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Family screen (default key U): the household (home, pantry, chores and every family member with their needs),
 * children (a baby or adoption), the wedding (guests, start, invitations from other players) and the friends of the
 * family (LAN players who may visit). Every change is a {@link FamilyActionPayload}; the server answers with fresh state.
 */
public class FamilyScreen extends Screen implements FeedbackReceiver {
    private static final int COLOR_FRAME = 0xFF6B4F62;
    private static final int COLOR_BODY = 0xFF261F25;
    private static final int COLOR_PANEL = 0xFF1A1519;
    private static final int COLOR_ROW = 0xFF231C22;
    private static final int COLOR_TITLE = 0xFFF5E6EF;
    private static final int COLOR_LABEL = 0xFFC4AABB;
    private static final int COLOR_MUTED = 0xFF8B6F80;
    private static final int COLOR_TEXT = 0xFFEEE2E9;
    private static final int COLOR_GOLD = 0xFFE8C15A;
    private static final int COLOR_LOVE = 0xFFF08FC3;
    private static final int COLOR_GOOD = 0xFF6FCF7F;
    private static final int COLOR_WARN = 0xFFE8A84A;
    private static final int COLOR_ERROR = 0xFFFF7070;

    private static final int WIDTH = 400;
    private static final int HEIGHT = 260;
    private static final int PANEL_TOP = 38;
    private static final int PANEL_BOTTOM = HEIGHT - 30;
    private static final int CONTENT_TOP = 42;
    private static final int MEMBER_ROW = 26;
    private static final int LIST_ROW = 16;
    private static final int MEMBERS_TOP = 52;
    private static final int CANDIDATES_TOP = 64;
    private static final int GUEST_COLUMNS = 3;
    private static final int GUEST_ROWS = 3;
    private static final int INVITATIONS_TOP = 116;
    private static final int FRIENDS_TOP = 12;
    private static final int FRIEND_ROWS = 5;
    private static final int VISIT_TOP = 104;

    private static final int TAB_HOME = 0;
    private static final int TAB_CHILDREN = 1;
    private static final int TAB_WEDDING = 2;
    private static final int TAB_FRIENDS = 3;
    private static final String[] TAB_KEYS = {LCLang.FAMILY_TAB_HOME, LCLang.FAMILY_TAB_CHILDREN, LCLang.FAMILY_TAB_WEDDING,
            LCLang.FAMILY_TAB_FRIENDS};
    private static final String[] PHASE_KEYS = {LCLang.FAMILY_PHASE_GATHER, LCLang.FAMILY_PHASE_VOWS, LCLang.FAMILY_PHASE_CELEBRATE};

    private FamilyStatePayload state;
    private int tab = TAB_HOME;
    private int scroll;
    private String layoutKey = "";
    private Component feedback = Component.empty();
    private boolean feedbackSuccess;
    private int left;
    private int top;

    public FamilyScreen(FamilyStatePayload state) {
        super(Component.translatable(LCLang.FAMILY_TITLE));
        this.state = state;
    }

    public void update(FamilyStatePayload payload) {
        this.state = payload;
        scroll = Mth.clamp(scroll, 0, maxScroll());
        if (!computeLayoutKey().equals(layoutKey)) {
            rebuildWidgets();
        }
    }

    @Override
    public void showFeedback(Component message, boolean success) {
        feedback = message;
        feedbackSuccess = success;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        LCNetwork.sendToServer(FamilyActionPayload.of(FamilyActionPayload.Action.CLOSE, 0, ""));
        super.removed();
    }

    private static void act(FamilyActionPayload.Action action, int a, String text) {
        LCNetwork.sendToServer(FamilyActionPayload.of(action, a, text));
    }

    private boolean married() {
        return state.members().stream().anyMatch(member -> member.role() == FamilyRole.SPOUSE.ordinal());
    }

    private boolean engaged() {
        return !state.fiance().getString().isEmpty();
    }

    private String computeLayoutKey() {
        StringBuilder key = new StringBuilder().append(tab).append('|').append(scroll).append('|').append(state.homes().size())
                .append(state.homeId()).append('|').append(state.autoGroceries()).append(state.chores()).append('|')
                .append(state.members().size()).append('|').append(state.babyDays() < 0).append(state.babyBlocker().getString().isEmpty())
                .append(state.childBlocker().getString().isEmpty()).append('|').append(state.candidates().size()).append('|')
                .append(engaged()).append(married()).append(state.weddingPhase()).append('|').append(state.players())
                .append(state.invited()).append('|').append(state.invitations().size()).append('|').append(state.friends().size());
        state.members().forEach(member -> key.append(',').append(member.entityId()));
        return key.toString();
    }

    // ------------------------------------------------------------------------------------------------ widgets

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        layoutKey = computeLayoutKey();
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(left + WIDTH - 8 - 60, top + HEIGHT - 24, 60, 18).build());
        int x = left + 12;
        int w = WIDTH - 24;
        int tabWidth = (WIDTH - 16 - 3 * 2) / TAB_KEYS.length;
        for (int i = 0; i < TAB_KEYS.length; i++) {
            int index = i;
            Button button = Button.builder(Component.translatable(TAB_KEYS[i]), b -> {
                tab = index;
                scroll = 0;
                rebuildWidgets();
            }).bounds(left + 8 + i * (tabWidth + 2), top + 18, tabWidth, 16).build();
            button.active = tab != i;
            addRenderableWidget(button);
        }
        int y = top + CONTENT_TOP;
        switch (tab) {
            case TAB_HOME -> initHome(x, y, w);
            case TAB_CHILDREN -> initChildren(x, y, w);
            case TAB_WEDDING -> initWedding(x, y, w);
            case TAB_FRIENDS -> initFriends(x, y, w);
            default -> {
            }
        }
    }

    private void initHome(int x, int y, int w) {
        if (!state.homes().isEmpty() && (state.homes().size() > 1 || state.homeId().isEmpty())) {
            addRenderableWidget(Button.builder(Component.translatable(LCLang.FAMILY_HOME_CHANGE), b -> act(FamilyActionPayload.Action.SET_HOME, 0, nextHome()))
                    .bounds(x + w - 96, y - 3, 96, 14).build());
        }
        int bw = (w - 6) / 4;
        int by = y + 24;
        Button buy = Button.builder(Component.translatable(LCLang.FAMILY_BUY_GROCERIES), b -> act(FamilyActionPayload.Action.BUY_GROCERIES, 0, ""))
                .bounds(x, by, bw, 16).build();
        buy.setTooltip(Tooltip.create(Component.translatable(LCLang.FAMILY_BUY_GROCERIES_TIP, Money.format(state.groceryPrice(), Money.localStyle()))));
        buy.active = !state.homeId().isEmpty();
        addRenderableWidget(buy);
        Button stock = Button.builder(Component.translatable(LCLang.FAMILY_STOCK), b -> act(FamilyActionPayload.Action.STOCK_PANTRY, 0, ""))
                .bounds(x + bw + 2, by, bw, 16).build();
        stock.setTooltip(Tooltip.create(Component.translatable(LCLang.FAMILY_STOCK_TIP)));
        addRenderableWidget(stock);
        Button auto = Button.builder(Component.translatable(LCLang.FAMILY_AUTO_GROCERIES, onOff(state.autoGroceries())),
                b -> act(FamilyActionPayload.Action.AUTO_GROCERIES, state.autoGroceries() ? 0 : 1, "")).bounds(x + 2 * (bw + 2), by, bw, 16).build();
        auto.setTooltip(Tooltip.create(Component.translatable(LCLang.FAMILY_AUTO_GROCERIES_TIP)));
        addRenderableWidget(auto);
        Button chores = Button.builder(Component.translatable(LCLang.FAMILY_CHORES, onOff(state.chores())),
                b -> act(FamilyActionPayload.Action.CHORES, state.chores() ? 0 : 1, "")).bounds(x + 3 * (bw + 2), by, bw, 16).build();
        chores.setTooltip(Tooltip.create(Component.translatable(LCLang.FAMILY_CHORES_TIP)));
        addRenderableWidget(chores);
        int listY = top + CONTENT_TOP + MEMBERS_TOP;
        int rows = visibleMembers();
        for (int i = 0; i < rows && scroll + i < state.members().size(); i++) {
            int index = scroll + i;
            Button find = Button.builder(Component.translatable(LCLang.FAMILY_FIND), b -> act(FamilyActionPayload.Action.WAYPOINT, index, ""))
                    .bounds(x + w - 46, listY + i * MEMBER_ROW + 5, 44, 14).build();
            find.setTooltip(Tooltip.create(Component.translatable(LCLang.FAMILY_FIND_TIP)));
            addRenderableWidget(find);
        }
    }

    private String nextHome() {
        List<FamilyStatePayload.Home> homes = state.homes();
        for (int i = 0; i < homes.size(); i++) {
            if (homes.get(i).id().equals(state.homeId())) {
                return homes.get((i + 1) % homes.size()).id();
            }
        }
        return homes.get(0).id();
    }

    private void initChildren(int x, int y, int w) {
        if (state.babyDays() < 0) {
            Button baby = Button.builder(Component.translatable(LCLang.FAMILY_HAVE_BABY), b -> act(FamilyActionPayload.Action.HAVE_BABY, 0, ""))
                    .bounds(x, y + 12, 120, 16).build();
            baby.active = state.babyBlocker().getString().isEmpty();
            baby.setTooltip(Tooltip.create(Component.translatable(LCLang.FAMILY_BABY_HINT)));
            addRenderableWidget(baby);
        }
        boolean canAdopt = state.childBlocker().getString().isEmpty();
        int listY = y + CANDIDATES_TOP;
        for (int i = 0; i < visibleCandidates() && scroll + i < state.candidates().size(); i++) {
            int index = scroll + i;
            Button adopt = Button.builder(Component.translatable(LCLang.FAMILY_ADOPT), b -> act(FamilyActionPayload.Action.ADOPT, index, ""))
                    .bounds(x + w - 80, listY + i * LIST_ROW, 80, 14).build();
            adopt.active = canAdopt;
            addRenderableWidget(adopt);
        }
    }

    private void initWedding(int x, int y, int w) {
        if (engaged() && !married()) {
            List<String> players = state.players();
            int bw = (w - (GUEST_COLUMNS - 1) * 4) / GUEST_COLUMNS;
            for (int i = 0; i < players.size() && i < GUEST_COLUMNS * GUEST_ROWS; i++) {
                String name = players.get(i);
                boolean invited = state.invited().contains(name);
                Button guest = Button.builder(Component.literal((invited ? "✔ " : "+ ") + name),
                                b -> act(FamilyActionPayload.Action.WEDDING_INVITE, 0, name))
                        .bounds(x + (i % GUEST_COLUMNS) * (bw + 4), y + 38 + (i / GUEST_COLUMNS) * 16, bw, 14).build();
                guest.setTooltip(Tooltip.create(Component.translatable(LCLang.FAMILY_GUEST_TIP)));
                guest.active = state.weddingPhase() < 0;
                addRenderableWidget(guest);
            }
            if (state.weddingPhase() < 0) {
                Button start = Button.builder(Component.translatable(LCLang.FAMILY_START_WEDDING), b -> {
                    act(FamilyActionPayload.Action.WEDDING_START, 0, "");
                    onClose();
                }).bounds(x, y + 90, 160, 16).build();
                start.setTooltip(Tooltip.create(Component.translatable(LCLang.FAMILY_START_WEDDING_TIP)));
                addRenderableWidget(start);
            } else {
                addRenderableWidget(Button.builder(Component.translatable(LCLang.FAMILY_CANCEL_WEDDING),
                        b -> act(FamilyActionPayload.Action.WEDDING_CANCEL, 0, "")).bounds(x + w - 120, y + 90, 120, 16).build());
            }
        }
        List<FamilyStatePayload.Invitation> invitations = state.invitations();
        int rows = Math.max(0, (top + PANEL_BOTTOM - 4 - (y + INVITATIONS_TOP + 12)) / LIST_ROW);
        for (int i = 0; i < invitations.size() && i < rows; i++) {
            FamilyStatePayload.Invitation invitation = invitations.get(i);
            addRenderableWidget(Button.builder(Component.translatable(LCLang.FAMILY_JOIN), b -> {
                act(FamilyActionPayload.Action.WEDDING_JOIN, 0, invitation.owner());
                onClose();
            }).bounds(x + w - 100, y + INVITATIONS_TOP + 12 + i * LIST_ROW, 100, 14).build());
        }
    }

    private void initFriends(int x, int y, int w) {
        List<FamilyStatePayload.Friend> friends = state.friends();
        for (int i = 0; i < FRIEND_ROWS && scroll + i < friends.size(); i++) {
            FamilyStatePayload.Friend friend = friends.get(scroll + i);
            addRenderableWidget(Button.builder(Component.translatable(LCLang.FAMILY_FORGET),
                    b -> act(FamilyActionPayload.Action.FORGET_FRIEND, 0, friend.uuid())).bounds(x + w - 70, y + FRIENDS_TOP + i * LIST_ROW, 70, 14).build());
        }
        List<String> players = state.players();
        int bw = (w - (GUEST_COLUMNS - 1) * 4) / GUEST_COLUMNS;
        for (int i = 0; i < players.size() && i < GUEST_COLUMNS * 2; i++) {
            String name = players.get(i);
            Button invite = Button.builder(Component.translatable(LCLang.FAMILY_INVITE_VISIT, name),
                            b -> act(FamilyActionPayload.Action.INVITE_VISIT, 0, name))
                    .bounds(x + (i % GUEST_COLUMNS) * (bw + 4), y + VISIT_TOP + 12 + (i / GUEST_COLUMNS) * 16, bw, 14).build();
            invite.setTooltip(Tooltip.create(Component.translatable(LCLang.FAMILY_INVITE_VISIT_TIP)));
            invite.active = !state.homeId().isEmpty();
            addRenderableWidget(invite);
        }
    }

    private static Component onOff(boolean on) {
        return on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
    }

    private int visibleMembers() {
        return Math.max(1, (PANEL_BOTTOM - 2 - CONTENT_TOP - MEMBERS_TOP) / MEMBER_ROW);
    }

    private int visibleCandidates() {
        return Math.max(1, (PANEL_BOTTOM - 4 - CONTENT_TOP - CANDIDATES_TOP) / LIST_ROW);
    }

    private int maxScroll() {
        return switch (tab) {
            case TAB_HOME -> Math.max(0, state.members().size() - visibleMembers());
            case TAB_CHILDREN -> Math.max(0, state.candidates().size() - visibleCandidates());
            case TAB_FRIENDS -> Math.max(0, state.friends().size() - FRIEND_ROWS);
            default -> 0;
        };
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int next = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
        if (next != scroll) {
            scroll = next;
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ------------------------------------------------------------------------------------------------ rendering

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, COLOR_FRAME);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, COLOR_BODY);
        graphics.fill(left + 8, top + PANEL_TOP, left + WIDTH - 8, top + PANEL_BOTTOM, COLOR_PANEL);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title, left + 8, top + 6, COLOR_TITLE, false);
        String owner = font.plainSubstrByWidth(state.ownerName(), 160);
        graphics.drawString(font, owner, left + WIDTH - 8 - font.width(owner), top + 6, COLOR_MUTED, false);
        int x = left + 12;
        int w = WIDTH - 24;
        int y = top + CONTENT_TOP;
        int bottom = top + PANEL_BOTTOM - 2;
        switch (tab) {
            case TAB_HOME -> renderHome(graphics, x, y, w, bottom, mouseX, mouseY);
            case TAB_CHILDREN -> renderChildren(graphics, x, y, w, bottom);
            case TAB_WEDDING -> renderWedding(graphics, x, y, w, bottom);
            case TAB_FRIENDS -> renderFriends(graphics, x, y, w, bottom);
            default -> {
            }
        }
        if (!feedback.getString().isEmpty()) {
            List<FormattedCharSequence> lines = font.split(feedback, WIDTH - 90);
            if (!lines.isEmpty()) {
                graphics.drawString(font, lines.get(0), left + 8, top + PANEL_BOTTOM + 8, feedbackSuccess ? COLOR_GOOD : COLOR_ERROR, false);
            }
        }
    }

    private void renderHome(GuiGraphics graphics, int x, int y, int w, int bottom, int mouseX, int mouseY) {
        Component home = state.homeId().isEmpty() ? Component.translatable(LCLang.FAMILY_HOME_NONE)
                : Component.translatable(LCLang.FAMILY_HOME_LABEL, state.home());
        graphics.drawString(font, font.substrByWidth(home, w - 102).getString(), x, y, state.homeId().isEmpty() ? COLOR_WARN : COLOR_TEXT, false);
        int pantryColor = state.pantry() < state.dailyFood() ? COLOR_ERROR : state.pantry() < state.dailyFood() * 2 ? COLOR_WARN : COLOR_LABEL;
        graphics.drawString(font, Component.translatable(LCLang.FAMILY_PANTRY, state.pantry(), state.maxPantry(), state.dailyFood()),
                x, y + 12, pantryColor, false);
        int listY = y + MEMBERS_TOP;
        if (state.members().isEmpty()) {
            wrap(graphics, Component.translatable(engaged() ? LCLang.FAMILY_MEMBERS_ENGAGED : LCLang.FAMILY_MEMBERS_EMPTY, state.fiance()),
                    x, listY, w, COLOR_MUTED, bottom);
            return;
        }
        for (int i = 0; i < visibleMembers() && scroll + i < state.members().size(); i++) {
            renderMember(graphics, state.members().get(scroll + i), x, listY + i * MEMBER_ROW, w, mouseX, mouseY);
        }
        if (maxScroll() > 0) {
            String more = (scroll + 1) + "-" + Math.min(state.members().size(), scroll + visibleMembers()) + " / " + state.members().size();
            graphics.drawString(font, more, x + w - font.width(more), y + MEMBERS_TOP - 10, COLOR_MUTED, false);
        }
    }

    private void renderMember(GuiGraphics graphics, FamilyStatePayload.Member member, int x, int y, int w, int mouseX, int mouseY) {
        graphics.fill(x - 2, y, x + w + 2, y + MEMBER_ROW - 2, COLOR_ROW);
        renderPortrait(graphics, member.entityId(), member.appearance(), member.gender(), member.age(), x, y + 1, mouseX, mouseY);
        int tx = x + 26;
        FamilyRole role = FamilyRole.byOrdinal(member.role());
        graphics.drawString(font, font.plainSubstrByWidth(member.name().getString(), 120), tx, y + 3, role == FamilyRole.SPOUSE ? COLOR_LOVE : COLOR_GOLD, false);
        MutableComponent info = Component.translatable(LCLang.FAMILY_MEMBER_INFO, role.component(), member.age());
        if (member.adopted()) {
            info.append(" ").append(Component.translatable(LCLang.FAMILY_ADOPTED_TAG));
        }
        graphics.drawString(font, font.substrByWidth(info, 130).getString(), tx + 124, y + 3, COLOR_LABEL, false);
        Component activity = member.school() && member.activity().getString().equals(
                dev.livingcities.citizen.CitizenActivity.WORKING.component().getString())
                ? Component.translatable(LCLang.FAMILY_AT_SCHOOL) : member.activity();
        String activityText = font.plainSubstrByWidth(activity.getString(), w - 26 - 124 - 130 - 50);
        graphics.drawString(font, activityText, x + w - 50 - font.width(activityText), y + 3, COLOR_MUTED, false);
        int nx = tx;
        for (FamilyNeed need : FamilyNeed.values()) {
            int value = switch (need) {
                case FOOD -> member.food();
                case FUN -> member.fun();
                case ATTENTION -> member.attention();
            };
            Component text = Component.empty().append(need.component()).append(" " + value);
            graphics.drawString(font, text, nx, y + 14, needColor(value), false);
            nx += font.width(text) + 10;
        }
        Component mood = Component.translatable(LCLang.FAMILY_MOOD, member.mood());
        graphics.drawString(font, mood, nx, y + 14, needColor(member.mood()), false);
    }

    private static int needColor(int value) {
        return value < FamilyNeed.LOW ? COLOR_ERROR : value < 60 ? COLOR_WARN : COLOR_GOOD;
    }

    /** The loaded entity when possible, otherwise the same head from the shared wardrobe. */
    private void renderPortrait(GuiGraphics graphics, int entityId, long appearance, int gender, int age, int x, int y, int mouseX, int mouseY) {
        graphics.fill(x, y, x + 22, y + 22, COLOR_PANEL);
        if (entityId >= 0 && minecraft != null && minecraft.level != null && minecraft.level.getEntity(entityId) instanceof LivingEntity entity) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x, y, x + 22, y + 22, 10, 0.0625F, mouseX, mouseY, entity);
            return;
        }
        CityWardrobe.portrait(graphics, appearance, AgeGroup.ofAge(age).ordinal() * 2 + gender, x + 1, y + 1, 20);
    }

    private void renderChildren(GuiGraphics graphics, int x, int y, int w, int bottom) {
        long children = state.members().stream().filter(member -> member.role() == FamilyRole.CHILD.ordinal()).count();
        graphics.drawString(font, Component.translatable(LCLang.FAMILY_CHILDREN_COUNT, children, state.maxChildren()), x, y, COLOR_TITLE, false);
        if (state.babyDays() >= 0) {
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_BABY_DAYS, state.babyDays()), x, y + 16, COLOR_LOVE, false);
        } else if (!state.babyBlocker().getString().isEmpty()) {
            wrap(graphics, state.babyBlocker(), x + 126, y + 12, w - 126, COLOR_MUTED, y + 34);
        }
        graphics.drawString(font, Component.translatable(LCLang.FAMILY_ADOPTION_HEADER, Money.format(state.adoptionFee(), Money.localStyle())),
                x, y + 38, COLOR_TITLE, false);
        if (!state.childBlocker().getString().isEmpty()) {
            graphics.drawString(font, font.substrByWidth(state.childBlocker(), w).getString(), x, y + 50, COLOR_WARN, false);
        }
        int listY = y + CANDIDATES_TOP;
        if (state.candidates().isEmpty()) {
            wrap(graphics, Component.translatable(LCLang.FAMILY_CANDIDATES_EMPTY), x, listY + 2, w, COLOR_MUTED, bottom);
            return;
        }
        for (int i = 0; i < visibleCandidates() && scroll + i < state.candidates().size(); i++) {
            FamilyStatePayload.Candidate candidate = state.candidates().get(scroll + i);
            int ry = listY + i * LIST_ROW;
            CityWardrobe.portrait(graphics, candidate.appearance(), AgeGroup.ofAge(candidate.age()).ordinal() * 2 + candidate.gender(), x, ry + 1, 11);
            graphics.drawString(font, font.plainSubstrByWidth(candidate.name().getString(), 130), x + 16, ry + 3, COLOR_GOLD, false);
            Gender gender = candidate.gender() == 1 ? Gender.FEMALE : Gender.MALE;
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_MEMBER_INFO, gender.component(), candidate.age()),
                    x + 150, ry + 3, COLOR_LABEL, false);
        }
    }

    private void renderWedding(GuiGraphics graphics, int x, int y, int w, int bottom) {
        FamilyStatePayload.Member spouse = state.members().stream().filter(member -> member.role() == FamilyRole.SPOUSE.ordinal())
                .findFirst().orElse(null);
        if (spouse != null) {
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_MARRIED_TO, spouse.name()), x, y, COLOR_LOVE, false);
        } else if (engaged()) {
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_ENGAGED_TO, state.fiance()), x, y, COLOR_LOVE, false);
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_WEDDING_COST, Money.format(state.weddingCost(), Money.localStyle())),
                    x, y + 12, COLOR_LABEL, false);
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_GUESTS), x, y + 26, COLOR_TITLE, false);
            if (state.players().isEmpty()) {
                graphics.drawString(font, Component.translatable(LCLang.FAMILY_NO_PLAYERS), x, y + 40, COLOR_MUTED, false);
            }
            if (state.weddingPhase() >= 0) {
                Component phase = Component.translatable(PHASE_KEYS[Mth.clamp(state.weddingPhase(), 0, PHASE_KEYS.length - 1)]);
                graphics.drawString(font, Component.translatable(LCLang.FAMILY_WEDDING_RUNNING, phase), x, y + 94, COLOR_GOLD, false);
            }
        } else {
            wrap(graphics, Component.translatable(LCLang.FAMILY_WEDDING_NONE), x, y, w, COLOR_MUTED, y + INVITATIONS_TOP - 4);
        }
        graphics.drawString(font, Component.translatable(LCLang.FAMILY_INVITATIONS), x, y + INVITATIONS_TOP, COLOR_TITLE, false);
        if (state.invitations().isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_INVITATIONS_EMPTY), x, y + INVITATIONS_TOP + 14, COLOR_MUTED, false);
        }
        for (int i = 0; i < state.invitations().size(); i++) {
            int ry = y + INVITATIONS_TOP + 12 + i * LIST_ROW;
            if (ry + 12 > bottom) {
                break;
            }
            FamilyStatePayload.Invitation invitation = state.invitations().get(i);
            Component phase = Component.translatable(PHASE_KEYS[Mth.clamp(invitation.phase(), 0, PHASE_KEYS.length - 1)]);
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_INVITATION_ENTRY, invitation.ownerName(), phase), x, ry + 3, COLOR_TEXT, false);
        }
    }

    private void renderFriends(GuiGraphics graphics, int x, int y, int w, int bottom) {
        graphics.drawString(font, Component.translatable(LCLang.FAMILY_FRIENDS_HEADER), x, y, COLOR_TITLE, false);
        List<FamilyStatePayload.Friend> friends = state.friends();
        if (friends.isEmpty()) {
            wrap(graphics, Component.translatable(LCLang.FAMILY_FRIENDS_EMPTY), x, y + FRIENDS_TOP + 3, w, COLOR_MUTED, y + VISIT_TOP - 4);
        }
        for (int i = 0; i < FRIEND_ROWS && scroll + i < friends.size(); i++) {
            FamilyStatePayload.Friend friend = friends.get(scroll + i);
            int ry = y + FRIENDS_TOP + i * LIST_ROW;
            graphics.drawString(font, font.plainSubstrByWidth(friend.name(), 120), x, ry + 3, COLOR_GOLD, false);
            graphics.drawString(font, Component.translatable(friend.online() ? LCLang.FAMILY_FRIEND_ONLINE : LCLang.FAMILY_FRIEND_OFFLINE),
                    x + 126, ry + 3, friend.online() ? COLOR_GOOD : COLOR_MUTED, false);
            if (friend.visitDays() >= 0) {
                graphics.drawString(font, Component.translatable(LCLang.FAMILY_FRIEND_VISIT, friend.visitDays()), x + 190, ry + 3, COLOR_LABEL, false);
            }
        }
        graphics.drawString(font, Component.translatable(LCLang.FAMILY_INVITE_HEADER), x, y + VISIT_TOP, COLOR_TITLE, false);
        if (state.players().isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_NO_PLAYERS), x, y + VISIT_TOP + 14, COLOR_MUTED, false);
        } else if (state.homeId().isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.FAMILY_HOME_NONE), x, y + VISIT_TOP + 48, COLOR_WARN, false);
        }
    }

    private int wrap(GuiGraphics graphics, Component text, int x, int y, int width, int color, int bottom) {
        for (FormattedCharSequence line : font.split(text, width)) {
            if (y + 9 > bottom) {
                break;
            }
            graphics.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
