package dev.livingcities.client.screen;

import dev.livingcities.client.job.ClientJobCache;
import dev.livingcities.economy.Money;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.JobActionPayload;
import dev.livingcities.network.s2c.JobSyncPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * Work screen (default key K): held jobs with rank, experience, warnings and shift hours; clock in and out, quit, show
 * the way to the workplace; and the desk task of the current shift (cash register, counting cash, lessons,
 * diagnoses, cooking) with answer buttons or an amount field.
 */
public class WorkScreen extends Screen implements FeedbackReceiver {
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
    private static final int COLOR_SHIFT = 0xFF8FC3F0;

    private static final int WIDTH = 390;
    private static final int HEIGHT = 252;
    /** Bottom of the list and detail panels; the feedback line and the buttons are below. */
    private static final int PANEL_BOTTOM = HEIGHT - 44;
    private static final int LIST_WIDTH = 122;
    private static final int ROW_HEIGHT = 14;
    private static final int LIST_TOP = 26;
    private static final int BUTTON_HEIGHT = 18;
    private static final int MAX_CHOICES = 8;

    @Nullable
    private ResourceLocation selected;
    private boolean confirmQuit;
    private String layoutKey = "";
    private String amountText = "";
    @Nullable
    private EditBox amountBox;
    /** Where the desk task text ends and its buttons begin. */
    private int deskButtonsTop;
    private Component feedback = Component.empty();
    private boolean feedbackSuccess;
    private int left;
    private int top;
    /** Opened by right-clicking a customer: close once the task is finished. */
    private boolean closeWhenDeskDone;
    private boolean sawDesk;

    public WorkScreen() {
        super(Component.translatable(LCLang.WORK_TITLE));
    }

