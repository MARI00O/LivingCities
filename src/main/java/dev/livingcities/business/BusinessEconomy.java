package dev.livingcities.business;

import dev.livingcities.city.District;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyService;
import dev.livingcities.shop.ShopDefinition;
import dev.livingcities.shop.ShopOffer;
import dev.livingcities.time.GameCalendar;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The daily business simulation: customers depending on type, district, weekday, staff and prices; sales from stock;
 * wages; restocking; licence fee and profit tax; random events; payouts to the owners. Server thread only.
 */
final class BusinessEconomy {
    /** Customers one partner or employee on site serves in a day (shops) or clients (offices). */
    private static final int PLAYER_CAPACITY = 25;
    private static final int PLAYER_OFFICE_CAPACITY = 3;

    private BusinessEconomy() {
    }

    /** What several processed days add up to, reported once at the end. */
    static final class Summary {
        long profit;
        long revenue;
        int days;
        final Map<UUID, Long> payouts = new LinkedHashMap<>();
        final Map<UUID, Long> wages = new LinkedHashMap<>();
        final Map<UUID, Long> unpaid = new LinkedHashMap<>();
        final Set<BusinessEvent> events = EnumSet.noneOf(BusinessEvent.class);
        long fines;
        long robbed;
        boolean staffQuit;
    }

    /** Customers a citizen on staff serves per day. */
    static int staffCapacity(BusinessType type, int skill) {
        return type == BusinessType.OFFICE ? 1 + skill / 2 : 10 + 4 * skill;
    }

    static double districtFactor(District district) {
        return switch (district) {
            case DOWNTOWN -> 1.4D;
            case COMMERCIAL -> 1.25D;
            case RESIDENTIAL -> 0.9D;
            case INDUSTRIAL -> 0.7D;
            case PUBLIC -> 1.0D;
        };
    }

    static int baseCustomers(BusinessType type) {
        LCGameplayConfig.Business config = LCGameplayConfig.BUSINESS;
        return switch (type) {
            case SHOP -> config.shopCustomers.get();
            case CAFE -> config.cafeCustomers.get();
            case GAS_STATION -> config.gasStationCustomers.get();
            case OFFICE -> config.officeClients.get();
        };
    }

    /** Chance that a customer accepts the price: 90 % at the standard price, falling with the square of the markup. */
    static double acceptance(int percent) {
        double ratio = 100.0D / Math.max(1, percent);
        return Math.min(1.0D, 0.9D * ratio * ratio);
    }

    private static BusinessEvent rollEvent(RandomSource random, BusinessRecord record) {
        if (record.forcedEvent != null) {
            BusinessEvent forced = record.forcedEvent;
            record.forcedEvent = null;
            return forced;
        }
        if (random.nextInt(100) >= LCGameplayConfig.BUSINESS.eventChancePercent.get()) {
            return BusinessEvent.NONE;
        }
        int roll = random.nextInt(100);
        if (roll < 30) {
            return BusinessEvent.SALES_BOOM;
        }
        if (roll < 50) {
            return BusinessEvent.SLOW_DAY;
        }
        if (roll < 75) {
            return BusinessEvent.INSPECTION_PASSED;
        }
        if (roll < 90) {
            return BusinessEvent.ROBBERY;
        }
        return BusinessEvent.STAFF_SICK;
    }

