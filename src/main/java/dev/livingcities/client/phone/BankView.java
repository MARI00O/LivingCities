package dev.livingcities.client.phone;

import dev.livingcities.client.ClientBankCache;
import dev.livingcities.client.screen.AtmScreen;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.Transaction;
import dev.livingcities.lang.LCLang;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.network.s2c.BankSyncPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.OptionalLong;

/** The Bank app: balances, transfers to players, savings, loan, fines and the history (Stage 11). */
public final class BankView extends PhoneView {
    private int tab;

    public BankView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.BANK;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.BANK);
        int y = ui.header(Component.translatable(PhoneApp.BANK.translationKey()), accent);
        BankSyncPayload bank = ClientBankCache.get().orElse(null);
        if (bank == null) {
            ui.loading(y);
            return;
        }
        Money.Style style = Money.localStyle();
        // Card.
        int cx = ui.x + 6;
        int cw = ui.w - 12;
        ui.g.fillGradient(cx, y + 6, cx + cw, y + 50, 0xFF2A64B8, 0xFF1A3F7A);
        PhoneUi.roundRect(ui.g, cx, y + 6, cw, 2, 1, 0xFF2A64B8);
        ui.small(Component.translatable(LCLang.ATM_CHECKING), cx + 6, y + 10, 0xFFCFE0FF);
        ui.big(Money.format(bank.checking(), style), cx + 6, y + 19, 1.4F, 0xFFFFFFFF);
        ui.small(Component.translatable(LCLang.ATM_SAVINGS).append(": " + Money.format(bank.savings(), style)), cx + 6, y + 34, 0xFFCFE0FF);
        ui.small(Component.translatable(LCLang.ATM_CASH).append(": " + Money.format(bank.cash(), style)), cx + 6, y + 42, 0xFFCFE0FF);
        y += 56;
        CompoundTag data = ClientPhone.channel("bank");
        long fine = data == null ? 0L : data.getLong("fine");
        if (fine > 0) {
            ui.round(cx, y, cw, 18, 5, 0xFFFDE2E1);
            ui.line(Component.translatable(LCPhoneLang.UI_BANK_FINE, Money.format(fine, style)), cx + 5, y + 5, cw - 50, PhoneUi.BAD);
            ui.button(cx + cw - 40, y + 2, 38, 14, Component.translatable(LCPhoneLang.UI_PAY), PhoneUi.BAD, 0xFFFFFFFF,
                    () -> ClientPhone.send(PhoneActionPayload.Action.BANK_PAY_FINE));
            y += 22;
        }
        y = ui.tabs(y, tab, i -> tab = i, accent, Component.translatable(LCLang.ATM_TAB_TRANSFER),
                Component.translatable(LCLang.ATM_TAB_SAVINGS), Component.translatable(LCLang.ATM_TAB_LOAN),
                Component.translatable(LCLang.ATM_TAB_HISTORY));
        switch (tab) {
            case 0 -> transfer(ui, y, accent, data);
            case 1 -> savings(ui, y, accent, bank, style);
            case 2 -> loan(ui, y, accent, bank, style);
            default -> history(ui, y, bank, style);
        }
    }

    private OptionalLong amount() {
        return Money.parse(fieldValue("amount"));
    }

    private void transfer(PhoneUi ui, int y, int accent, CompoundTag data) {
        int fx = ui.x + 6;
        int fw = ui.w - 12;
        ui.field("to", fx, y, fw, Component.translatable(LCLang.ATM_RECIPIENT), 16, null);
        y += 20;
        // Quick picks: players of this world.
        int px = fx;
        for (CompoundTag person : ClientPhone.list(data, "people")) {
            String name = person.getString("name");
            int w = Math.min(fw, ui.font.width(name) + 12);
            if (px + w > fx + fw) {
                px = fx;
                y += 14;
            }
            boolean chosen = name.equalsIgnoreCase(fieldValue("to"));
            ui.button(px, y, w, 12, Component.literal(name), chosen ? accent : 0xFFE6E8ED, chosen ? 0xFFFFFFFF
                    : person.getBoolean("online") ? PhoneUi.GOOD : PhoneUi.SUB, () -> setField("to", name));
            px += w + 3;
        }
        if (px != fx) {
            y += 16;
        }
        ui.field("amount", fx, y, fw, Component.translatable(LCLang.ATM_AMOUNT), 16, null);
        y += 20;
        ui.primary(fx, y, fw, Component.translatable(LCLang.ATM_SEND), accent, () -> {
            OptionalLong amount = amount();
            String to = fieldValue("to").strip();
            if (amount.isPresent() && !to.isEmpty()) {
                ClientPhone.send(PhoneActionPayload.Action.BANK_TRANSFER, 0, amount.getAsLong(), to, "");
                setField("amount", "");
            } else {
                screen.showFeedback(Component.translatable(LCLang.BANK_INVALID_AMOUNT), false);
            }
        });
        y += 20;
        ui.wrap(Component.translatable(LCPhoneLang.UI_BANK_OFFLINE_HINT), fx, y + 2, fw, PhoneUi.SUB);
    }

    private void savings(PhoneUi ui, int y, int accent, BankSyncPayload bank, Money.Style style) {
        int fx = ui.x + 6;
        int fw = ui.w - 12;
        y += ui.wrap(Component.translatable(LCLang.ATM_SAVINGS_INFO, Money.formatPercent(bank.savingsRatePercent(), style)), fx, y, fw, PhoneUi.SUB) + 4;
        ui.field("amount", fx, y, fw, Component.translatable(LCLang.ATM_AMOUNT), 16, null);
        y += 20;
        int half = (fw - 4) / 2;
        ui.primary(fx, y, half, Component.translatable(LCLang.ATM_TO_SAVINGS), accent, () -> money(PhoneActionPayload.Action.BANK_SAVINGS_IN));
        ui.secondary(fx + half + 4, y, half, Component.translatable(LCLang.ATM_TO_CHECKING), () -> money(PhoneActionPayload.Action.BANK_SAVINGS_OUT));
    }

    private void loan(PhoneUi ui, int y, int accent, BankSyncPayload bank, Money.Style style) {
        int fx = ui.x + 6;
        int fw = ui.w - 12;
        ui.text(Component.translatable(LCLang.ATM_LOAN).append(": " + Money.format(bank.loanDebt(), style)), fx, y, bank.loanDebt() > 0 ? PhoneUi.BAD : PhoneUi.TEXT);
        y += 12;
        y += ui.wrap(Component.translatable(LCLang.ATM_LOAN_INFO, Money.format(bank.maxLoan(), style),
                Money.formatPercent(bank.loanRatePercent(), style)), fx, y, fw, PhoneUi.SUB) + 4;
        ui.field("amount", fx, y, fw, Component.translatable(LCLang.ATM_AMOUNT), 16, null);
        y += 20;
        int half = (fw - 4) / 2;
        ui.primary(fx, y, half, Component.translatable(LCLang.ATM_TAKE_LOAN), accent, () -> money(PhoneActionPayload.Action.BANK_LOAN));
        ui.secondary(fx + half + 4, y, half, Component.translatable(LCLang.ATM_REPAY), () -> money(PhoneActionPayload.Action.BANK_REPAY));
    }

    private void money(PhoneActionPayload.Action action) {
        OptionalLong amount = amount();
        if (amount.isEmpty()) {
            screen.showFeedback(Component.translatable(LCLang.BANK_INVALID_AMOUNT), false);
            return;
        }
        ClientPhone.send(action, 0, amount.getAsLong(), "", "");
        setField("amount", "");
    }

    private void history(PhoneUi ui, int y, BankSyncPayload bank, Money.Style style) {
        List<Transaction> history = bank.history();
        if (history.isEmpty()) {
            ui.empty(y, Component.translatable(LCLang.ATM_HISTORY_EMPTY));
            return;
        }
        int top = ui.beginScroll("history", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        for (int i = history.size() - 1; i >= 0; i--) {
            Transaction transaction = history.get(i);
            ui.fill(ui.x, cy, ui.w, 22, PhoneUi.CARD);
            ui.fill(ui.x + 6, cy + 21, ui.w - 12, 1, PhoneUi.LINE);
            String amount = Money.formatSigned(transaction.amount(), style);
            int aw = ui.font.width(amount);
            ui.line(AtmScreen.describe(transaction), ui.x + 6, cy + 3, ui.w - 16 - aw, PhoneUi.TEXT);
            ui.small(Component.translatable(LCLang.ATM_HISTORY_DAY, transaction.day()), ui.x + 6, cy + 13, PhoneUi.SUB);
            ui.rightText(amount, ui.right() - 6, cy + 7, transaction.amount() >= 0 ? PhoneUi.GOOD : PhoneUi.TEXT);
            cy += 22;
        }
        ui.endScroll(cy);
    }
}