    /** Makes the screen close by itself when the current desk task is finished (see {@code OpenWorkScreenPayload}). */
    public void closeWhenDeskDone(boolean close) {
        closeWhenDeskDone = close;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void showFeedback(Component message, boolean success) {
        feedback = message;
        feedbackSuccess = success;
    }

    private JobSyncPayload data() {
        return ClientJobCache.get();
    }

    private Optional<JobSyncPayload.JobView> job() {
        return selected == null ? Optional.empty() : data().jobs().stream().filter(j -> j.job().equals(selected)).findFirst();
    }

    /** The shift, if it belongs to the selected job. */
    private Optional<JobSyncPayload.ShiftView> shiftOfSelected() {
        return data().shift().filter(shift -> shift.job().equals(selected));
    }

    private void validateSelection() {
        if (job().isEmpty()) {
            selected = data().shift().map(JobSyncPayload.ShiftView::job)
                    .orElseGet(() -> data().jobs().isEmpty() ? null : data().jobs().get(0).job());
            confirmQuit = false;
        }
    }

    /** Changes of this key need new widgets; other updates (timers, progress) are only redrawn. */
    private String computeLayoutKey() {
        StringBuilder key = new StringBuilder(String.valueOf(selected)).append('|').append(confirmQuit);
        data().jobs().forEach(j -> key.append('|').append(j.job()));
        data().shift().ifPresent(shift -> {
            key.append("|shift:").append(shift.job());
            shift.desk().ifPresent(desk -> key.append("|desk:").append(desk.type()).append(desk.prompt().getString())
                    .append(desk.choices().size()).append(':').append(desk.progress()).append(':').append(desk.lines().size()));
        });
        return key.toString();
    }

    private void act(JobActionPayload.Action action, ResourceLocation job, int arg, long amount) {
        LCNetwork.sendToServer(new JobActionPayload(action, job, arg, amount));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        if (amountBox != null) {
            amountText = amountBox.getValue();
        }
        amountBox = null;
        validateSelection();
        layoutKey = computeLayoutKey();
        int x = left + 8;
        int deskX = left + LIST_WIDTH + 20;
        int innerWidth = WIDTH - LIST_WIDTH - 36;
        int buttonY = top + HEIGHT - 26;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(left + WIDTH - 8 - 60, buttonY, 60, BUTTON_HEIGHT).build());
        Optional<JobSyncPayload.JobView> job = job();
        if (job.isEmpty()) {
            return;
        }
        ResourceLocation id = job.get().job();
        boolean onThisShift = shiftOfSelected().isPresent();
        boolean onShift = data().shift().isPresent();
        int buttonWidth = 80;
        Button clock = Button.builder(Component.translatable(onThisShift ? LCLang.WORK_CLOCK_OUT : LCLang.WORK_CLOCK_IN),
                b -> act(onThisShift ? JobActionPayload.Action.CLOCK_OUT : JobActionPayload.Action.CLOCK_IN, id, 0, 0L))
                .bounds(x, buttonY, buttonWidth, BUTTON_HEIGHT).build();
        clock.active = onThisShift || !onShift;
        addRenderableWidget(clock);
        addRenderableWidget(Button.builder(Component.translatable(LCLang.WORK_WAYPOINT),
                b -> act(JobActionPayload.Action.WAYPOINT, id, 0, 0L)).bounds(x + buttonWidth + 4, buttonY, buttonWidth, BUTTON_HEIGHT).build());
        Button quit = Button.builder(Component.translatable(confirmQuit ? LCLang.WORK_CONFIRM : LCLang.WORK_QUIT), b -> {
            if (confirmQuit) {
                act(JobActionPayload.Action.QUIT, id, 0, 0L);
                confirmQuit = false;
            } else {
                confirmQuit = true;
            }
            rebuildWidgets();
        }).bounds(x + (buttonWidth + 4) * 2, buttonY, 70, BUTTON_HEIGHT).build();
        addRenderableWidget(quit);

        Optional<JobSyncPayload.DeskView> desk = shiftOfSelected().flatMap(JobSyncPayload.ShiftView::desk);
        if (desk.isPresent()) {
            deskButtonsTop = renderDeskText(null, desk.get(), deskX, innerWidth);
            if (desk.get().choices().isEmpty()) {
                amountBox = new EditBox(font, deskX, deskButtonsTop, 110, BUTTON_HEIGHT, Component.translatable(LCLang.WORK_AMOUNT_HINT));
                amountBox.setMaxLength(16);
                amountBox.setHint(Component.translatable(LCLang.WORK_AMOUNT_HINT));
                amountBox.setValue(amountText);
                addRenderableWidget(amountBox);
                addRenderableWidget(Button.builder(Component.translatable(LCLang.WORK_SUBMIT), b -> submitAmount())
                        .bounds(deskX + 114, deskButtonsTop, 70, BUTTON_HEIGHT).build());
                setInitialFocus(amountBox);
            } else {
                List<Component> choices = desk.get().choices();
                int count = Math.min(MAX_CHOICES, choices.size());
                int columnWidth = (innerWidth - 4) / 2;
                for (int i = 0; i < count; i++) {
                    int index = i;
                    Component label = choices.get(i);
                    Button button = Button.builder(fit(label, columnWidth - 6), b -> act(JobActionPayload.Action.ANSWER, id, index, 0L))
                            .bounds(deskX + (i % 2) * (columnWidth + 4), deskButtonsTop + (i / 2) * (BUTTON_HEIGHT + 2), columnWidth, BUTTON_HEIGHT)
                            .build();
                    if (font.width(label) > columnWidth - 6) {
                        button.setTooltip(Tooltip.create(label));
                    }
                    addRenderableWidget(button);
                }
            }
        }
    }

