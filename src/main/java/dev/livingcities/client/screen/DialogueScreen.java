package dev.livingcities.client.screen;

import dev.livingcities.dialogue.DialogueOption;
import dev.livingcities.dialogue.DialogueRequest;
import dev.livingcities.dialogue.PlaceKind;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.DialogueRequestPayload;
import dev.livingcities.network.s2c.DialogueStatePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Conversation with a citizen: portrait, relationship, the citizen's last line and the available choices. All
 * decisions are made by the server; the screen only shows {@link DialogueStatePayload} and sends button presses.
 */
public class DialogueScreen extends Screen {
    private static final int COLOR_FRAME = 0xFF6B4F35;
    private static final int COLOR_BODY = 0xFF2E261F;
    private static final int COLOR_PANEL = 0xFF1F1A15;
    private static final int COLOR_TITLE = 0xFFF2E6D0;
    private static final int COLOR_LABEL = 0xFFC2B49C;
    private static final int COLOR_MUTED = 0xFF7D705E;
    private static final int COLOR_TEXT = 0xFFEDE3D1;
    private static final int COLOR_GOLD = 0xFFE8C15A;
    private static final int COLOR_ROMANCE = 0xFFF07FA8;
    private static final int COLOR_GOOD = 0xFF6FCF7F;
    private static final int COLOR_BAD = 0xFFE06060;
    private static final int COLOR_SUCCESS = 0xFF8CF0A6;
    private static final int COLOR_ERROR = 0xFFFF7070;

    private static final int WIDTH = 330;
    private static final int HEADER = 122;
    private static final int COLUMNS = 3;
    private static final int BUTTON_HEIGHT = 18;
    private static final int GAP = 4;
    private static final int BUBBLE_LINES = 4;

    private DialogueStatePayload state;
    private boolean directions;
    private boolean closing;
    private int left;
    private int top;
    private int panelHeight;
    private int offerHeight;
    private List<FormattedCharSequence> offerDescription = List.of();
    private List<FormattedCharSequence> offerObjective = List.of();
    private List<FormattedCharSequence> offerReward = List.of();

    public DialogueScreen(DialogueStatePayload state) {
        super(state.name());
        this.state = state;
    }

    public int entityId() {
        return state.entityId();
    }

    /** New state from the server. */
    public void update(DialogueStatePayload payload) {
        this.state = payload;
        this.directions = false;
        rebuildWidgets();
    }

