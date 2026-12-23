package dev.livingcities.client.screen;

import dev.livingcities.client.quest.ClientQuestCache;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.QuestActionPayload;
import dev.livingcities.network.s2c.QuestSyncPayload;
import dev.livingcities.quest.QuestStage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Quest log (default key J): active quests with details, tracking, sharing with nearby friends, leaving or
 * abandoning, open invitations, reputation in the current city and the unpaid fine.
 */
public class QuestLogScreen extends Screen {
    private static final int COLOR_FRAME = 0xFF6B4F35;
    private static final int COLOR_BODY = 0xFF2E261F;
    private static final int COLOR_PANEL = 0xFF1F1A15;
    private static final int COLOR_SELECTED = 0xFF3D3227;
    private static final int COLOR_HOVER = 0xFF2B241D;
    private static final int COLOR_TITLE = 0xFFF2E6D0;
    private static final int COLOR_LABEL = 0xFFC2B49C;
    private static final int COLOR_MUTED = 0xFF7D705E;
    private static final int COLOR_TEXT = 0xFFEDE3D1;
    private static final int COLOR_GOLD = 0xFFE8C15A;
    private static final int COLOR_GOOD = 0xFF6FCF7F;
    private static final int COLOR_ERROR = 0xFFFF7070;
    private static final int COLOR_INVITE = 0xFF8FC3F0;

    private static final int WIDTH = 380;
    private static final int HEIGHT = 236;
    private static final int LIST_WIDTH = 138;
    private static final int ROW_HEIGHT = 14;
    private static final int LIST_TOP = 34;

    @Nullable
    private UUID selectedQuest;
    @Nullable
    private UUID selectedInvite;
    private boolean confirmAbandon;
    private int seenRevision = -1;
    private int left;
    private int top;

