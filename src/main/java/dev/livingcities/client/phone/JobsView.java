package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The Jobs app: current jobs with shift times and the way to work; the job center for vacancies (Stage 11). */
public final class JobsView extends PhoneView {
    public JobsView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.JOBS;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.JOBS);
        int y = ui.header(Component.translatable(PhoneApp.JOBS.translationKey()), accent);
        CompoundTag data = ClientPhone.channel("jobs");
        if (data == null) {
            ui.loading(y);
            return;
        }
        if (data.getBoolean("remote")) {
            ui.primary(ui.x + 6, y + 5, ui.w - 12, Component.translatable(LCPhoneLang.UI_JOBS_CENTER), accent,
                    () -> ClientPhone.send(PhoneActionPayload.Action.JOBS_CENTER));
            y += 24;
        } else {
            y += 4 + ui.wrap(Component.translatable(LCPhoneLang.UI_JOBS_REMOTE_OFF), ui.x + 6, y + 4, ui.w - 12, PhoneUi.SUB) + 4;
        }
        List<CompoundTag> jobs = ClientPhone.list(data, "jobs");
        if (jobs.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.UI_JOBS_NONE));
            return;
        }
        int top = ui.beginScroll("jobs", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        for (CompoundTag job : jobs) {
            int x = ui.x + 6;
            int w = ui.w - 12;
            int h = 74;
            ui.round(x, cy, w, h, 6, PhoneUi.CARD);
            ui.round(x, cy, 4, h, 2, accent);
            int ly = cy + 4;
            ui.line(ClientPhone.text(job, "name"), x + 8, ly, w - 12, PhoneUi.TEXT);
            ly += 11;
            ui.small(Component.literal(PhoneUi.ellipsize(ui.font, ClientPhone.text(job, "title").copy()
                    .append(" · ").append(Component.translatable(LCPhoneLang.UI_JOBS_LEVEL, job.getInt("level"))),
                    Math.round((w - 12) / 0.75F))), x + 8, ly, PhoneUi.SUB);
            ly += 9;
            ui.small(Component.literal(PhoneUi.ellipsize(ui.font, ClientPhone.text(job, "workplace"), Math.round((w - 12) / 0.75F))),
                    x + 8, ly, PhoneUi.SUB);
            ly += 9;
            String shift = String.format(java.util.Locale.ROOT, "%02d:00–%02d:00", job.getInt("start"), job.getInt("end"));
            ui.small(Component.translatable(LCPhoneLang.UI_JOBS_SHIFT, shift, PhoneUi.money(job.getLong("wage"))), x + 8, ly, PhoneUi.TEXT);
            ly += 9;
            ui.small(Component.translatable(LCPhoneLang.UI_JOBS_EARNED, PhoneUi.money(job.getLong("earned")), job.getInt("shifts")),
                    x + 8, ly, PhoneUi.GOOD);
            ly += 11;
            String id = job.getString("id");
            ui.secondary(x + 8, ly, w - 16, Component.translatable(LCPhoneLang.UI_ROUTE),
                    () -> ClientPhone.send(PhoneActionPayload.Action.JOBS_ROUTE, id));
            cy += h + 6;
        }
        ui.endScroll(cy);
    }
}
