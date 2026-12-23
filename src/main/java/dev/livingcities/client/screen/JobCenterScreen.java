package dev.livingcities.client.screen;

import dev.livingcities.client.job.ClientJobCache;
import dev.livingcities.economy.Money;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.JobActionPayload;
import dev.livingcities.network.s2c.JobCenterPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Job Center (opened from a Job Board): vacancies with description, ranks and wages, shift hours, the task,
 * requirements (met or not), workplaces with distance and the friends already working there, and an Apply button.
 * The server re-checks everything when the player applies.
 */
public class JobCenterScreen extends Screen implements FeedbackReceiver {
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
    private static final int COLOR_FRIENDS = 0xFF8FC3F0;

    private static final int WIDTH = 410;
    private static final int HEIGHT = 252;
    private static final int PANEL_BOTTOM = HEIGHT - 44;
    private static final int LIST_WIDTH = 132;
    private static final int ROW_HEIGHT = 14;
    private static final int LIST_TOP = 26;
    private static final int BUTTON_HEIGHT = 18;

    private JobCenterPayload data;
    @Nullable
    private ResourceLocation selected;
    private final Map<ResourceLocation, Integer> spotIndex = new HashMap<>();
    private double scroll;
    private int contentHeight;
    private int listScroll;
    private Component feedback = Component.empty();
    private boolean feedbackSuccess;
    private int left;
    private int top;

    public JobCenterScreen(JobCenterPayload data) {
        super(data.title());
        this.data = data;
    }

    /** Fresh listings from the server (after applying, for example). */
    public void update(JobCenterPayload payload) {
        this.data = payload;
        rebuildWidgets();
    }

    @Override
    public Component getTitle() {
        return data.title();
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

    private Optional<JobCenterPayload.Listing> listing() {
        return selected == null ? Optional.empty() : data.listings().stream().filter(l -> l.job().equals(selected)).findFirst();
    }

    private int spot(JobCenterPayload.Listing listing) {
        int index = spotIndex.getOrDefault(listing.job(), 0);
        return listing.spots().isEmpty() ? 0 : Mth.clamp(index, 0, listing.spots().size() - 1);
    }

    private static boolean canApply(JobCenterPayload.Listing listing) {
        return !listing.hired() && listing.blocker().getString().isEmpty() && !listing.spots().isEmpty()
                && listing.requirements().stream().allMatch(JobCenterPayload.Requirement::met);
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        if (listing().isEmpty()) {
            selected = data.listings().isEmpty() ? null : data.listings().get(0).job();
            scroll = 0;
        }
        int buttonY = top + HEIGHT - 26;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(left + WIDTH - 8 - 60, buttonY, 60, BUTTON_HEIGHT).build());
        Optional<JobCenterPayload.Listing> current = listing();
        if (current.isEmpty()) {
            return;
        }
        JobCenterPayload.Listing listing = current.get();
        int x = left + LIST_WIDTH + 14;
        int count = listing.spots().size();
        Button previous = Button.builder(Component.translatable(LCLang.CENTER_PREV), b -> {
            spotIndex.put(listing.job(), Math.floorMod(spot(listing) - 1, Math.max(1, count)));
            scroll = Double.MAX_VALUE;
        }).bounds(x, buttonY, 20, BUTTON_HEIGHT).build();
        Button next = Button.builder(Component.translatable(LCLang.CENTER_NEXT), b -> {
            spotIndex.put(listing.job(), Math.floorMod(spot(listing) + 1, Math.max(1, count)));
            scroll = Double.MAX_VALUE;
        }).bounds(x + 22, buttonY, 20, BUTTON_HEIGHT).build();
        previous.active = count > 1;
        next.active = count > 1;
        addRenderableWidget(previous);
        addRenderableWidget(next);
        Button apply = Button.builder(Component.translatable(listing.hired() ? LCLang.CENTER_HIRED_LABEL : LCLang.CENTER_APPLY),
                b -> LCNetwork.sendToServer(new JobActionPayload(JobActionPayload.Action.APPLY, listing.job(), spot(listing), 0L)))
                .bounds(x + 46, buttonY, 120, BUTTON_HEIGHT).build();
        apply.active = canApply(listing);
        addRenderableWidget(apply);
    }

    private int rowAt(double mouseX, double mouseY) {
        if (mouseX < left + 8 || mouseX > left + 8 + LIST_WIDTH || mouseY < top + LIST_TOP || mouseY > top + PANEL_BOTTOM - 2) {
            return -1;
        }
        int row = (int) ((mouseY - top - LIST_TOP) / ROW_HEIGHT) + listScroll;
        return row < data.listings().size() ? row : -1;
    }