    public QuestLogScreen() {
        super(Component.translatable(LCLang.QUEST_LOG_TITLE));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private QuestSyncPayload data() {
        return ClientQuestCache.quests();
    }

    private Optional<QuestSyncPayload.QuestView> quest() {
        return selectedQuest == null ? Optional.empty() : ClientQuestCache.quest(selectedQuest);
    }

    private Optional<QuestSyncPayload.InviteView> invite() {
        return selectedInvite == null ? Optional.empty()
                : data().invites().stream().filter(i -> i.id().equals(selectedInvite)).findFirst();
    }

    private void validateSelection() {
        if (quest().isEmpty()) {
            selectedQuest = null;
        }
        if (invite().isEmpty()) {
            selectedInvite = null;
        }
        if (selectedQuest == null && selectedInvite == null) {
            QuestSyncPayload data = data();
            if (data.tracked().isPresent() && ClientQuestCache.quest(data.tracked().get()).isPresent()) {
                selectedQuest = data.tracked().get();
            } else if (!data.quests().isEmpty()) {
                selectedQuest = data.quests().get(0).id();
            } else if (!data.invites().isEmpty()) {
                selectedInvite = data.invites().get(0).id();
            }
        }
    }

    private void act(QuestActionPayload.Action action, UUID id) {
        LCNetwork.sendToServer(new QuestActionPayload(action, id));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        seenRevision = ClientQuestCache.revision();
        validateSelection();
        int buttonY = top + HEIGHT - 50;
        int x = left + LIST_WIDTH + 16;
        int buttonWidth = 70;
        Optional<QuestSyncPayload.QuestView> quest = quest();
        Optional<QuestSyncPayload.InviteView> invite = invite();
        if (quest.isPresent()) {
            UUID id = quest.get().id();
            boolean tracked = data().tracked().filter(id::equals).isPresent();
            addRenderableWidget(Button.builder(Component.translatable(tracked ? LCLang.QUEST_LOG_UNTRACK : LCLang.QUEST_LOG_TRACK),
                    b -> act(tracked ? QuestActionPayload.Action.UNTRACK : QuestActionPayload.Action.TRACK, id))
                    .bounds(x, buttonY, buttonWidth, 18).build());
            addRenderableWidget(Button.builder(Component.translatable(LCLang.QUEST_LOG_SHARE),
                    b -> act(QuestActionPayload.Action.SHARE, id)).bounds(x + buttonWidth + 4, buttonY, buttonWidth, 18).build());
            Component abandon = Component.translatable(confirmAbandon ? LCLang.QUEST_LOG_CONFIRM
                    : quest.get().owner() ? LCLang.QUEST_LOG_ABANDON : LCLang.QUEST_LOG_LEAVE);
            addRenderableWidget(Button.builder(abandon, b -> {
                if (confirmAbandon) {
                    act(QuestActionPayload.Action.ABANDON, id);
                    confirmAbandon = false;
                } else {
                    confirmAbandon = true;
                }
                rebuildWidgets();
            }).bounds(x + (buttonWidth + 4) * 2, buttonY, buttonWidth, 18).build());
        } else if (invite.isPresent()) {
            UUID id = invite.get().id();
            addRenderableWidget(Button.builder(Component.translatable(LCLang.DIALOGUE_ACCEPT),
                    b -> act(QuestActionPayload.Action.ACCEPT_INVITE, id)).bounds(x, buttonY, buttonWidth, 18).build());
            addRenderableWidget(Button.builder(Component.translatable(LCLang.DIALOGUE_DECLINE),
                    b -> act(QuestActionPayload.Action.DECLINE_INVITE, id)).bounds(x + buttonWidth + 4, buttonY, buttonWidth, 18).build());
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(left + WIDTH - 8 - 70, top + HEIGHT - 26, 70, 18).build());
    }

    @Override
    public void tick() {
        if (ClientQuestCache.revision() != seenRevision) {
            rebuildWidgets();
        }
    }

    /** Rows of the list: quests, then invitations (index ≥ quest count). */
    private int rowAt(double mouseX, double mouseY) {
        if (mouseX < left + 8 || mouseX > left + 8 + LIST_WIDTH || mouseY < top + LIST_TOP) {
            return -1;
        }
        int row = (int) ((mouseY - top - LIST_TOP) / ROW_HEIGHT);
        int quests = data().quests().size();
        int invites = data().invites().size();
        if (row < quests) {
            return row;
        }
        int inviteRow = row - quests - (invites > 0 ? 1 : 0);
        return invites > 0 && inviteRow >= 0 && inviteRow < invites ? quests + inviteRow : -1;
    }

    private int listY(int index) {
        int quests = data().quests().size();
        int row = index < quests ? index : index + 1;
        return top + LIST_TOP + row * ROW_HEIGHT;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int row = rowAt(mouseX, mouseY);
            if (row >= 0) {
                int quests = data().quests().size();
                if (row < quests) {
                    selectedQuest = data().quests().get(row).id();
                    selectedInvite = null;
                } else {
                    selectedInvite = data().invites().get(row - quests).id();
                    selectedQuest = null;
                }
                confirmAbandon = false;
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, COLOR_FRAME);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, COLOR_BODY);
        graphics.fill(left + 8, top + 20, left + 8 + LIST_WIDTH, top + HEIGHT - 32, COLOR_PANEL);
        graphics.fill(left + LIST_WIDTH + 14, top + 20, left + WIDTH - 8, top + HEIGHT - 32, COLOR_PANEL);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        QuestSyncPayload data = data();
        graphics.drawString(font, title, left + 8, top + 7, COLOR_TITLE, false);
        graphics.drawString(font, Component.translatable(LCLang.QUEST_LOG_ACTIVE, data.quests().size()), left + 12, top + 23, COLOR_MUTED, false);
        int hovered = rowAt(mouseX, mouseY);
        List<QuestSyncPayload.QuestView> quests = data.quests();
        for (int i = 0; i < quests.size(); i++) {
            QuestSyncPayload.QuestView quest = quests.get(i);
            int y = listY(i);
            boolean selected = quest.id().equals(selectedQuest);
            if (selected || hovered == i) {
                graphics.fill(left + 8, y - 2, left + 8 + LIST_WIDTH, y + ROW_HEIGHT - 2, selected ? COLOR_SELECTED : COLOR_HOVER);
            }
            boolean tracked = data.tracked().filter(quest.id()::equals).isPresent();
            String marker = tracked ? "◆ " : quest.stage() == QuestStage.RETURN ? "✔ " : "• ";
            graphics.drawString(font, marker + font.plainSubstrByWidth(quest.title().getString(), LIST_WIDTH - 16), left + 12, y + 1,
                    tracked ? COLOR_GOLD : COLOR_TEXT, false);
        }
        if (!data.invites().isEmpty()) {
            int headerY = top + LIST_TOP + quests.size() * ROW_HEIGHT;
            graphics.drawString(font, Component.translatable(LCLang.QUEST_LOG_INVITES), left + 12, headerY + 1, COLOR_MUTED, false);
            for (int i = 0; i < data.invites().size(); i++) {
                QuestSyncPayload.InviteView invite = data.invites().get(i);
                int index = quests.size() + i;
                int y = listY(index);
                boolean selected = invite.id().equals(selectedInvite);
                if (selected || hovered == index) {
                    graphics.fill(left + 8, y - 2, left + 8 + LIST_WIDTH, y + ROW_HEIGHT - 2, selected ? COLOR_SELECTED : COLOR_HOVER);
                }
                graphics.drawString(font, "✉ " + font.plainSubstrByWidth(invite.title().getString(), LIST_WIDTH - 16), left + 12, y + 1,
                        COLOR_INVITE, false);
            }
        }
        renderDetails(graphics);
        graphics.drawString(font, data.reputationText(), left + 8, top + HEIGHT - 26, COLOR_LABEL, false);
        long fine = ClientQuestCache.fine();
        if (fine > 0) {
            graphics.drawString(font, Component.translatable(LCLang.QUEST_LOG_FINE, Money.format(fine, Money.localStyle())),
                    left + 8, top + HEIGHT - 15, COLOR_ERROR, false);
        }
    }