    /**
     * Works out one finished day.
     *
     * @param live whether this is the day the live counter takings and today's presence belong to
     */
    static void day(MinecraftServer server, BusinessRecord record, PropertyInfo info, long day, boolean live, Summary summary) {
        LCGameplayConfig.Business config = LCGameplayConfig.BUSINESS;
        BusinessType type = BusinessType.of(info);
        if (type == null) {
            return;
        }
        RandomSource random = RandomSource.create(record.id().toString().hashCode() * 31L + day * 1_000_003L);
        BusinessEvent event = rollEvent(random, record);
        int workTicks = BusinessService.workTicks();

        // Who was there: partners and employees who spent long enough inside today.
        List<UUID> partnersThere = new ArrayList<>();
        List<UUID> employeesThere = new ArrayList<>();
        if (live) {
            for (UUID partner : record.partners()) {
                if (record.presenceTicks(partner) >= Math.max(1, workTicks)) {
                    partnersThere.add(partner);
                }
            }
            for (UUID employee : record.employees.keySet()) {
                if (record.presenceTicks(employee) >= Math.max(1, workTicks)) {
                    employeesThere.add(employee);
                }
            }
        }
        int playersThere = partnersThere.size() + employeesThere.size();

        List<BusinessRecord.StaffMember> working = new ArrayList<>(record.staff);
        if (event == BusinessEvent.STAFF_SICK) {
            if (working.isEmpty()) {
                event = BusinessEvent.NONE;
            } else {
                working.remove(random.nextInt(working.size()));
            }
        }
        int capacity = playersThere * (type == BusinessType.OFFICE ? PLAYER_OFFICE_CAPACITY : PLAYER_CAPACITY);
        int skillSum = 3 * playersThere;
        for (BusinessRecord.StaffMember member : working) {
            capacity += staffCapacity(type, member.skill());
            skillSum += member.skill();
        }
        int workers = working.size() + playersThere;
        double skill = workers == 0 ? 0.0D : (double) skillSum / workers;

        double customersFactor = config.incomeMultiplier.get() * districtFactor(info.district()) * (0.8D + 0.08D * skill)
                * (0.85D + random.nextDouble() * 0.3D);
        if (type != BusinessType.OFFICE && GameCalendar.isWeekend(day)) {
            customersFactor *= 1.2D;
        }
        if (event == BusinessEvent.SALES_BOOM) {
            customersFactor *= 2.0D;
        } else if (event == BusinessEvent.SLOW_DAY) {
            customersFactor *= 0.5D;
        }
        int customers = workers == 0 ? 0 : (int) Math.round(baseCustomers(type) * customersFactor);
        int served = Math.min(customers, capacity);
        int missed = customers - served;
        long revenue = 0L;
        long other = 0L;
        int sales = 0;

        Optional<ShopDefinition> definition = BusinessService.definition(server, info);
        List<ShopOffer> offers = definition.map(ShopDefinition::offers).orElse(List.of());
        record.resize(type == BusinessType.OFFICE ? Math.max(1, record.prices.length) : offers.size());
        if (type == BusinessType.OFFICE) {
            long fee = Math.max(0L, Math.round(config.officeFee.get() * record.price(0) / 100.0D));
            double accept = acceptance(record.price(0));
            for (int i = 0; i < served; i++) {
                if (random.nextDouble() < accept) {
                    revenue += fee;
                    sales++;
                }
            }
        } else {
            long spend = config.customerSpend.get();
            List<Integer> inStock = new ArrayList<>();
            for (int c = 0; c < served; c++) {
                inStock.clear();
                for (int i = 0; i < offers.size(); i++) {
                    if (offers.get(i).isSold() && record.stock[i] > 0) {
                        inStock.add(i);
                    }
                }
                if (inStock.isEmpty()) {
                    missed += served - c;
                    break;
                }
                int index = inStock.get(random.nextInt(inStock.size()));
                ShopOffer offer = offers.get(index);
                if (random.nextDouble() >= acceptance(record.price(index))) {
                    continue;
                }
                int lots = (int) Mth.clamp(spend / Math.max(1L, offer.buyPrice()), 1L, record.stock[index]);
                revenue += BusinessService.unitPrice(offer, record.price(index)) * lots;
                record.stock[index] -= lots;
                sales++;
            }
            // Goods bought from players that the business does not sell itself go to wholesalers.
            for (int i = 0; i < offers.size(); i++) {
                ShopOffer offer = offers.get(i);
                if (offer.isBought() && !offer.isSold() && record.stock[i] > 0) {
                    other += Math.round(offer.sellPrice() * (double) record.stock[i] * config.resalePercent.get() / 100.0D);
                    record.stock[i] = 0;
                }
            }
        }
        long stockCost = 0L;
        long wages = 0L;
        if (live) {
            revenue += record.todayRevenue;
            sales += record.todaySales;
            other += record.todayOther;
            stockCost += record.todayStockCost;
            wages += record.todayWages;
        }
        // Live takings and live purchases are already on the account.
        long liveIncome = live ? record.todayRevenue + record.todayOther : 0L;
        long liveCosts = live ? record.todayStockCost + record.todayWages : 0L;

        long losses = 0L;
        if (event == BusinessEvent.ROBBERY) {
            if (playersThere > 0) {
                event = BusinessEvent.ROBBERY_PREVENTED;
            } else {
                int percent = 10 + random.nextInt(Math.max(1, config.robberyMaxPercent.get() - 9));
                long taken = Math.round(revenue * Math.min(percent, config.robberyMaxPercent.get()) / 100.0D);
                losses += taken;
                summary.robbed += taken;
                for (int i = 0; i < record.stock.length; i++) {
                    record.stock[i] -= record.stock[i] * random.nextInt(20) / 100;
                }
            }
        } else if (event == BusinessEvent.INSPECTION_PASSED) {
            double pass = working.isEmpty() && playersThere == 0 ? 0.2D : 0.35D + 0.12D * skill + (partnersThere.isEmpty() ? 0.0D : 0.15D);
            if (random.nextDouble() >= pass) {
                event = BusinessEvent.INSPECTION_FINED;
                losses += config.inspectionFine.get();
                summary.fines += config.inspectionFine.get();
            }
        }

        // Wages of the hired citizens (also the one who was sick).
        for (BusinessRecord.StaffMember member : record.staff) {
            wages += member.wage();
        }
        record.balance += revenue + other - liveIncome - losses - (wages - (live ? record.todayWages : 0L));
        // Players employed there are paid for days they worked, as long as the account can pay.
        for (UUID employee : employeesThere) {
            BusinessRecord.Employee worker = record.employees.get(employee);
            if (worker == null || worker.wage <= 0) {
                continue;
            }
            worker.daysWorked++;
            if (record.balance >= worker.wage) {
                record.balance -= worker.wage;
                wages += worker.wage;
                worker.earned += worker.wage;
                summary.wages.merge(employee, worker.wage, Long::sum);
            } else {
                summary.unpaid.merge(employee, worker.wage, Long::sum);
            }
        }
        for (UUID employee : employeesThere) {
            BusinessRecord.Employee worker = record.employees.get(employee);
            if (worker != null && worker.wage <= 0) {
                worker.daysWorked++;
            }
        }

        // Restock to the maximum at the wholesale price, as far as the account allows.
        if (record.autoRestock && !offers.isEmpty()) {
            for (int i = 0; i < offers.size(); i++) {
                ShopOffer offer = offers.get(i);
                int need = offer.maxStock() - record.stock[i];
                if (!offer.isSold() || need <= 0 || record.balance <= 0) {
                    continue;
                }
                long cost = BusinessService.wholesale(offer);
                int lots = (int) Math.min(need, record.balance / cost);
                record.stock[i] += lots;
                record.balance -= cost * lots;
                stockCost += cost * lots;
            }
        }

        long license = config.licenseFee.get();
        long beforeTax = revenue + other - losses - wages - stockCost - license;
        long tax = beforeTax > 0 ? Math.round(beforeTax * config.taxPercent.get() / 100.0D) : 0L;
        record.balance -= license + tax;
        long profit = beforeTax - tax;

        long payouts = 0L;
        if (profit > 0 && record.payoutPercent > 0 && record.balance > 0) {
            payouts = Math.min(record.balance, Math.round(profit * record.payoutPercent / 100.0D));
            List<UUID> partners = record.partners();
            long share = payouts / partners.size();
            for (UUID partner : partners) {
                long part = partner.equals(record.owner) ? payouts - share * (partners.size() - 1) : share;
                summary.payouts.merge(partner, part, Long::sum);
            }
            record.balance -= payouts;
        }

        if (record.balance < 0) {
            record.negativeDays++;
            if (record.negativeDays >= config.bankruptcyDays.get() && !record.staff.isEmpty()) {
                record.staff.clear();
                summary.staffQuit = true;
            }
        } else {
            record.negativeDays = 0;
        }
        if (event != BusinessEvent.NONE) {
            summary.events.add(event);
        }
        summary.profit += profit;
        summary.revenue += revenue;
        summary.days++;
        record.addReport(new BusinessRecord.DayReport(day, revenue, other, wages, stockCost, license + tax, losses, payouts, event,
                customers, sales, missed));
    }

