package dev.livingcities.job;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.economy.Denomination;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.shop.ShopDefinition;
import dev.livingcities.shop.ShopOffer;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Creates and checks desk tasks: cash register, cash counting, lessons, diagnoses and cooking orders. */
final class JobDesk {
    private static final ResourceLocation GROCERY = ResourceLocation.fromNamespaceAndPath("livingcities", "grocery");
    private static final long[] PAYMENTS = {500L, 1_000L, 2_000L, 5_000L, 10_000L};
    private static final int MAX_CHOICES = 8;

    private JobDesk() {
    }

    /** A new task for the shift, or {@code null} if the job has no usable content. */
    @Nullable
    static DeskTask create(ServerPlayer player, ActiveShift shift, int level, RandomSource random) {
        JobDefinition.Task task = shift.definition.task();
        return switch (task.type()) {
            case REGISTER -> register(player, shift, level, random);
            case CASH_COUNT -> cashCount(player, task, level, random);
            case LESSON -> lesson(level, random);
            case DIAGNOSIS -> diagnosis(task, random);
            case COOKING -> cooking(task, random);
            case PATROL -> task.entries().size() >= 2 ? report(task, random) : null;
            default -> null;
        };
    }

    /** Something a served visitor carries away, for jobs whose task does not name goods. */
    static ItemStack goodsFor(TaskType type, RandomSource random) {
        return switch (type) {
            case COOKING -> new ItemStack(switch (random.nextInt(6)) {
                case 0 -> Items.BREAD;
                case 1 -> Items.COOKED_BEEF;
                case 2 -> Items.MUSHROOM_STEW;
                case 3 -> Items.BAKED_POTATO;
                case 4 -> Items.PUMPKIN_PIE;
                default -> Items.COOKED_CHICKEN;
            });
            case CASH_COUNT -> new ItemStack(Items.PAPER);
            case LESSON -> new ItemStack(Items.BOOK);
            case DIAGNOSIS -> new ItemStack(random.nextBoolean() ? Items.PAPER : Items.GLASS_BOTTLE);
            default -> ItemStack.EMPTY;
        };
    }

    // ------------------------------------------------------------------------------------------------ register

    private record Product(ItemStack item, long price) {
    }

    private static DeskTask register(ServerPlayer player, ActiveShift shift, int level, RandomSource random) {
        List<Product> products = products(player, shift);
        int kinds = 1 + random.nextInt(Math.max(1, Math.min(shift.definition.task().size(), 2 + level)));
        List<Component> lines = new ArrayList<>();
        long total = 0L;
        List<Product> pool = new ArrayList<>(products);
        Collections.shuffle(pool, new java.util.Random(random.nextLong()));
        for (int i = 0; i < kinds && i < pool.size(); i++) {
            Product product = pool.get(i);
            int count = 1 + random.nextInt(3);
            long cost = product.price * count;
            total += cost;
            lines.add(Component.translatable(LCLang.JOB_DESK_RECEIPT_LINE, count, product.item.getHoverName(), Money.text(cost, player)));
        }
        long paid = total;
        while (paid <= total) {
            long note = PAYMENTS[random.nextInt(PAYMENTS.length)];
            paid = (total / note + 1) * note;
            if (paid - total > 10_000L) {
                paid = total;
            }
        }
        lines.add(Component.translatable(LCLang.JOB_DESK_RECEIPT_TOTAL, Money.text(total, player)));
        lines.add(Component.translatable(LCLang.JOB_DESK_CUSTOMER_PAYS, Money.text(paid, player)));
        DeskTask result = new DeskTask(TaskType.REGISTER, Component.translatable(LCLang.JOB_DESK_REGISTER_PROMPT), lines, List.of(),
                paid - total, new int[0]);
        if (!pool.isEmpty()) {
            result.goods = pool.getFirst().item.copyWithCount(1);
        }
        return result;
    }