    private void renderDetails(GuiGraphics graphics) {
        int x = left + LIST_WIDTH + 20;
        int width = WIDTH - LIST_WIDTH - 36;
        int y = top + 26;
        int bottom = top + HEIGHT - 56;
        Optional<QuestSyncPayload.QuestView> selected = quest();
        Optional<QuestSyncPayload.InviteView> invite = invite();
        if (selected.isPresent()) {
            QuestSyncPayload.QuestView quest = selected.get();
            y = wrap(graphics, quest.title(), x, y, width, COLOR_GOLD, bottom) + 2;
            graphics.drawString(font, Component.translatable(LCLang.QUEST_LOG_GIVER, quest.giver()), x, y, COLOR_LABEL, false);
            y += 10;
            graphics.drawString(font, quest.daysLeft() <= 0 ? Component.translatable(LCLang.QUEST_LOG_LAST_DAY)
                    : Component.translatable(LCLang.QUEST_LOG_DAYS, quest.daysLeft()), x, y, quest.daysLeft() <= 0 ? COLOR_ERROR : COLOR_LABEL, false);
            y += 13;
            y = wrap(graphics, quest.objective(), x, y, width, COLOR_TEXT, bottom) + 3;
            y = wrap(graphics, quest.description(), x, y, width, COLOR_MUTED, bottom) + 3;
            y = wrap(graphics, Component.translatable(LCLang.DIALOGUE_OFFER_REWARD, quest.reward()), x, y, width, COLOR_GOOD, bottom) + 2;
            if (quest.members().size() > 1) {
                wrap(graphics, Component.translatable(LCLang.QUEST_LOG_MEMBERS, String.join(", ", quest.members())), x, y, width, COLOR_LABEL, bottom);
            }
        } else if (invite.isPresent()) {
            y = wrap(graphics, invite.get().title(), x, y, width, COLOR_GOLD, bottom) + 4;
            wrap(graphics, Component.translatable(LCLang.QUEST_LOG_INVITE_FROM, invite.get().from()), x, y, width, COLOR_TEXT, bottom);
        } else {
            wrap(graphics, Component.translatable(LCLang.QUEST_LOG_EMPTY), x, y, width, COLOR_MUTED, bottom);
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