    /** Pays out and tells everybody what happened. */
    static void report(MinecraftServer server, BusinessRecord record, PropertyInfo info, Summary summary, int days) {
        Component label = info.label();
        summary.payouts.forEach((partner, amount) -> BusinessService.pay(server, partner, amount, TransactionType.BUSINESS_PAYOUT,
                Component.translatable(LCLang.BUSINESS_PAYOUT_RECEIVED, label, BusinessService.money(server, partner, amount), days)));
        summary.wages.forEach((employee, amount) -> BusinessService.pay(server, employee, amount, TransactionType.BUSINESS_WAGE,
                Component.translatable(LCLang.BUSINESS_WAGE_RECEIVED, label, BusinessService.money(server, employee, amount))));
        summary.unpaid.forEach((employee, amount) -> {
            PropertyService.notifyPlayer(server, employee, Component.translatable(LCLang.BUSINESS_WAGE_UNPAID, label,
                    BusinessService.money(server, employee, amount)));
            PropertyService.notifyPlayer(server, record.owner, Component.translatable(LCLang.BUSINESS_WAGE_UNPAID_OWNER, label,
                    record.employees.containsKey(employee) ? record.employees.get(employee).name : "?"));
        });
        for (UUID partner : record.partners()) {
            if (summary.events.contains(BusinessEvent.ROBBERY)) {
                PropertyService.notifyPlayer(server, partner, Component.translatable(LCLang.BUSINESS_NOTICE_ROBBERY, label,
                        BusinessService.money(server, partner, summary.robbed)));
            }
            if (summary.events.contains(BusinessEvent.INSPECTION_FINED)) {
                PropertyService.notifyPlayer(server, partner, Component.translatable(LCLang.BUSINESS_NOTICE_FINED, label,
                        BusinessService.money(server, partner, summary.fines)));
            }
            if (summary.staffQuit) {
                PropertyService.notifyPlayer(server, partner, Component.translatable(LCLang.BUSINESS_NOTICE_STAFF_QUIT, label,
                        LCGameplayConfig.BUSINESS.bankruptcyDays.get()));
            } else if (record.balance < 0) {
                PropertyService.notifyPlayer(server, partner, Component.translatable(LCLang.BUSINESS_NOTICE_NEGATIVE, label,
                        BusinessService.money(server, partner, record.balance)));
            }
            ServerPlayer online = server.getPlayerList().getPlayer(partner);
            if (online != null) {
                Component title = Component.translatable(LCLang.BUSINESS_TOAST_DAY, label);
                Component text = Component.translatable(summary.profit >= 0 ? LCLang.BUSINESS_TOAST_PROFIT : LCLang.BUSINESS_TOAST_LOSS,
                        Money.text(Math.abs(summary.profit), online), Money.text(summary.revenue, online));
                LCNetwork.sendToPlayer(online, new ToastPayload(title, text));
            }
        }
    }
}