    /** The server ended the conversation. */
    public void closeFromServer() {
        closing = true;
        onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void send(DialogueRequest request, int arg) {
        LCNetwork.sendToServer(new DialogueRequestPayload(state.entityId(), request, arg));
    }

    private record Choice(Component label, Runnable action) {
    }

    @Override
    protected void init() {
        int innerWidth = WIDTH - 16;
        List<Choice> choices = new ArrayList<>();
        offerHeight = 0;
        int columns = COLUMNS;
        if (state.interview().isPresent()) {
            DialogueStatePayload.InterviewView interview = state.interview().get();
            offerHeight = 4 + 12 + (interview.total() > 0 ? 10 : 0) + 6;
            columns = interview.answers().size() > 4 ? 2 : 1;
            for (int i = 0; i < interview.answers().size(); i++) {
                int index = i;
                choices.add(new Choice(interview.answers().get(i), () -> send(DialogueRequest.INTERVIEW_ANSWER, index)));
            }
        } else if (state.offer().isPresent()) {
            DialogueStatePayload.QuestOfferView offer = state.offer().get();
            offerDescription = font.split(offer.description(), innerWidth - 8);
            offerObjective = font.split(Component.translatable(LCLang.DIALOGUE_OFFER_OBJECTIVE, offer.objective()), innerWidth - 8);
            offerReward = font.split(Component.translatable(LCLang.DIALOGUE_OFFER_REWARD, offer.reward()), innerWidth - 8);
            offerHeight = 4 + 12 + (offerDescription.size() + offerObjective.size() + offerReward.size()) * 10 + 4 + 6;
            choices.add(new Choice(Component.translatable(LCLang.DIALOGUE_ACCEPT), () -> send(DialogueRequest.ACCEPT_QUEST, 0)));
            choices.add(new Choice(Component.translatable(LCLang.DIALOGUE_DECLINE), () -> send(DialogueRequest.DECLINE_QUEST, 0)));
        } else if (directions) {
            for (PlaceKind kind : PlaceKind.values()) {
                if (kind.offersDirections()) {
                    choices.add(new Choice(kind.component(), () -> send(DialogueRequest.DIRECTIONS, kind.ordinal())));
                }
            }
            choices.add(new Choice(Component.translatable(LCLang.DIALOGUE_BACK), () -> {
                directions = false;
                rebuildWidgets();
            }));
        } else {
            for (DialogueOption option : DialogueOption.values()) {
                if (!option.in(state.options())) {
                    continue;
                }
                if (option == DialogueOption.DIRECTIONS) {
                    choices.add(new Choice(option.component(), () -> {
                        directions = true;
                        rebuildWidgets();
                    }));
                } else {
                    choices.add(new Choice(option.component(), () -> send(option.request(), 0)));
                }
            }
            for (int i = 0; i < state.questButtons().size(); i++) {
                int index = i;
                choices.add(new Choice(Component.literal("» ").append(state.questButtons().get(i)),
                        () -> send(DialogueRequest.QUEST, index)));
            }
        }
        int rows = (choices.size() + columns - 1) / columns;
        int buttonWidth = (innerWidth - GAP * (columns - 1)) / columns;
        panelHeight = HEADER + offerHeight + rows * (BUTTON_HEIGHT + GAP) + 8 + BUTTON_HEIGHT + 8;
        left = (width - WIDTH) / 2;
        top = Math.max(4, (height - panelHeight) / 2);
        int y = top + HEADER + offerHeight;
        for (int i = 0; i < choices.size(); i++) {
            Choice choice = choices.get(i);
            int column = i % columns;
            int row = i / columns;
            Button button = Button.builder(fit(choice.label(), buttonWidth - 6), b -> choice.action().run())
                    .bounds(left + 8 + column * (buttonWidth + GAP), y + row * (BUTTON_HEIGHT + GAP), buttonWidth, BUTTON_HEIGHT)
                    .build();
            if (font.width(choice.label()) > buttonWidth - 6) {
                button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(choice.label()));
            }
            addRenderableWidget(button);
        }
        int closeWidth = (innerWidth - GAP * (COLUMNS - 1)) / COLUMNS;
        addRenderableWidget(Button.builder(Component.translatable(LCLang.DIALOGUE_GOODBYE), b -> {
            send(DialogueRequest.CLOSE, 1);
            closing = true;
            onClose();
        }).bounds(left + WIDTH - 8 - closeWidth, top + panelHeight - 8 - BUTTON_HEIGHT, closeWidth, BUTTON_HEIGHT).build());
    }

    private Component fit(Component label, int maxWidth) {
        if (font.width(label) <= maxWidth) {
            return label;
        }
        String text = font.plainSubstrByWidth(label.getString(), maxWidth - font.width("…"));
        return Component.literal(text + "…");
    }