    /** Products of the workplace's shop, the default grocery, any shop, or a fallback list. */
    private static List<Product> products(ServerPlayer player, ActiveShift shift) {
        Optional<Registry<ShopDefinition>> shops = player.server.registryAccess().registry(LCDatapackRegistries.SHOP);
        ShopDefinition shop = null;
        if (shops.isPresent()) {
            if (shift.workplace.city().isPresent() && shift.workplace.plot() >= 0) {
                CityRecord city = CityRegistry.get(player.server, shift.workplace.city().get());
                if (city != null && shift.workplace.plot() < city.plots().size()) {
                    Optional<ResourceLocation> id = city.plot(shift.workplace.plot()).shop();
                    if (id.isPresent()) {
                        shop = shops.get().get(id.get());
                    }
                }
            }
            if (shop == null) {
                shop = shops.get().get(GROCERY);
            }
            if (shop == null) {
                shop = shops.get().stream().findFirst().orElse(null);
            }
        }
        List<Product> products = new ArrayList<>();
        if (shop != null) {
            for (ShopOffer offer : shop.offers()) {
                if (offer.buyPrice() > 0 && !offer.item().isEmpty()) {
                    products.add(new Product(offer.item(), offer.buyPrice() / Math.max(1, offer.item().getCount())));
                }
            }
        }
        if (products.isEmpty()) {
            products.add(new Product(new ItemStack(Items.BREAD), 250L));
            products.add(new Product(new ItemStack(Items.APPLE), 120L));
            products.add(new Product(new ItemStack(Items.MILK_BUCKET), 399L));
        }
        return products;
    }

    // ------------------------------------------------------------------------------------------------ cash count

    private static DeskTask cashCount(ServerPlayer player, JobDefinition.Task task, int level, RandomSource random) {
        List<Denomination> denominations = new ArrayList<>(Denomination.descending());
        Collections.shuffle(denominations, new java.util.Random(random.nextLong()));
        int kinds = Math.min(denominations.size(), Math.min(task.size(), 2 + level));
        List<Denomination> picked = new ArrayList<>(denominations.subList(0, Math.max(2, kinds)));
        picked.sort((a, b) -> Long.compare(b.value(), a.value()));
        List<Component> lines = new ArrayList<>();
        long total = 0L;
        for (Denomination denomination : picked) {
            int count = 1 + random.nextInt(9);
            total += denomination.value() * count;
            lines.add(Component.translatable(denomination.isCoin() ? LCLang.JOB_DESK_CASH_COINS : LCLang.JOB_DESK_CASH_NOTES,
                    count, Money.text(denomination.value(), player)));
        }
        return new DeskTask(TaskType.CASH_COUNT, Component.translatable(LCLang.JOB_DESK_CASH_PROMPT), lines, List.of(),
                total, new int[0]);
    }

    // ------------------------------------------------------------------------------------------------ lesson

    private static DeskTask lesson(int level, RandomSource random) {
        int kind = random.nextInt(Math.min(4, 2 + level));
        int a;
        int b;
        int answer;
        String symbol;
        switch (kind) {
            case 0 -> {
                a = 2 + random.nextInt(10 + 10 * level);
                b = 2 + random.nextInt(10 + 10 * level);
                answer = a + b;
                symbol = "+";
            }
            case 1 -> {
                a = 10 + random.nextInt(20 + 10 * level);
                b = 1 + random.nextInt(a - 1);
                answer = a - b;
                symbol = "−";
            }
            case 2 -> {
                a = 2 + random.nextInt(8 + level);
                b = 2 + random.nextInt(8);
                answer = a * b;
                symbol = "×";
            }
            default -> {
                b = 2 + random.nextInt(8);
                answer = 2 + random.nextInt(9 + level);
                a = answer * b;
                symbol = "÷";
            }
        }
        Set<Integer> options = new LinkedHashSet<>();
        options.add(answer);
        while (options.size() < 4) {
            int delta = 1 + random.nextInt(Math.max(3, answer / 4 + 1));
            int wrong = random.nextBoolean() ? answer + delta : answer - delta;
            if (wrong >= 0) {
                options.add(wrong);
            }
        }
        List<Integer> shuffled = new ArrayList<>(options);
        Collections.shuffle(shuffled, new java.util.Random(random.nextLong()));
        List<Component> choices = shuffled.stream().map(value -> (Component) Component.literal(Integer.toString(value))).toList();
        Component question = Component.literal(a + " " + symbol + " " + b + " = ?");
        return new DeskTask(TaskType.LESSON, Component.translatable(LCLang.JOB_DESK_LESSON_PROMPT, question), List.of(),
                choices, 0L, new int[]{shuffled.indexOf(answer)});
    }