    private int visibleRows() {
        return (PANEL_BOTTOM - LIST_TOP - 2) / ROW_HEIGHT;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int row = rowAt(mouseX, mouseY);
            if (row >= 0) {
                selected = data.listings().get(row).job();
                scroll = 0;
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < left + 8 + LIST_WIDTH) {
            int max = Math.max(0, data.listings().size() - visibleRows());
            listScroll = Mth.clamp(listScroll - (int) Math.signum(scrollY), 0, max);
        } else {
            scroll = scroll - scrollY * 20.0D;
        }
        return true;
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
        graphics.drawString(font, data.title(), left + 8, top + 7, COLOR_TITLE, false);
        if (data.listings().isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.CENTER_EMPTY), left + 12, top + LIST_TOP, COLOR_MUTED, false);
        }
        int hovered = rowAt(mouseX, mouseY);
        int rows = Math.min(visibleRows(), data.listings().size() - listScroll);
        for (int r = 0; r < rows; r++) {
            int i = r + listScroll;
            JobCenterPayload.Listing listing = data.listings().get(i);
            int y = top + LIST_TOP + r * ROW_HEIGHT;
            boolean isSelected = listing.job().equals(selected);
            if (isSelected || hovered == i) {
                graphics.fill(left + 8, y - 2, left + 8 + LIST_WIDTH, y + ROW_HEIGHT - 2, isSelected ? COLOR_SELECTED : COLOR_HOVER);
            }
            String marker = listing.hired() ? "✔ " : canApply(listing) ? "• " : "✘ ";
            int color = listing.hired() ? COLOR_GOOD : canApply(listing) ? COLOR_TEXT : COLOR_MUTED;
            graphics.drawString(font, marker + font.plainSubstrByWidth(ClientJobCache.name(listing.job()).getString(), LIST_WIDTH - 16),
                    left + 12, y + 1, color, false);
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
        Optional<JobCenterPayload.Listing> current = listing();
        if (current.isEmpty()) {
            return;
        }
        JobCenterPayload.Listing listing = current.get();
        JobDefinition definition = ClientJobCache.definition(listing.job());
        int x = left + LIST_WIDTH + 20;
        int width = WIDTH - LIST_WIDTH - 36;
        int viewTop = top + 23;
        int viewBottom = top + PANEL_BOTTOM - 3;
        int viewHeight = viewBottom - viewTop;
        int maxScroll = Math.max(0, contentHeight - viewHeight);
        scroll = Mth.clamp(scroll, 0.0D, maxScroll);
        graphics.enableScissor(x - 4, viewTop, x + width + 4, viewBottom);
        int start = viewTop + 2 - (int) scroll;
        int y = start;
        y = text(graphics, ClientJobCache.name(listing.job()), x, y, width, COLOR_GOLD) + 2;
        if (definition != null) {
            y = text(graphics, definition.description(), x, y, width, COLOR_LABEL) + 3;
            y = text(graphics, ClientJobCache.schedule(definition.shift()), x, y, width, COLOR_TEXT);
            y = text(graphics, Component.translatable(LCLang.WORK_TASK, definition.task().type().component()), x, y, width, COLOR_TEXT) + 3;
            y = text(graphics, Component.translatable(LCLang.CENTER_WAGES), x, y, width, COLOR_MUTED);
            for (int i = 0; i <= definition.maxLevel(); i++) {
                JobDefinition.Level level = definition.level(i);
                y = text(graphics, Component.translatable(LCLang.CENTER_LEVEL_LINE, i + 1, level.title(),
                        Money.format(level.wage(), Money.localStyle())), x + 4, y, width - 4, i == 0 ? COLOR_GOOD : COLOR_TEXT);
            }
            y += 3;
        }
        y = text(graphics, Component.translatable(LCLang.CENTER_REQUIREMENTS), x, y, width, COLOR_MUTED);
        if (listing.requirements().isEmpty()) {
            y = text(graphics, Component.translatable(LCLang.CENTER_NO_REQUIREMENTS), x + 4, y, width - 4, COLOR_GOOD);
        }
        boolean missing = false;
        for (JobCenterPayload.Requirement requirement : listing.requirements()) {
            missing |= !requirement.met();
            y = text(graphics, Component.literal(requirement.met() ? "✔ " : "✘ ").append(requirement.text()), x + 4, y, width - 4,
                    requirement.met() ? COLOR_GOOD : COLOR_ERROR);
        }
        if (missing && definition != null && !definition.employers().isEmpty()) {
            y = text(graphics, Component.translatable(LCLang.CENTER_INTERVIEW_HINT), x + 4, y, width - 4, COLOR_MUTED);
        }
        if (!listing.blocker().getString().isEmpty() && !listing.hired()) {
            y = text(graphics, listing.blocker(), x, y + 2, width, COLOR_ERROR);
        }
        y += 3;
        if (!listing.spots().isEmpty()) {
            int index = spot(listing);
            JobCenterPayload.Spot spot = listing.spots().get(index);
            y = text(graphics, Component.translatable(LCLang.CENTER_WORKPLACE, index + 1, listing.spots().size(), spot.label(), spot.distance()),
                    x, y, width, COLOR_TEXT);
            if (!spot.coworkers().isEmpty()) {
                y = text(graphics, Component.translatable(LCLang.CENTER_COWORKERS, String.join(", ", spot.coworkers())), x, y, width, COLOR_FRIENDS);
            }
        }
        graphics.disableScissor();
        contentHeight = y - start + 2;
        if (maxScroll > 0) {
            int barHeight = Math.max(10, viewHeight * viewHeight / contentHeight);
            int barY = viewTop + (int) ((viewHeight - barHeight) * (scroll / maxScroll));
            graphics.fill(left + WIDTH - 11, barY, left + WIDTH - 9, barY + barHeight, COLOR_FRAME);
        }
    }

    private int text(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font.split(text, width)) {
            graphics.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