    @Override
    public void onClose() {
        if (!closing) {
            send(DialogueRequest.CLOSE, 0);
            closing = true;
        }
        super.onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int right = left + WIDTH;
        // Portrait
        graphics.fill(left + 8, top + 8, left + 78, top + HEADER - 8, COLOR_PANEL);
        if (minecraft != null && minecraft.level != null && minecraft.level.getEntity(state.entityId()) instanceof LivingEntity entity) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, left + 8, top + 8, left + 78, top + HEADER - 8,
                    36, 0.0625F, mouseX, mouseY, entity);
        }
        int x = left + 86;
        graphics.drawString(font, state.name(), x, top + 10, COLOR_TITLE, false);
        graphics.drawString(font, state.relationship().component(), x, top + 23, COLOR_LABEL, false);
        drawFriendship(graphics, x, top + 35);
        if (state.romance() > 0) {
            graphics.drawString(font, Component.translatable(LCLang.DIALOGUE_ROMANCE, state.romance()), x + 130, top + 23, COLOR_ROMANCE, false);
        }
        graphics.drawString(font, state.reputation(), x, top + 45, COLOR_MUTED, false);
        // Speech bubble
        graphics.fill(x, top + 58, right - 8, top + HEADER - 8, COLOR_PANEL);
        List<FormattedCharSequence> lines = font.split(state.line(), right - 8 - x - 10);
        for (int i = 0; i < Math.min(lines.size(), BUBBLE_LINES); i++) {
            graphics.drawString(font, lines.get(i), x + 5, top + 63 + i * 11, COLOR_TEXT, false);
        }
        // Job interview or job choice
        if (state.interview().isPresent() && offerHeight > 0) {
            DialogueStatePayload.InterviewView interview = state.interview().get();
            int y = top + HEADER;
            graphics.fill(left + 8, y, right - 8, y + offerHeight - 6, COLOR_PANEL);
            graphics.drawString(font, interview.title(), left + 12, y + 4, COLOR_GOLD, false);
            if (interview.total() > 0) {
                graphics.drawString(font, Component.translatable(LCLang.JOB_INTERVIEW_STEP, interview.step(), interview.total()),
                        left + 12, y + 16, COLOR_LABEL, false);
            }
        }
        // Offered quest
        if (state.interview().isEmpty() && state.offer().isPresent() && offerHeight > 0) {
            int y = top + HEADER;
            graphics.fill(left + 8, y, right - 8, y + offerHeight - 6, COLOR_PANEL);
            graphics.drawString(font, state.offer().get().title(), left + 12, y + 4, COLOR_GOLD, false);
            int lineY = y + 16;
            for (FormattedCharSequence line : offerDescription) {
                graphics.drawString(font, line, left + 12, lineY, COLOR_LABEL, false);
                lineY += 10;
            }
            lineY += 2;
            for (FormattedCharSequence line : offerObjective) {
                graphics.drawString(font, line, left + 12, lineY, COLOR_TEXT, false);
                lineY += 10;
            }
            for (FormattedCharSequence line : offerReward) {
                graphics.drawString(font, line, left + 12, lineY, COLOR_GOOD, false);
                lineY += 10;
            }
        }
        // Status
        if (!state.status().getString().isEmpty()) {
            List<FormattedCharSequence> status = font.split(state.status(), WIDTH / 2 + 40);
            int statusY = top + panelHeight - 8 - BUTTON_HEIGHT + (status.size() > 1 ? 0 : 5);
            for (int i = 0; i < Math.min(2, status.size()); i++) {
                graphics.drawString(font, status.get(i), left + 10, statusY + i * 10, state.statusError() ? COLOR_ERROR : COLOR_SUCCESS, false);
            }
        }
    }

    private void drawFriendship(GuiGraphics graphics, int x, int y) {
        int barWidth = 120;
        graphics.fill(x, y, x + barWidth, y + 5, 0xFF141110);
        int center = x + barWidth / 2;
        int value = Mth.clamp(state.friendship(), -100, 100);
        int length = value * (barWidth / 2) / 100;
        if (length > 0) {
            graphics.fill(center, y, center + length, y + 5, COLOR_GOOD);
        } else if (length < 0) {
            graphics.fill(center + length, y, center, y + 5, COLOR_BAD);
        }
        graphics.fill(center, y - 1, center + 1, y + 6, COLOR_MUTED);
        graphics.drawString(font, Component.translatable(LCLang.DIALOGUE_FRIENDSHIP, state.friendship()), x + barWidth + 6, y - 2, COLOR_LABEL, false);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + panelHeight + 1, COLOR_FRAME);
        graphics.fill(left, top, left + WIDTH, top + panelHeight, COLOR_BODY);
    }
}