    private void submitAmount() {
        if (amountBox == null || selected == null) {
            return;
        }
        OptionalLong cents = Money.parse(amountBox.getValue());
        if (cents.isEmpty()) {
            showFeedback(Component.translatable(LCLang.WORK_AMOUNT_INVALID), false);
            return;
        }
        act(JobActionPayload.Action.SUBMIT_AMOUNT, selected, 0, cents.getAsLong());
        amountBox.setValue("");
        amountText = "";
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (amountBox != null && amountBox.isFocused() && (keyCode == 257 || keyCode == 335)) {
            submitAmount();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private Component fit(Component label, int maxWidth) {
        if (font.width(label) <= maxWidth) {
            return label;
        }
        return Component.literal(font.plainSubstrByWidth(label.getString(), maxWidth - font.width("…")) + "…");
    }

    @Override
    public void tick() {
        boolean desk = data().shift().flatMap(JobSyncPayload.ShiftView::desk).isPresent();
        if (closeWhenDeskDone && sawDesk && !desk) {
            onClose();
            return;
        }
        sawDesk |= desk;
        if (!computeLayoutKey().equals(layoutKey)) {
            boolean focused = amountBox != null && amountBox.isFocused();
            rebuildWidgets();
            if (focused && amountBox != null) {
                setFocused(amountBox);
            }
        }
    }

    private int rowAt(double mouseX, double mouseY) {
        if (mouseX < left + 8 || mouseX > left + 8 + LIST_WIDTH || mouseY < top + LIST_TOP) {
            return -1;
        }
        int row = (int) ((mouseY - top - LIST_TOP) / ROW_HEIGHT);
        return row < data().jobs().size() ? row : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int row = rowAt(mouseX, mouseY);
            if (row >= 0) {
                selected = data().jobs().get(row).job();
                confirmQuit = false;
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
        graphics.fill(left + 8, top + 20, left + 8 + LIST_WIDTH, top + PANEL_BOTTOM, COLOR_PANEL);
        graphics.fill(left + LIST_WIDTH + 14, top + 20, left + WIDTH - 8, top + PANEL_BOTTOM, COLOR_PANEL);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title, left + 8, top + 7, COLOR_TITLE, false);
        JobSyncPayload data = data();
        int hovered = rowAt(mouseX, mouseY);
        for (int i = 0; i < data.jobs().size(); i++) {
            JobSyncPayload.JobView view = data.jobs().get(i);
            int y = top + LIST_TOP + i * ROW_HEIGHT;
            boolean isSelected = view.job().equals(selected);
            if (isSelected || hovered == i) {
                graphics.fill(left + 8, y - 2, left + 8 + LIST_WIDTH, y + ROW_HEIGHT - 2, isSelected ? COLOR_SELECTED : COLOR_HOVER);
            }
            boolean onShift = data.shift().filter(s -> s.job().equals(view.job())).isPresent();
            String marker = onShift ? "▶ " : view.strikes() > 0 ? "! " : "• ";
            graphics.drawString(font, marker + font.plainSubstrByWidth(ClientJobCache.name(view.job()).getString(), LIST_WIDTH - 16),
                    left + 12, y + 1, onShift ? COLOR_SHIFT : view.strikes() > 0 ? COLOR_ERROR : COLOR_TEXT, false);
        }
        renderDetails(graphics);
        if (!feedback.getString().isEmpty()) {
            List<FormattedCharSequence> lines = font.split(feedback, WIDTH - 16);
            if (!lines.isEmpty()) {
                graphics.drawString(font, lines.get(0), left + 8, top + PANEL_BOTTOM + 4, feedbackSuccess ? COLOR_GOOD : COLOR_ERROR, false);
            }
        }
    }

    private void renderDetails(GuiGraphics graphics) {
        int x = left + LIST_WIDTH + 20;
        int width = WIDTH - LIST_WIDTH - 36;
        int y = top + 25;
        int bottom = top + PANEL_BOTTOM - 2;
        Optional<JobSyncPayload.JobView> selectedJob = job();
        if (selectedJob.isEmpty()) {
            wrap(graphics, Component.translatable(LCLang.WORK_EMPTY), x, y, width, COLOR_MUTED, bottom);
            return;
        }
        JobSyncPayload.JobView view = selectedJob.get();
        JobDefinition definition = ClientJobCache.definition(view.job());
        Optional<JobSyncPayload.ShiftView> shift = shiftOfSelected();
        graphics.drawString(font, ClientJobCache.name(view.job()), x, y, COLOR_GOLD, false);
        y += 11;
        if (shift.isPresent()) {
            JobSyncPayload.ShiftView current = shift.get();
            graphics.drawString(font, Component.translatable(LCLang.WORK_WORKED, ClientJobCache.hours(current.workedTicks())), x, y, COLOR_SHIFT, false);
            y += 10;
            y = wrap(graphics, current.status(), x, y, width, COLOR_TEXT, bottom);
            y = wrap(graphics, Component.translatable(LCLang.WORK_SHIFT_EARNED, Money.format(current.earned(), Money.localStyle())),
                    x, y, width, COLOR_GOOD, bottom);
            if (!current.coworkers().isEmpty()) {
                y = wrap(graphics, Component.translatable(LCLang.WORK_COWORKERS, String.join(", ", current.coworkers())), x, y, width, COLOR_LABEL, bottom);
            }
            if (current.desk().isPresent()) {
                graphics.fill(x - 2, y + 1, x + width + 2, y + 2, COLOR_FRAME);
                renderDeskText(graphics, current.desk().get(), x, width);
            } else if (definition != null && definition.task().type().desk()) {
                wrap(graphics, Component.translatable(LCLang.WORK_NO_DESK), x, y + 4, width, COLOR_MUTED, bottom);
            }
            return;
        }
        if (definition != null) {
            JobDefinition.Level level = definition.level(view.level());
            graphics.drawString(font, Component.translatable(LCLang.WORK_LEVEL, view.level() + 1, level.title()), x, y, COLOR_TEXT, false);
            y += 10;
            graphics.drawString(font, Component.translatable(LCLang.WORK_WAGE, Money.format(level.wage(), Money.localStyle())), x, y, COLOR_GOOD, false);
            y += 10;
            if (view.level() < definition.maxLevel()) {
                JobDefinition.Level next = definition.level(view.level() + 1);
                graphics.drawString(font, Component.translatable(LCLang.WORK_XP, view.xp(), next.xp()), x, y, COLOR_LABEL, false);
                y += 10;
                if (next.shifts() > view.shifts()) {
                    y = wrap(graphics, Component.translatable(LCLang.WORK_NEXT_LEVEL, next.shifts() - view.shifts(), view.shifts()),
                            x, y, width, COLOR_MUTED, bottom);
                }
            } else {
                graphics.drawString(font, Component.translatable(LCLang.WORK_XP_MAX, view.xp()), x, y, COLOR_LABEL, false);
                y += 10;
            }
            graphics.drawString(font, ClientJobCache.schedule(definition.shift()), x, y, COLOR_TEXT, false);
            y += 10;
            y = wrap(graphics, Component.translatable(LCLang.WORK_TASK, definition.task().type().component()), x, y, width, COLOR_LABEL, bottom);
        }
        graphics.drawString(font, Component.translatable(LCLang.WORK_SHIFTS, view.shifts()), x, y, COLOR_LABEL, false);
        y += 10;
        graphics.drawString(font, Component.translatable(LCLang.WORK_STRIKES, view.strikes(), data().strikesToFire()), x, y,
                view.strikes() > 0 ? COLOR_ERROR : COLOR_LABEL, false);
        y += 10;
        graphics.drawString(font, Component.translatable(LCLang.WORK_EARNED, Money.format(view.earned(), Money.localStyle())), x, y, COLOR_LABEL, false);
        y += 10;
        if (view.workedToday()) {
            graphics.drawString(font, Component.translatable(LCLang.WORK_TODAY_DONE), x, y, COLOR_GOOD, false);
            y += 10;
        } else if (view.absentToday()) {
            graphics.drawString(font, Component.translatable(LCLang.WORK_TODAY_MISSED), x, y, COLOR_ERROR, false);
            y += 10;
        }
        wrap(graphics, Component.translatable(LCLang.WORK_WORKPLACE, view.workplace()), x, y + 2, width, COLOR_MUTED, bottom);
    }

    /**
     * Draws (or, with a null {@code graphics}, only measures) the desk task text below the shift lines and returns
     * the y where its buttons start. Both paths use the same layout so buttons never cover text.
     */
    private int renderDeskText(@Nullable GuiGraphics graphics, JobSyncPayload.DeskView desk, int x, int width) {
        int y = deskTextTop(width);
        int bottom = top + PANEL_BOTTOM - 2;
        y = draw(graphics, desk.prompt(), x, y, width, COLOR_GOLD);
        for (Component line : desk.lines()) {
            y = draw(graphics, line, x, y, width, COLOR_TEXT);
        }
        int rows = desk.choices().isEmpty() ? 1 : (Math.min(MAX_CHOICES, desk.choices().size()) + 1) / 2;
        int buttonsHeight = rows * (BUTTON_HEIGHT + 2);
        return Math.min(y + 3, bottom - buttonsHeight);
    }

    /** Height of the shift lines above the desk task (same order as {@link #renderDetails}). */
    private int deskTextTop(int width) {
        int y = top + 25 + 11 + 10;
        Optional<JobSyncPayload.ShiftView> shift = shiftOfSelected();
        if (shift.isPresent()) {
            y += font.split(shift.get().status(), width).size() * 10;
            y += font.split(Component.translatable(LCLang.WORK_SHIFT_EARNED, Money.format(shift.get().earned(), Money.localStyle())), width).size() * 10;
            if (!shift.get().coworkers().isEmpty()) {
                y += font.split(Component.translatable(LCLang.WORK_COWORKERS, String.join(", ", shift.get().coworkers())), width).size() * 10;
            }
        }
        return y + 5;
    }

    private int draw(@Nullable GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font.split(text, width)) {
            if (graphics != null) {
                graphics.drawString(font, line, x, y, color, false);
            }
            y += 10;
        }
        return y;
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