    // ------------------------------------------------------------------------------------------------ diagnosis

    private static DeskTask diagnosis(JobDefinition.Task task, RandomSource random) {
        List<JobDefinition.Entry> entries = task.entries();
        JobDefinition.Entry patient = entries.get(random.nextInt(entries.size()));
        Component correct = patient.parts().getFirst();
        List<Component> options = new ArrayList<>();
        options.add(correct);
        List<JobDefinition.Entry> others = new ArrayList<>(entries);
        Collections.shuffle(others, new java.util.Random(random.nextLong()));
        for (JobDefinition.Entry other : others) {
            Component treatment = other.parts().getFirst();
            if (options.size() < 4 && options.stream().noneMatch(c -> c.equals(treatment))) {
                options.add(treatment);
            }
        }
        Collections.shuffle(options, new java.util.Random(random.nextLong()));
        return new DeskTask(TaskType.DIAGNOSIS, Component.translatable(LCLang.JOB_DESK_DIAGNOSIS_PROMPT, patient.label()),
                List.of(), options, 0L, new int[]{options.indexOf(correct)});
    }

    // ------------------------------------------------------------------------------------------------ police report

    /** A citizen reports a situation to a police officer (entries: situation → the right reaction). */
    private static DeskTask report(JobDefinition.Task task, RandomSource random) {
        List<JobDefinition.Entry> entries = task.entries();
        JobDefinition.Entry report = entries.get(random.nextInt(entries.size()));
        Component correct = report.parts().getFirst();
        List<Component> options = new ArrayList<>();
        options.add(correct);
        List<JobDefinition.Entry> others = new ArrayList<>(entries);
        Collections.shuffle(others, new java.util.Random(random.nextLong()));
        for (JobDefinition.Entry other : others) {
            Component reaction = other.parts().getFirst();
            if (options.size() < 4 && options.stream().noneMatch(c -> c.equals(reaction))) {
                options.add(reaction);
            }
        }
        Collections.shuffle(options, new java.util.Random(random.nextLong()));
        return new DeskTask(TaskType.PATROL, Component.translatable(LCLang.JOB_DESK_REPORT_PROMPT, report.label()),
                List.of(), options, 0L, new int[]{options.indexOf(correct)});
    }

    // ------------------------------------------------------------------------------------------------ cooking

    private static DeskTask cooking(JobDefinition.Task task, RandomSource random) {
        List<JobDefinition.Entry> entries = task.entries();
        JobDefinition.Entry order = entries.get(random.nextInt(entries.size()));
        List<Component> pool = new ArrayList<>();
        for (Component part : order.parts()) {
            if (!pool.contains(part)) {
                pool.add(part);
            }
        }
        List<Component> extras = new ArrayList<>();
        for (JobDefinition.Entry entry : entries) {
            for (Component part : entry.parts()) {
                if (!pool.contains(part) && !extras.contains(part)) {
                    extras.add(part);
                }
            }
        }
        Collections.shuffle(extras, new java.util.Random(random.nextLong()));
        for (Component extra : extras) {
            if (pool.size() >= MAX_CHOICES) {
                break;
            }
            pool.add(extra);
        }
        Collections.shuffle(pool, new java.util.Random(random.nextLong()));
        int[] sequence = new int[order.parts().size()];
        for (int i = 0; i < sequence.length; i++) {
            sequence[i] = pool.indexOf(order.parts().get(i));
        }
        Component recipe = ComponentUtils.formatList(order.parts(), Component.literal(" → "));
        return new DeskTask(TaskType.COOKING, Component.translatable(LCLang.JOB_DESK_COOKING_PROMPT, order.label()),
                List.of(Component.translatable(LCLang.JOB_DESK_COOKING_RECIPE, recipe)), pool, 0L, sequence);
    }

    /** Extra lines that depend on the progress (cooking). */
    static List<Component> progressLines(DeskTask task) {
        if (task.type == TaskType.COOKING) {
            return List.of(Component.translatable(LCLang.JOB_DESK_COOKING_PROGRESS, task.progress, task.sequence.length));
        }
        return List.of();
    }
}
