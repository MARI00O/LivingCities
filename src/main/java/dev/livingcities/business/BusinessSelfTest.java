package dev.livingcities.business;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.network.s2c.BusinessStatePayload;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyKind;
import dev.livingcities.property.PropertyRecord;
import dev.livingcities.property.PropertyService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * {@code /lc business selftest}: runs the business simulation on free business properties of a generated city for two
 * made-up owners and checks its bookkeeping (account = profits − payouts, payouts owed to offline owners, stock never
 * negative, prices change sales, robberies are prevented by presence, bankruptcy, save/load round trip, closing).
 * Everything it creates is removed again. Needs a generated city with a free shop and a free office.
 */
public final class BusinessSelfTest {
    private static final UUID OWNER = UUID.nameUUIDFromBytes("livingcities-selftest-owner".getBytes());
    private static final UUID PARTNER = UUID.nameUUIDFromBytes("livingcities-selftest-partner".getBytes());

    private BusinessSelfTest() {
    }

    public static List<String> run(MinecraftServer server) {
        List<String> log = new ArrayList<>();
        int[] failures = {0};
        PropertyInfo shop = find(server, info -> BusinessType.of(info) == BusinessType.SHOP && BusinessService.definition(server, info).isPresent());
        PropertyInfo office = find(server, info -> BusinessType.of(info) == BusinessType.OFFICE);
        if (shop == null) {
            log.add("FAIL no free shop plot in any generated city (generate a city first)");
            return log;
        }
        PropertyRecord property = PropertyService.grantForTest(server, shop, OWNER, "SelfTestOwner");
        BusinessRecord record = BusinessService.business(server, shop.id());
        check(log, failures, record != null && property != null, "business created for " + shop.id());
        if (record == null) {
            return log;
        }
        try {
            check(log, failures, record.staff().size() == 1 && record.staff().get(0).skill() == 3, "starts with one skill-3 employee");
            int stocked = 0;
            for (int i = 0; i < record.stock.length; i++) {
                stocked += record.stock(i);
            }
            check(log, failures, stocked > 0, "starts with half stock (" + stocked + " lots)");

            // The server tick works off finished days by itself.
            long today = dev.livingcities.time.GameCalendar.day(server);
            record.lastProcessedDay = today - 2;
            BusinessService.processDays(server);
            check(log, failures, record.history().size() == 2 && record.lastProcessedDay == today, "day change processed 2 missed days");
            record.history.clear();

            // Co-owner shares the payouts.
            record.coOwners.put(PARTNER, "SelfTestPartner");
            long before = BusinessService.data(server).pendingAmount(OWNER) + BusinessService.data(server).pendingAmount(PARTNER);
            long balance0 = record.balance;
            BusinessService.adjustBalance(server, record, 50_000L);
            BusinessService.simulate(server, record, 7);
            List<BusinessRecord.DayReport> reports = record.history();
            long profits = 0L;
            long payouts = 0L;
            int sales = 0;
            for (BusinessRecord.DayReport report : reports) {
                profits += report.profit();
                payouts += report.payouts();
                sales += report.sales();
            }
            check(log, failures, reports.size() == 7, "7 day reports written");
            check(log, failures, record.balance == balance0 + 50_000L + profits - payouts,
                    "account " + record.balance + " = start + deposit + profits " + profits + " - payouts " + payouts);
            long after = BusinessService.data(server).pendingAmount(OWNER) + BusinessService.data(server).pendingAmount(PARTNER);
            check(log, failures, after - before == payouts, "payouts owed to offline owners: " + (after - before));
            check(log, failures, sales > 0, "customers bought something (" + sales + " sales in 7 days)");
            boolean nonNegative = true;
            for (int i = 0; i < record.stock.length; i++) {
                nonNegative &= record.stock[i] >= 0;
            }
            check(log, failures, nonNegative, "stock never negative");
            for (int i = reports.size() - 1; i >= 0; i--) {
                BusinessRecord.DayReport r = reports.get(i);
                log.add("info day " + (reports.size() - i) + ": revenue " + r.revenue() + ", wages " + r.wages() + ", stock " + r.stockCost()
                        + ", taxes " + r.taxes() + ", losses " + r.losses() + ", profit " + r.profit() + ", payout " + r.payouts()
                        + ", customers " + r.customers() + "/" + r.sales() + "/" + r.missed() + ", " + r.event());
            }

            // Prices: three times the price sells much less.
            int cheapSales = salesAt(server, record, 100);
            int dearSales = salesAt(server, record, 300);
            check(log, failures, dearSales < cheapSales, "price 300% sells less (" + dearSales + ") than 100% (" + cheapSales + ")");
            java.util.Arrays.fill(record.prices, 100);

            // Robbery without and with somebody there.
            BusinessService.forceEvent(server, record, BusinessEvent.ROBBERY);
            BusinessService.simulate(server, record, 1);
            check(log, failures, record.history().get(0).event() == BusinessEvent.ROBBERY, "robbery happens when nobody is there");
            BusinessService.forceEvent(server, record, BusinessEvent.ROBBERY);
            BusinessService.setPresence(server, record, OWNER, BusinessService.workTicks() + 1);
            BusinessService.simulate(server, record, 1);
            check(log, failures, record.history().get(0).event() == BusinessEvent.ROBBERY_PREVENTED, "robbery prevented by the owner's presence");
            BusinessService.forceEvent(server, record, BusinessEvent.INSPECTION_PASSED);
            BusinessService.simulate(server, record, 1);
            BusinessEvent inspection = record.history().get(0).event();
            check(log, failures, inspection == BusinessEvent.INSPECTION_PASSED || inspection == BusinessEvent.INSPECTION_FINED,
                    "inspection rolled: " + inspection);

            // Employee paid for a day worked.
            UUID worker = UUID.nameUUIDFromBytes("livingcities-selftest-worker".getBytes());
            record.coOwners.remove(PARTNER);
            BusinessRecord.Employee employee = new BusinessRecord.Employee("SelfTestWorker", 2_000L);
            record.employees.put(worker, employee);
            BusinessService.adjustBalance(server, record, 100_000L);
            BusinessService.setPresence(server, record, worker, BusinessService.workTicks() + 1);
            BusinessService.simulate(server, record, 1);
            check(log, failures, employee.daysWorked == 1 && employee.earned == 2_000L
                    && BusinessService.data(server).pendingAmount(worker) == 2_000L, "employee paid 2000 for the day worked");
            BusinessService.data(server).takePending(worker);
            record.employees.remove(worker);

            // Bankruptcy: a deep negative account makes the staff quit.
            BusinessService.adjustBalance(server, record, -record.balance - 10_000_000L);
            record.autoRestock = false;
            BusinessService.simulate(server, record, dev.livingcities.config.LCGameplayConfig.BUSINESS.bankruptcyDays.get());
            check(log, failures, record.staff().isEmpty(), "staff quit after " + record.negativeDays + " negative days");
            BusinessService.simulate(server, record, 1);
            check(log, failures, record.history().get(0).customers() == 0, "no customers without staff");

            // Network round trip of the screen state.
            BusinessStatePayload.Detail detail = BusinessService.detail(server, record, OWNER, "ru_ru");
            BusinessStatePayload payload = new BusinessStatePayload(true, List.of(), List.of(),
                    java.util.Optional.ofNullable(detail), BusinessStatePayload.Limits.NONE);
            net.minecraft.network.RegistryFriendlyByteBuf buf = new net.minecraft.network.RegistryFriendlyByteBuf(
                    io.netty.buffer.Unpooled.buffer(), server.registryAccess());
            BusinessStatePayload.STREAM_CODEC.encode(buf, payload);
            BusinessStatePayload decoded = BusinessStatePayload.STREAM_CODEC.decode(buf);
            BusinessStatePayload.Detail back = decoded.detail().orElse(null);
            check(log, failures, detail != null && back != null && buf.readableBytes() == 0 && back.balance() == detail.balance()
                    && back.history().equals(detail.history()) && back.offers().size() == detail.offers().size()
                    && back.staff().equals(detail.staff()) && back.candidates().equals(detail.candidates()),
                    "screen state survives the network codec (" + buf.writerIndex() + " bytes, " + (back == null ? 0 : back.candidates().size())
                            + " applicants)");

            // Save / load round trip.
            CompoundTag saved = record.save();
            BusinessRecord loaded = BusinessRecord.load(saved);
            check(log, failures, loaded != null && loaded.save().equals(saved), "save/load round trip");

            if (office != null) {
                PropertyService.grantForTest(server, office, OWNER, "SelfTestOwner");
                BusinessRecord desk = BusinessService.business(server, office.id());
                if (desk != null) {
                    BusinessService.simulate(server, desk, 3);
                    long officeRevenue = desk.history().stream().mapToLong(BusinessRecord.DayReport::revenue).sum();
                    check(log, failures, officeRevenue > 0, "office earned fees: " + officeRevenue);
                    PropertyRecord officeRecord = PropertyService.data(server).get(office.id());
                    PropertyService.vacate(server, officeRecord, office, false);
                    check(log, failures, BusinessService.data(server).get(office.id()) == null, "office closed with its property");
                }
            } else {
                log.add("skip no free office unit found");
            }
        } finally {
            PropertyRecord current = PropertyService.data(server).get(shop.id());
            if (current != null) {
                PropertyService.vacate(server, current, shop, false);
            }
            check(log, failures, BusinessService.data(server).get(shop.id()) == null, "shop closed with its property");
            BusinessService.data(server).takePending(OWNER);
            BusinessService.data(server).takePending(PARTNER);
        }
        log.add(failures[0] == 0 ? "ALL PASSED" : failures[0] + " FAILED");
        return log;
    }

    private static int salesAt(MinecraftServer server, BusinessRecord record, int price) {
        java.util.Arrays.fill(record.prices, price);
        int[] saved = record.stock.clone();
        int total = 0;
        long balance = record.balance;
        for (int i = 0; i < 5; i++) {
            BusinessService.adjustBalance(server, record, 1_000_000L);
            BusinessService.simulate(server, record, 1);
            total += record.history().get(0).sales();
            record.stock = saved.clone();
        }
        record.balance = balance;
        return total;
    }

    private static void check(List<String> log, int[] failures, boolean ok, String what) {
        log.add((ok ? "ok   " : "FAIL ") + what);
        if (!ok) {
            failures[0]++;
        }
    }

    private static PropertyInfo find(MinecraftServer server, Predicate<PropertyInfo> filter) {
        for (CityRecord city : CityRegistry.data(server).cities()) {
            for (PropertyInfo info : PropertyCatalog.of(city).all()) {
                if (info.kind() == PropertyKind.BUSINESS && !info.occupied() && PropertyService.data(server).get(info.id()) == null
                        && filter.test(info)) {
                    return info;
                }
            }
        }
        return null;
    }
}
