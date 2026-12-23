package dev.livingcities.economy;

import dev.livingcities.lang.LCLang;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.regex.Pattern;

/**
 * Money helpers. All amounts are {@code long} cents; floating point is never used to store money.
 * <p>
 * Number formatting depends on the reader's language: English uses {@code $1,234.56}, Russian uses
 * {@code 1 234,56 $}. Server code formats with the receiving player's language; client code uses the
 * selected game language via {@link #localStyle()}.
 */
public final class Money {
    /** Upper bound for any single balance or amount: 10 trillion dollars. */
    public static final long MAX_AMOUNT = 1_000_000_000_000_000L;

    private static final Pattern AMOUNT = Pattern.compile("\\d{1,15}([.,]\\d{1,2})?");

    /** Formatting conventions of a language. */
    public enum Style {
        EN, RU
    }

    private Money() {
    }

    public static String format(long cents, Style style) {
        boolean negative = cents < 0;
        long abs = cents == Long.MIN_VALUE ? Long.MAX_VALUE : Math.abs(cents);
        long units = abs / 100;
        long fraction = abs % 100;
        String grouped = group(units, style == Style.RU ? ' ' : ',');
        String number = grouped + (style == Style.RU ? ',' : '.') + (fraction < 10 ? "0" : "") + fraction;
        String sign = negative ? "-" : "";
        return style == Style.RU ? sign + number + " $" : sign + "$" + number;
    }

    /** Signed format with an explicit {@code +} for positive values (history lists). */
    public static String formatSigned(long cents, Style style) {
        return (cents > 0 ? "+" : "") + format(cents, style);
    }

    public static Component text(long cents, Style style) {
        return Component.literal(format(cents, style));
    }

    public static Component text(long cents, ServerPlayer reader) {
        return text(cents, styleOf(reader));
    }

    /** Formats a percentage such as {@code 0.1} or {@code 1,5} without trailing zeros. */
    public static String formatPercent(double percent, Style style) {
        String plain = BigDecimal.valueOf(percent).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        return style == Style.RU ? plain.replace('.', ',') : plain;
    }

    public static Style styleOf(ServerPlayer player) {
        String language = player.clientInformation().language();
        return styleOfLanguage(language);
    }

    public static Style styleOf(CommandSourceStack source) {
        return source.getEntity() instanceof ServerPlayer player ? styleOf(player) : Style.EN;
    }

    public static Style styleOfLanguage(String languageCode) {
        return languageCode != null && languageCode.toLowerCase(Locale.ROOT).startsWith("ru") ? Style.RU : Style.EN;
    }

    /**
     * Style of the language currently loaded in this JVM. On the client this is the selected game language
     * (each language file defines {@code livingcities.money.style}); on a dedicated server it is English.
     */
    public static Style localStyle() {
        return "ru".equals(Language.getInstance().getOrDefault(LCLang.MONEY_STYLE, "en")) ? Style.RU : Style.EN;
    }

    /**
     * Parses user input such as {@code 150}, {@code 12.5}, {@code 12,50} or {@code $1 000} into cents.
     * Returns empty for malformed or out-of-range input.
     */
    public static OptionalLong parse(String input) {
        if (input == null) {
            return OptionalLong.empty();
        }
        String cleaned = input.trim().replace("$", "").replace(" ", "").replace("\u00A0", "");
        if (!AMOUNT.matcher(cleaned).matches()) {
            return OptionalLong.empty();
        }
        try {
            BigDecimal value = new BigDecimal(cleaned.replace(',', '.')).movePointRight(2);
            long cents = value.longValueExact();
            return cents <= MAX_AMOUNT ? OptionalLong.of(cents) : OptionalLong.empty();
        } catch (ArithmeticException | NumberFormatException e) {
            return OptionalLong.empty();
        }
    }

    /** {@code amount * percent / 100}, rounded with the given mode, never negative. */
    public static long percentOf(long amount, double percent, RoundingMode mode) {
        if (amount <= 0 || percent <= 0) {
            return 0L;
        }
        return BigDecimal.valueOf(amount)
                .multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 0, mode)
                .min(BigDecimal.valueOf(MAX_AMOUNT))
                .longValueExact();
    }

    private static String group(long value, char separator) {
        String digits = Long.toString(value);
        StringBuilder out = new StringBuilder(digits.length() + digits.length() / 3);
        int firstGroup = digits.length() % 3 == 0 ? 3 : digits.length() % 3;
        out.append(digits, 0, firstGroup);
        for (int i = firstGroup; i < digits.length(); i += 3) {
            out.append(separator).append(digits, i, i + 3);
        }
        return out.toString();
    }
}
