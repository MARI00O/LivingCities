package dev.livingcities.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Gameplay tuning ({@code config/livingcities-common.toml}), editable from the main menu via
 * Mods → LivingCities → Config.
 * <p>
 * LivingCities is single-player focused. Values are read by the logical server (the integrated server in
 * single-player, or the host in LAN). Clients never use these values for gameplay decisions; anything they need
 * to display is sent to them. Money values are in minor units (cents): {@code 100000} means {@code 1,000.00}.
 */
public final class LCGameplayConfig {
    public static final City CITY;
    public static final Citizens CITIZENS;
    public static final Social SOCIAL;
    public static final Quests QUESTS;
    public static final Crime CRIME;
    public static final Economy ECONOMY;
    public static final Jobs JOBS;
    public static final Property PROPERTY;
    public static final Furniture FURNITURE;
    public static final Business BUSINESS;
    public static final Family FAMILY;
    public static final Phone PHONE;
    public static final Diagnostics DIAGNOSTICS;
    public static final ModConfigSpec SPEC;

    static {
        LCConfigBuilder b = new LCConfigBuilder();
        CITY = new City(b);
        CITIZENS = new Citizens(b);
        SOCIAL = new Social(b);
        QUESTS = new Quests(b);
        CRIME = new Crime(b);
        ECONOMY = new Economy(b);
        JOBS = new Jobs(b);
        PROPERTY = new Property(b);
        FURNITURE = new Furniture(b);
        BUSINESS = new Business(b);
        FAMILY = new Family(b);
        PHONE = new Phone(b);
        DIAGNOSTICS = new Diagnostics(b);
        SPEC = b.build();
    }

    private LCGameplayConfig() {
    }

    /** Procedural city generation (Stage 5). */
    public static final class City {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.IntValue regionSizeChunks;
        public final ModConfigSpec.DoubleValue generationChance;
        public final ModConfigSpec.IntValue sizeBlocks;
        public final ModConfigSpec.IntValue minDistanceFromSpawn;
        public final ModConfigSpec.IntValue maxBuildingFloors;
        public final ModConfigSpec.IntValue maxTerrainVariation;
        public final ModConfigSpec.IntValue maxResidentsPerCity;
        public final ModConfigSpec.IntValue residentReplacementDays;
        public final ModConfigSpec.BooleanValue preventMonsterSpawns;
        public final ModConfigSpec.BooleanValue entryTitle;

        City(LCConfigBuilder b) {
            b.push("city", "Procedural city generation.");
            enabled = b.bool("enabled", "Generate cities in newly created chunks.", true);
            regionSizeChunks = b.intRange("regionSizeChunks",
                    "Side length (in chunks) of a world region that can contain at most one city. Enlarged automatically "
                            + "so that a city of the configured size fits. Fixed for a world when it is first loaded.",
                    64, 16, 512);
            generationChance = b.doubleRange("generationChance",
                    "Chance that a region contains a city.", 0.35D, 0.0D, 1.0D);
            sizeBlocks = b.intRange("sizeBlocks",
                    "Side length of new cities in blocks (rounded down to whole city blocks). Larger cities take longer to generate.",
                    400, 256, 1536);
            minDistanceFromSpawn = b.intRange("minDistanceFromSpawn",
                    "Minimum distance in blocks between the world origin (0, 0), where the world spawn is, and a city centre.",
                    512, 0, 100_000);
            maxBuildingFloors = b.intRange("maxBuildingFloors",
                    "Maximum floors of skyscrapers. Apartment buildings have 5 to 20 floors, never more than this.", 24, 8, 40);
            maxTerrainVariation = b.intRange("maxTerrainVariation",
                    "Cities are only built where the ground height varies by at most this many blocks.", 28, 8, 96);
            maxResidentsPerCity = b.intRange("maxResidentsPerCity",
                    "Maximum planned residents of one city. Homes beyond this stay empty (for sale later).", 300, 0, 2_000);
            residentReplacementDays = b.intRange("residentReplacementDays",
                    "Game days until someone new moves into the home of a city resident who died or was removed (0 = never).",
                    3, 0, 120);
            preventMonsterSpawns = b.bool("preventMonsterSpawns",
                    "Monsters do not spawn naturally inside cities.", true);
            entryTitle = b.bool("entryTitle", "Show the city name on screen when a player enters a city.", true);
            b.pop();
        }
    }

    /** Citizens: limits, performance, daily routines and the shop integration. */
    public static final class Citizens {
        // Citizens materialized around players inside generated cities (Stage 5).
        public final ModConfigSpec.IntValue maxLoadedPerCity;
        public final ModConfigSpec.IntValue spawnRadius;
        public final ModConfigSpec.IntValue despawnDistance;
        // 0.6.2: passers-by on city streets.
        public final ModConfigSpec.IntValue pedestrians;
        public final ModConfigSpec.IntValue pedestrianRadius;
        public final ModConfigSpec.DoubleValue pedestrianNightFactor;
        public final ModConfigSpec.DoubleValue pedestrianGroupChance;
        public final ModConfigSpec.BooleanValue youngWomenLooks;
        public final ModConfigSpec.IntValue youngWomenMaxAge;
        public final ModConfigSpec.DoubleValue youngWomenLookChance;
        // Stage 3
        public final ModConfigSpec.IntValue simulationIntervalTicks;
        public final ModConfigSpec.BooleanValue dailyRoutines;
        public final ModConfigSpec.DoubleValue streetChatChance;
        public final ModConfigSpec.IntValue streetChatCooldown;
        public final ModConfigSpec.IntValue maxCitizens;
        public final ModConfigSpec.IntValue aiUpdateIntervalTicks;
        public final ModConfigSpec.IntValue reducedAiDistance;
        public final ModConfigSpec.DoubleValue childChance;
        public final ModConfigSpec.DoubleValue elderChance;
        public final ModConfigSpec.BooleanValue protectFromEnvironment;
        public final ModConfigSpec.BooleanValue catchUpOnLoad;
        public final ModConfigSpec.IntValue walkRadius;
        public final ModConfigSpec.IntValue placeSearchRadius;
        public final ModConfigSpec.IntValue seatSearchRadius;
        public final ModConfigSpec.DoubleValue offPathPenalty;
        public final ModConfigSpec.DoubleValue wakeUpHour;
        public final ModConfigSpec.DoubleValue workStartHour;
        public final ModConfigSpec.DoubleValue lunchHour;
        public final ModConfigSpec.DoubleValue workEndHour;
        public final ModConfigSpec.DoubleValue bedtimeHour;
        public final ModConfigSpec.BooleanValue weekends;
        public final ModConfigSpec.BooleanValue servicesOpenOnWeekends;
        public final ModConfigSpec.BooleanValue lunchAtPost;
        public final ModConfigSpec.BooleanValue shopkeeperRequired;
        public final ModConfigSpec.DoubleValue shopPurchaseChance;

        Citizens(LCConfigBuilder b) {
            b.push("citizens", "Citizens: limits, performance, daily routines and shops.");
            maxLoadedPerCity = b.intRange("maxLoadedPerCity",
                    "Maximum city residents present as entities at the same time in one city.", 48, 0, 512);
            spawnRadius = b.intRange("spawnRadius",
                    "City residents appear when their home or workplace is within this distance (blocks) of a player.", 64, 16, 256);
            despawnDistance = b.intRange("despawnDistance",
                    "City residents farther than this from every player disappear until a player comes back.", 96, 24, 512);
            pedestrians = b.intRange("pedestrians",
                    "Passers-by walking the sidewalks around each player in a city during the day (0 = none). They are "
                            + "temporary, come and go out of sight and are not saved.", 28, 0, 96);
            pedestrianRadius = b.intRange("pedestrianRadius",
                    "Passers-by are kept within this distance (blocks) of the player.", 64, 32, 128);
            pedestrianNightFactor = b.doubleRange("pedestrianNightFactor",
                    "Share of the passers-by still out at night (23:00–05:00); rain also halves the crowd.", 0.25D, 0.0D, 1.0D);
            pedestrianGroupChance = b.doubleRange("pedestrianGroupChance",
                    "Chance that a new passer-by comes with a companion (a parent with a child, two friends).", 0.2D, 0.0D, 1.0D);
            youngWomenLooks = b.bool("youngWomenLooks",
                    "Young women wear complete drawn looks (shaded hair, faces and outfits) instead of the layered look.", true);
            youngWomenMaxAge = b.intRange("youngWomenMaxAge",
                    "Women from 18 up to this age get the drawn looks.", 30, 18, 64);
            youngWomenLookChance = b.doubleRange("youngWomenLookChance",
                    "Share of the young women who get a drawn look (the others keep the layered look).", 0.9D, 0.0D, 1.0D);
            simulationIntervalTicks = b.intRange("simulationIntervalTicks",
                    "How often (ticks) citizens in unloaded chunks are simulated (mood, planned activity).", 100, 20, 12_000);
            streetChatChance = b.doubleRange("streetChatChance",
                    "Base chance per second to look for someone to chat with nearby, modified by personality (0 = off).", 0.32D, 0.0D, 1.0D);
            streetChatCooldown = b.intRange("streetChatCooldown",
                    "Minimum time in seconds between two street conversations for the same citizen.", 45, 5, 600);
            dailyRoutines = b.bool("dailyRoutines",
                    "Citizens follow daily schedules (sleep, work, lunch, errands). When off they just stroll around.", true);
            maxCitizens = b.intRange("maxCitizens",
                    "Citizens outside generated cities (loaded or not). Spawn eggs and commands stop at this limit; city residents do not count.", 150, 1, 2_000);
            aiUpdateIntervalTicks = b.intRange("aiUpdateIntervalTicks",
                    "How often (ticks) a citizen re-plans its routine. Higher values are cheaper.", 10, 1, 100);
            reducedAiDistance = b.intRange("reducedAiDistance",
                    "Citizens farther than this from every player (blocks) plan three times less often.", 48, 16, 256);
            childChance = b.doubleRange("childChance", "Chance that a new random citizen is a child.", 0.2D, 0.0D, 1.0D);
            elderChance = b.doubleRange("elderChance", "Chance that a new random citizen is elderly.", 0.2D, 0.0D, 1.0D);
            protectFromEnvironment = b.bool("protectFromEnvironment",
                    "Citizens take no damage from mobs, falls, fire and other non-player sources.", true);
            catchUpOnLoad = b.bool("catchUpOnLoad",
                    "When a chunk loads after a long time, its citizens move to where their routine says (out of sight).", true);
            walkRadius = b.intRange("walkRadius", "How far (blocks) citizens stroll from their home.", 24, 8, 96);
            placeSearchRadius = b.intRange("placeSearchRadius",
                    "How far (blocks) citizens look for shops, ATMs and benches.", 48, 16, 128);
            seatSearchRadius = b.intRange("seatSearchRadius",
                    "How far (blocks) citizens look for stairs to sit on.", 10, 2, 24);
            offPathPenalty = b.doubleRange("offPathPenalty",
                    "Extra path cost for walking on grass, dirt, sand and similar ground. Higher = citizens keep to paths and sidewalks.",
                    4.0D, 0.0D, 16.0D);
            wakeUpHour = b.doubleRange("wakeUpHour", "Usual wake-up time (hours, 6.5 = 06:30).", 6.5D, 0.0D, 23.99D);
            workStartHour = b.doubleRange("workStartHour", "Start of the working day (hours).", 8.0D, 0.0D, 23.99D);
            lunchHour = b.doubleRange("lunchHour", "Start of the one-hour lunch break (hours).", 12.0D, 0.0D, 23.99D);
            workEndHour = b.doubleRange("workEndHour", "End of the working day (hours).", 17.0D, 0.0D, 23.99D);
            bedtimeHour = b.doubleRange("bedtimeHour", "Usual bedtime (hours).", 22.0D, 0.0D, 23.99D);
            weekends = b.bool("weekends", "Days 6 and 7 of every in-game week are days off.", true);
            servicesOpenOnWeekends = b.bool("servicesOpenOnWeekends",
                    "With weekends on, shops, cafés, banks, agencies, hospitals and police still work on days 6 and 7; only "
                            + "offices, schools, factories, warehouses and the town hall close.", true);
            lunchAtPost = b.bool("lunchAtPost",
                    "Shopkeepers, cashiers, clerks, agents and receptionists eat at their counter instead of leaving it for "
                            + "the lunch break, so shops are never left without a seller during working hours.", true);
            shopkeeperRequired = b.bool("shopkeeperRequired",
                    "A Shop Counter with an assigned shopkeeper is open only while the shopkeeper is at work. Counters without one are self-service.",
                    true);
            shopPurchaseChance = b.doubleRange("shopPurchaseChance",
                    "Chance that a shopping citizen buys one lot (taken from the shop's stock).", 0.5D, 0.0D, 1.0D);
            b.pop();
        }
    }

    /** Stage 4: dialogues, relationships, gifts, flirting, invitations and reputation. */
    public static final class Social {
        public final ModConfigSpec.IntValue acquaintanceThreshold;
        public final ModConfigSpec.IntValue friendThreshold;
        public final ModConfigSpec.IntValue closeFriendThreshold;
        public final ModConfigSpec.IntValue talkFriendship;
        public final ModConfigSpec.IntValue dailyTalkLimit;
        public final ModConfigSpec.IntValue giftsPerDay;
        public final ModConfigSpec.IntValue giftLovedFriendship;
        public final ModConfigSpec.IntValue giftLikedFriendship;
        public final ModConfigSpec.IntValue giftNeutralFriendship;
        public final ModConfigSpec.IntValue giftDislikedFriendship;
        public final ModConfigSpec.IntValue flirtsPerDay;
        public final ModConfigSpec.IntValue flirtRomance;
        public final ModConfigSpec.DoubleValue flirtBaseChance;
        public final ModConfigSpec.IntValue partnerRomanceThreshold;
        public final ModConfigSpec.IntValue inviteDurationTicks;
        public final ModConfigSpec.IntValue inviteFriendshipPerMinute;
        public final ModConfigSpec.IntValue directionsRadius;
        public final ModConfigSpec.IntValue waypointTicks;
        public final ModConfigSpec.DoubleValue dialogueDistance;
        public final ModConfigSpec.IntValue dialogueTimeoutTicks;
        public final ModConfigSpec.IntValue fearfulReputation;

        Social(LCConfigBuilder b) {
            b.push("social", "Dialogues, relationships, gifts, flirting, invitations and reputation.");
            acquaintanceThreshold = b.intRange("acquaintanceThreshold",
                    "Friendship points (-100..100) from which a citizen counts as an acquaintance.", 10, -100, 100);
            friendThreshold = b.intRange("friendThreshold", "Friendship points needed to become friends.", 35, -100, 100);
            closeFriendThreshold = b.intRange("closeFriendThreshold", "Friendship points needed to become close friends.", 70, -100, 100);
            talkFriendship = b.intRange("talkFriendship", "Friendship gained per conversation.", 2, 0, 50);
            dailyTalkLimit = b.intRange("dailyTalkLimit",
                    "Conversations per citizen and in-game day that still give friendship.", 3, 0, 100);
            giftsPerDay = b.intRange("giftsPerDay", "Gifts a citizen accepts from one player per in-game day.", 1, 1, 20);
            giftLovedFriendship = b.intRange("giftLovedFriendship", "Friendship for a loved gift.", 10, 0, 100);
            giftLikedFriendship = b.intRange("giftLikedFriendship", "Friendship for a liked gift.", 5, 0, 100);
            giftNeutralFriendship = b.intRange("giftNeutralFriendship", "Friendship for an ordinary gift.", 2, 0, 100);
            giftDislikedFriendship = b.intRange("giftDislikedFriendship",
                    "Friendship change for a disliked gift (usually negative).", -4, -100, 0);
            flirtsPerDay = b.intRange("flirtsPerDay", "Flirt attempts per citizen and in-game day.", 2, 1, 20);
            flirtRomance = b.intRange("flirtRomance", "Romance points gained by a successful flirt.", 6, 0, 100);
            flirtBaseChance = b.doubleRange("flirtBaseChance",
                    "Base chance that a flirt is welcome; friendship, romance, mood and personality adjust it.", 0.25D, 0.0D, 1.0D);
            partnerRomanceThreshold = b.intRange("partnerRomanceThreshold",
                    "Romance points a close friend needs before they can be asked to be your partner.", 50, 0, 100);
            inviteDurationTicks = b.intRange("inviteDurationTicks",
                    "How long (ticks) an invited citizen walks with you.", 3_600, 200, 24_000);
            inviteFriendshipPerMinute = b.intRange("inviteFriendshipPerMinute",
                    "Friendship gained per real minute of a walk together (at most 6 per walk).", 1, 0, 20);
            directionsRadius = b.intRange("directionsRadius", "How far (blocks) citizens know the way to places.", 128, 16, 512);
            waypointTicks = b.intRange("waypointTicks", "How long (ticks) asked directions stay on the HUD.", 2_400, 200, 24_000);
            dialogueDistance = b.doubleRange("dialogueDistance",
                    "A conversation ends when the player walks farther away than this (blocks).", 8.0D, 3.0D, 32.0D);
            dialogueTimeoutTicks = b.intRange("dialogueTimeoutTicks",
                    "A conversation without any action ends after this many ticks.", 6_000, 200, 72_000);
            fearfulReputation = b.intRange("fearfulReputation",
                    "Reputation below which children and shy citizens are afraid of the player.", -200, -1_000, 1_000);
            b.pop();
        }
    }

    /** Stage 4: quests, co-op sharing and rewards. */
    public static final class Quests {
        public final ModConfigSpec.IntValue maxActiveQuests;
        public final ModConfigSpec.DoubleValue offerChance;
        public final ModConfigSpec.DoubleValue rewardMultiplier;
        public final ModConfigSpec.IntValue shareRadius;
        public final ModConfigSpec.IntValue inviteExpiryTicks;
        public final ModConfigSpec.IntValue deliveryRadius;
        public final ModConfigSpec.IntValue petMinDistance;
        public final ModConfigSpec.IntValue petMaxDistance;
        public final ModConfigSpec.IntValue escortArriveRadius;
        public final ModConfigSpec.IntValue failFriendship;

        Quests(LCConfigBuilder b) {
            b.push("quests", "Quests, co-op sharing and rewards.");
            maxActiveQuests = b.intRange("maxActiveQuests", "Active quests a player can have at once (shared ones included).", 5, 1, 20);
            offerChance = b.doubleRange("offerChance",
                    "Chance that a citizen who has a suitable task offers it when you offer help.", 0.85D, 0.0D, 1.0D);
            rewardMultiplier = b.doubleRange("rewardMultiplier", "Multiplier for quest money rewards.", 1.0D, 0.0D, 100.0D);
            shareRadius = b.intRange("shareRadius", "How close (blocks) a friend must be to receive a shared quest.", 32, 4, 256);
            inviteExpiryTicks = b.intRange("inviteExpiryTicks", "How long (ticks) a quest invitation stays open.", 6_000, 200, 72_000);
            deliveryRadius = b.intRange("deliveryRadius",
                    "Maximum distance (blocks) between the giver and the recipient of a delivery.", 160, 16, 2_048);
            petMinDistance = b.intRange("petMinDistance", "Minimum distance (blocks) a lost pet wanders from its owner.", 20, 4, 256);
            petMaxDistance = b.intRange("petMaxDistance", "Maximum distance (blocks) a lost pet wanders from its owner.", 44, 8, 512);
            escortArriveRadius = b.intRange("escortArriveRadius",
                    "How close (blocks) an escorted citizen must get to the destination.", 4, 2, 16);
            failFriendship = b.intRange("failFriendship",
                    "Friendship change with the giver when a quest fails or is abandoned.", -4, -100, 0);
            b.pop();
        }
    }

    /** Stage 4: crimes, witnesses, police and fines. */
    public static final class Crime {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.BooleanValue ignoreCreative;
        public final ModConfigSpec.IntValue witnessRadius;
        public final ModConfigSpec.LongValue assaultFine;
        public final ModConfigSpec.LongValue murderFine;
        public final ModConfigSpec.LongValue theftFine;
        public final ModConfigSpec.LongValue vandalismFine;
        public final ModConfigSpec.LongValue maxFine;
        public final ModConfigSpec.IntValue assaultReputation;
        public final ModConfigSpec.IntValue murderReputation;
        public final ModConfigSpec.IntValue theftReputation;
        public final ModConfigSpec.IntValue vandalismReputation;
        public final ModConfigSpec.IntValue victimFriendship;
        public final ModConfigSpec.IntValue witnessFriendship;
        public final ModConfigSpec.IntValue angerTicks;
        public final ModConfigSpec.IntValue fearTicks;
        public final ModConfigSpec.IntValue policeSearchRadius;
        public final ModConfigSpec.IntValue maxOnCallOfficers;
        public final ModConfigSpec.IntValue chaseTimeoutTicks;
        public final ModConfigSpec.IntValue escapeDistance;
        public final ModConfigSpec.IntValue policeSightRadius;
        public final ModConfigSpec.DoubleValue policeSpeed;

        Crime(LCConfigBuilder b) {
            b.push("crime", "Crimes, witnesses, police and fines. Fines are in cents.");
            enabled = b.bool("enabled", "Citizens notice crimes, react to them and call the police.", true);
            ignoreCreative = b.bool("ignoreCreative", "Players in creative or spectator mode commit no crimes.", true);
            witnessRadius = b.intRange("witnessRadius", "How far (blocks) citizens notice a crime they can see.", 16, 4, 64);
            assaultFine = b.longRange("assaultFine", "Fine for hitting a citizen, in cents.", 5_000L, 0L, 100_000_000L);
            murderFine = b.longRange("murderFine", "Fine for killing a citizen, in cents.", 50_000L, 0L, 100_000_000L);
            theftFine = b.longRange("theftFine", "Fine for stealing from a shop counter, in cents.", 3_000L, 0L, 100_000_000L);
            vandalismFine = b.longRange("vandalismFine", "Fine for breaking city blocks, in cents.", 2_000L, 0L, 100_000_000L);
            maxFine = b.longRange("maxFine", "Unpaid fines never grow beyond this amount, in cents.", 200_000L, 0L, 1_000_000_000L);
            assaultReputation = b.intRange("assaultReputation", "Reputation lost for hitting a citizen.", 25, 0, 1_000);
            murderReputation = b.intRange("murderReputation", "Reputation lost for killing a citizen.", 200, 0, 1_000);
            theftReputation = b.intRange("theftReputation", "Reputation lost for a theft.", 30, 0, 1_000);
            vandalismReputation = b.intRange("vandalismReputation", "Reputation lost for vandalism.", 15, 0, 1_000);
            victimFriendship = b.intRange("victimFriendship", "Friendship change of the victim towards the player.", -25, -100, 0);
            witnessFriendship = b.intRange("witnessFriendship", "Friendship change of each witness towards the player.", -8, -100, 0);
            angerTicks = b.intRange("angerTicks", "How long (ticks) an angry citizen refuses to chat normally.", 12_000, 0, 240_000);
            fearTicks = b.intRange("fearTicks", "How long (ticks) a frightened citizen avoids the player.", 2_400, 0, 240_000);
            policeSearchRadius = b.intRange("policeSearchRadius",
                    "How far (blocks) from a crime police citizens are called from.", 96, 16, 512);
            maxOnCallOfficers = b.intRange("maxOnCallOfficers",
                    "Temporary officers that may appear when no police citizen is near (0 = never).", 2, 0, 8);
            chaseTimeoutTicks = b.intRange("chaseTimeoutTicks", "An officer gives up a chase after this many ticks.", 2_400, 200, 24_000);
            escapeDistance = b.intRange("escapeDistance", "An officer loses a player who gets this far away (blocks).", 48, 16, 256);
            policeSightRadius = b.intRange("policeSightRadius",
                    "Patrolling officers recognize a player with an unpaid fine within this distance (blocks).", 12, 0, 64);
            policeSpeed = b.doubleRange("policeSpeed", "Running speed multiplier of officers during a chase.", 1.25D, 0.5D, 3.0D);
            b.pop();
        }
    }

    /** Money, bank accounts, savings, loans and ATMs. */
    public static final class Economy {
        public final ModConfigSpec.LongValue startingBalance;
        public final ModConfigSpec.IntValue maxCatchUpDays;
        public final ModConfigSpec.IntValue transactionHistorySize;
        public final ModConfigSpec.DoubleValue savingsDailyInterestPercent;
        public final ModConfigSpec.DoubleValue loanDailyInterestPercent;
        public final ModConfigSpec.LongValue maxLoanAmount;
        public final ModConfigSpec.LongValue maxCashWithdrawal;

        Economy(LCConfigBuilder b) {
            b.push("economy", "Money, bank accounts and ATMs. Amounts are in cents (100 = 1.00).");
            startingBalance = b.longRange("startingBalance",
                    "Checking balance of a newly opened account, in cents.", 100_000L, 0L, 1_000_000_000_000L);
            maxCatchUpDays = b.intRange("maxCatchUpDays",
                    "Maximum in-game days of interest (and later rent and wages) settled when a player returns after being away.",
                    7, 0, 365);
            transactionHistorySize = b.intRange("transactionHistorySize",
                    "Transactions kept per bank account.", 50, 10, 500);
            savingsDailyInterestPercent = b.doubleRange("savingsDailyInterestPercent",
                    "Interest added to the savings balance every in-game day, in percent.", 0.1D, 0.0D, 100.0D);
            loanDailyInterestPercent = b.doubleRange("loanDailyInterestPercent",
                    "Interest added to the loan debt every in-game day, in percent.", 1.0D, 0.0D, 100.0D);
            maxLoanAmount = b.longRange("maxLoanAmount",
                    "Maximum total loan debt a player can take on, in cents. 0 disables loans.", 500_000L, 0L, 1_000_000_000_000L);
            maxCashWithdrawal = b.longRange("maxCashWithdrawal",
                    "Largest amount of cash that can be withdrawn from an ATM at once, in cents.", 1_000_000L, 100L, 100_000_000L);
            b.pop();
        }
    }

    /** Jobs, shifts, wages and work tasks (Stage 6). Job definitions themselves come from datapacks. */
    public static final class Jobs {
        public final ModConfigSpec.DoubleValue payMultiplier;
        public final ModConfigSpec.IntValue quitCooldownTicks;
        public final ModConfigSpec.IntValue maxActiveJobs;
        public final ModConfigSpec.DoubleValue clockInEarlyHours;
        public final ModConfigSpec.DoubleValue lateGraceHours;
        public final ModConfigSpec.IntValue strikesToFire;
        public final ModConfigSpec.IntValue strikeForgivenessShifts;
        public final ModConfigSpec.IntValue rehireCooldownDays;
        public final ModConfigSpec.DoubleValue minShiftFraction;
        public final ModConfigSpec.IntValue workAreaMargin;
        public final ModConfigSpec.IntValue openWorkplaceRadius;
        public final ModConfigSpec.IntValue deskTaskIntervalTicks;
        public final ModConfigSpec.IntValue teamBonusPercent;
        public final ModConfigSpec.IntValue interviewQuestions;
        public final ModConfigSpec.IntValue interviewCooldownDays;
        public final ModConfigSpec.IntValue fieldRadius;
        public final ModConfigSpec.IntValue xpPerShift;
        // 0.6.2: citizens who come to the player at work.
        public final ModConfigSpec.IntValue customerIntervalTicks;
        public final ModConfigSpec.IntValue customerQueue;
        public final ModConfigSpec.IntValue customerPatienceTicks;
        public final ModConfigSpec.DoubleValue customerTipChance;
        public final ModConfigSpec.IntValue visitorIntervalTicks;

        Jobs(LCConfigBuilder b) {
            b.push("jobs", "Jobs, shifts, wages and work tasks.");
            payMultiplier = b.doubleRange("payMultiplier", "Multiplier applied to every wage and task payment.", 1.0D, 0.0D, 100.0D);
            quitCooldownTicks = b.intRange("quitCooldownTicks",
                    "Ticks a player must wait after quitting before taking a new job.", 6_000, 0, 240_000);
            maxActiveJobs = b.intRange("maxActiveJobs",
                    "Jobs a player can hold at the same time (their shifts must not overlap).", 2, 1, 5);
            clockInEarlyHours = b.doubleRange("clockInEarlyHours",
                    "How many in-game hours before the shift start a player may clock in.", 0.5D, 0.0D, 4.0D);
            lateGraceHours = b.doubleRange("lateGraceHours",
                    "In-game hours after the shift start before an online player who has not clocked in is marked absent.",
                    1.0D, 0.25D, 6.0D);
            strikesToFire = b.intRange("strikesToFire",
                    "Missed shifts (strikes) after which a player is fired. Offline time never counts.", 3, 1, 20);
            strikeForgivenessShifts = b.intRange("strikeForgivenessShifts",
                    "Completed shifts in a row that remove one strike (0 = strikes never expire).", 5, 0, 50);
            rehireCooldownDays = b.intRange("rehireCooldownDays",
                    "In-game days before a fired player may be hired for the same job again.", 3, 0, 60);
            minShiftFraction = b.doubleRange("minShiftFraction",
                    "Part of the shift a player must work for it to count as a completed shift.", 0.5D, 0.05D, 1.0D);
            workAreaMargin = b.intRange("workAreaMargin",
                    "Blocks around a workplace building that still count as being at work.", 4, 0, 32);
            openWorkplaceRadius = b.intRange("openWorkplaceRadius",
                    "Radius of a workplace outside generated cities (around the job board or the employer).", 24, 8, 96);
            deskTaskIntervalTicks = b.intRange("deskTaskIntervalTicks",
                    "Ticks between new desk tasks (customers, patients, lessons) during a shift.", 60, 0, 1_200);
            teamBonusPercent = b.intRange("teamBonusPercent",
                    "Bonus percent paid to every participant when a team task (route, construction) is finished.", 10, 0, 200);
            interviewQuestions = b.intRange("interviewQuestions",
                    "Questions asked in a job interview with a business owner.", 3, 1, 6);
            interviewCooldownDays = b.intRange("interviewCooldownDays",
                    "In-game days before a failed interview with the same employer can be retried.", 1, 0, 30);
            fieldRadius = b.intRange("fieldRadius",
                    "Search radius for crops around a farm workplace outside the building itself.", 64, 8, 128);
            xpPerShift = b.intRange("xpPerShift", "Job experience for every completed shift.", 10, 0, 1_000);
            customerIntervalTicks = b.intRange("customerIntervalTicks",
                    "Average ticks between customers (shoppers, diners, bank clients, students, patients) walking up to "
                            + "a player at a desk job.", 240, 40, 6_000);
            customerQueue = b.intRange("customerQueue",
                    "Customers who can wait in line at the same time, including the one being served.", 2, 1, 6);
            customerPatienceTicks = b.intRange("customerPatienceTicks",
                    "How long (ticks) a customer waits at the counter to be served before leaving unhappy.", 1_200, 200, 12_000);
            customerTipChance = b.doubleRange("customerTipChance",
                    "Chance that a customer served correctly leaves a tip.", 0.25D, 0.0D, 1.0D);
            visitorIntervalTicks = b.intRange("visitorIntervalTicks",
                    "Average ticks between citizens approaching a player at a field job: reports to police officers, "
                            + "requests to janitors, material deliveries to builders, buyers at farms.", 1_200, 200, 24_000);
            b.pop();
        }
    }

    /** Houses, apartments and businesses (Stage 7). Money values are cents. */
    public static final class Property {
        public final ModConfigSpec.DoubleValue priceMultiplier;
        public final ModConfigSpec.LongValue housePricePerBlock;
        public final ModConfigSpec.LongValue apartmentPricePerBlock;
        public final ModConfigSpec.LongValue businessPricePerBlock;
        public final ModConfigSpec.IntValue extraFloorPercent;
        public final ModConfigSpec.DoubleValue downtownMultiplier;
        public final ModConfigSpec.DoubleValue commercialMultiplier;
        public final ModConfigSpec.DoubleValue residentialMultiplier;
        public final ModConfigSpec.DoubleValue industrialMultiplier;
        public final ModConfigSpec.DoubleValue publicMultiplier;
        public final ModConfigSpec.DoubleValue dailyRentPercent;
        public final ModConfigSpec.IntValue evictionDays;
        public final ModConfigSpec.DoubleValue sellBackPercent;
        public final ModConfigSpec.LongValue keyCopyPrice;
        public final ModConfigSpec.LongValue lockChangePrice;
        public final ModConfigSpec.IntValue maxRoommates;
        public final ModConfigSpec.BooleanValue protectCityBuildings;

        Property(LCConfigBuilder b) {
            b.push("property", "Buying, renting and protecting property.");
            priceMultiplier = b.doubleRange("priceMultiplier", "Multiplier applied to every property price.", 1.0D, 0.01D, 100.0D);
            housePricePerBlock = b.longRange("housePricePerBlock",
                    "Price of a private house per block (m²) of its lot, in cents.", 7_000L, 1L, 100_000_000L);
            apartmentPricePerBlock = b.longRange("apartmentPricePerBlock",
                    "Price of an apartment per block (m²) of floor space, in cents.", 15_000L, 1L, 100_000_000L);
            businessPricePerBlock = b.longRange("businessPricePerBlock",
                    "Price of a business (shop, cafe, gas station, office) per block (m²), in cents.", 9_000L, 1L, 100_000_000L);
            extraFloorPercent = b.intRange("extraFloorPercent",
                    "Price added for every storey above the first, in percent.", 30, 0, 500);
            downtownMultiplier = b.doubleRange("downtownMultiplier", "Price multiplier in the downtown district.", 1.5D, 0.01D, 100.0D);
            commercialMultiplier = b.doubleRange("commercialMultiplier", "Price multiplier in the commercial district.", 1.25D, 0.01D, 100.0D);
            residentialMultiplier = b.doubleRange("residentialMultiplier", "Price multiplier in the residential district.", 1.0D, 0.01D, 100.0D);
            industrialMultiplier = b.doubleRange("industrialMultiplier", "Price multiplier in the industrial district.", 0.75D, 0.01D, 100.0D);
            publicMultiplier = b.doubleRange("publicMultiplier", "Price multiplier in the public services district.", 1.1D, 0.01D, 100.0D);
            dailyRentPercent = b.doubleRange("dailyRentPercent",
                    "Rent per in-game day as a percent of the purchase price.", 0.5D, 0.01D, 100.0D);
            evictionDays = b.intRange("evictionDays",
                    "In-game days of unpaid rent after which the tenant is evicted (belongings are returned).", 3, 1, 60);
            sellBackPercent = b.doubleRange("sellBackPercent",
                    "Percent of the purchase price returned when selling property back to the city.", 70.0D, 0.0D, 100.0D);
            keyCopyPrice = b.longRange("keyCopyPrice", "Price of one key copy, in cents.", 1_000L, 0L, 100_000_000L);
            lockChangePrice = b.longRange("lockChangePrice",
                    "Price of changing the locks (all old keys stop working), in cents.", 5_000L, 0L, 100_000_000L);
            maxRoommates = b.intRange("maxRoommates", "Roommates who can live in one property besides its owner or tenant.", 3, 0, 8);
            protectCityBuildings = b.bool("protectCityBuildings",
                    "Players cannot build or break blocks in city buildings nobody owns or rents (creative mode ignores this).", true);
            b.pop();
        }
    }

    /** Furniture store, deliveries and the home edit mode (Stage 8). */
    public static final class Furniture {
        public final ModConfigSpec.DoubleValue priceMultiplier;
        public final ModConfigSpec.IntValue deliveryDelayTicks;
        public final ModConfigSpec.LongValue materialCostPerBlock;
        public final ModConfigSpec.IntValue maxSurfaceBlocks;
        public final ModConfigSpec.IntValue variantChangePercent;
        public final ModConfigSpec.DoubleValue editReach;
        public final ModConfigSpec.LongValue snackPrice;
        public final ModConfigSpec.LongValue gumballPrice;
        public final ModConfigSpec.LongValue arcadePrice;
        public final ModConfigSpec.DoubleValue arcadePrizeChance;
        public final ModConfigSpec.IntValue arcadePrizeXp;
        public final ModConfigSpec.IntValue cookCooldownTicks;
        public final ModConfigSpec.IntValue coffeeSeconds;
        public final ModConfigSpec.IntValue teaSeconds;
        public final ModConfigSpec.IntValue workoutSeconds;
        public final ModConfigSpec.DoubleValue workoutExhaustion;
        public final ModConfigSpec.IntValue warmthRadius;
        public final ModConfigSpec.BooleanValue warmthHealing;

        Furniture(LCConfigBuilder b) {
            b.push("furniture", "Furniture store, deliveries and the home edit mode.");
            priceMultiplier = b.doubleRange("priceMultiplier", "Multiplier applied to every furniture store price.", 1.0D, 0.0D, 100.0D);
            deliveryDelayTicks = b.intRange("deliveryDelayTicks",
                    "How long a store delivery takes to reach the home, in ticks (20 ticks = 1 second, 0 = instantly).", 1_200, 0, 72_000);
            materialCostPerBlock = b.longRange("materialCostPerBlock",
                    "Price of renovating one block of wall, floor or ceiling in edit mode, in cents.", 50L, 0L, 100_000_000L);
            maxSurfaceBlocks = b.intRange("maxSurfaceBlocks",
                    "Most blocks one renovation click may change (the connected surface is cut off there).", 512, 1, 4_096);
            variantChangePercent = b.intRange("variantChangePercent",
                    "Price of changing a placed piece to another colour or wood, in percent of its store price.", 20, 0, 100);
            editReach = b.doubleRange("editReach", "How far players reach in the home edit mode, in blocks.", 8.0D, 2.0D, 16.0D);
            // Stage 13: working furniture
            snackPrice = b.longRange("snackPrice", "Price of one snack from a vending machine, in cents.", 250L, 0L, 100_000_000L);
            gumballPrice = b.longRange("gumballPrice", "Price of one gumball, in cents.", 25L, 0L, 100_000_000L);
            arcadePrice = b.longRange("arcadePrice", "Price of one arcade game, in cents.", 50L, 0L, 100_000_000L);
            arcadePrizeChance = b.doubleRange("arcadePrizeChance", "Chance that an arcade game ends with a high score and an experience prize.",
                    0.1D, 0.0D, 1.0D);
            arcadePrizeXp = b.intRange("arcadePrizeXp", "Experience points won with an arcade high score.", 20, 0, 1_000);
            cookCooldownTicks = b.intRange("cookCooldownTicks",
                    "Wait after cooking one food item on a stove, oven, microwave, grill or fire pit, in ticks.", 40, 0, 1_200);
            coffeeSeconds = b.intRange("coffeeSeconds", "How long the Speed and Haste of a coffee last, in seconds.", 90, 1, 3_600);
            teaSeconds = b.intRange("teaSeconds", "How long the Regeneration of a cup of tea lasts, in seconds.", 8, 1, 600);
            workoutSeconds = b.intRange("workoutSeconds", "How long the Speed or Strength of a workout lasts, in seconds.", 60, 1, 3_600);
            workoutExhaustion = b.doubleRange("workoutExhaustion",
                    "Food exhaustion of one workout (4 = one hunger point).", 2.0D, 0.0D, 40.0D);
            warmthRadius = b.intRange("warmthRadius", "Reach of a lit fireplace or fire pit, in blocks.", 4, 1, 16);
            warmthHealing = b.bool("warmthHealing", "A lit fireplace or fire pit slowly heals players nearby.", true);
            b.pop();
        }
    }

    /** Businesses run by players (Stage 9). */
    public static final class Business {
        public final ModConfigSpec.IntValue maxCatchUpDays;
        public final ModConfigSpec.DoubleValue incomeMultiplier;
        public final ModConfigSpec.IntValue shopCustomers;
        public final ModConfigSpec.IntValue cafeCustomers;
        public final ModConfigSpec.IntValue gasStationCustomers;
        public final ModConfigSpec.IntValue officeClients;
        public final ModConfigSpec.LongValue officeFee;
        public final ModConfigSpec.LongValue customerSpend;
        public final ModConfigSpec.IntValue wholesalePercent;
        public final ModConfigSpec.IntValue resalePercent;
        public final ModConfigSpec.IntValue taxPercent;
        public final ModConfigSpec.LongValue licenseFee;
        public final ModConfigSpec.LongValue staffWageBase;
        public final ModConfigSpec.LongValue staffWagePerSkill;
        public final ModConfigSpec.IntValue maxStaff;
        public final ModConfigSpec.IntValue candidatesPerDay;
        public final ModConfigSpec.IntValue minPricePercent;
        public final ModConfigSpec.IntValue maxPricePercent;
        public final ModConfigSpec.IntValue defaultPayoutPercent;
        public final ModConfigSpec.IntValue workMinutes;
        public final ModConfigSpec.IntValue eventChancePercent;
        public final ModConfigSpec.LongValue inspectionFine;
        public final ModConfigSpec.IntValue robberyMaxPercent;
        public final ModConfigSpec.IntValue bankruptcyDays;
        public final ModConfigSpec.IntValue maxPartners;
        public final ModConfigSpec.BooleanValue walkInCustomers;
        public final ModConfigSpec.IntValue walkInIntervalTicks;

        Business(LCConfigBuilder b) {
            b.push("business", "Businesses bought or rented by players: staff, stock, prices, daily income, taxes and events.");
            maxCatchUpDays = b.intRange("maxCatchUpDays",
                    "Most missed business days worked off at once (after a long time skip).", 7, 1, 365);
            incomeMultiplier = b.doubleRange("incomeMultiplier",
                    "Multiplier applied to the number of customers of every business.", 1.0D, 0.0D, 100.0D);
            shopCustomers = b.intRange("shopCustomers", "Customers a shop gets on an ordinary day (before district and events).", 45, 0, 10_000);
            cafeCustomers = b.intRange("cafeCustomers", "Customers a cafe gets on an ordinary day.", 55, 0, 10_000);
            gasStationCustomers = b.intRange("gasStationCustomers", "Customers a gas station gets on an ordinary day.", 40, 0, 10_000);
            officeClients = b.intRange("officeClients", "Clients an office gets on an ordinary day.", 8, 0, 10_000);
            officeFee = b.longRange("officeFee", "What one office client pays at the standard price, in cents.", 4_000L, 0L, 100_000_000L);
            customerSpend = b.longRange("customerSpend",
                    "How much a customer of a shop, cafe or gas station wants to spend, in cents (cheap goods are bought several at a time).",
                    600L, 1L, 100_000_000L);
            wholesalePercent = b.intRange("wholesalePercent", "Price of restocking goods, in percent of the standard shop price.", 60, 0, 1_000);
            resalePercent = b.intRange("resalePercent",
                    "Goods bought from players are resold to wholesalers every day for this percent of what the business paid.", 125, 0, 1_000);
            taxPercent = b.intRange("taxPercent", "Tax on a day's profit, in percent.", 10, 0, 100);
            licenseFee = b.longRange("licenseFee", "Business licence fee per day, in cents.", 1_500L, 0L, 100_000_000L);
            staffWageBase = b.longRange("staffWageBase", "Daily wage of a hired citizen with skill 0, in cents.", 1_000L, 0L, 100_000_000L);
            staffWagePerSkill = b.longRange("staffWagePerSkill", "Extra daily wage per skill point (1-5), in cents.", 300L, 0L, 100_000_000L);
            maxStaff = b.intRange("maxStaff", "Most citizens one business can hire.", 6, 1, 32);
            candidatesPerDay = b.intRange("candidatesPerDay", "Job applicants a business sees each day.", 4, 1, 12);
            minPricePercent = b.intRange("minPricePercent", "Lowest price a business may set, in percent of the standard price.", 50, 1, 100);
            maxPricePercent = b.intRange("maxPricePercent", "Highest price a business may set, in percent of the standard price.", 300, 100, 1_000);
            defaultPayoutPercent = b.intRange("defaultPayoutPercent",
                    "Share of a day's profit paid out to the owners by default (the rest stays in the business account).", 50, 0, 100);
            workMinutes = b.intRange("workMinutes",
                    "Real minutes a player must spend inside the business in one game day to count as working there.", 3, 0, 20);
            eventChancePercent = b.intRange("eventChancePercent", "Chance of a random event on a business day, in percent.", 25, 0, 100);
            inspectionFine = b.longRange("inspectionFine", "Fine of a failed inspection, in cents.", 15_000L, 0L, 100_000_000L);
            robberyMaxPercent = b.intRange("robberyMaxPercent", "Most of a day's takings robbers can take, in percent.", 30, 0, 100);
            bankruptcyDays = b.intRange("bankruptcyDays",
                    "Days in a row with a negative business account after which the hired citizens quit.", 3, 1, 365);
            maxPartners = b.intRange("maxPartners", "Most co-owners plus employees (players) one business may have.", 8, 0, 32);
            walkInCustomers = b.bool("walkInCustomers",
                    "Passers-by walk into shops near players (one customer at a time) and buy something from the seller "
                            + "standing at the counter. Works for every shop, bought or not.", true);
            walkInIntervalTicks = b.intRange("walkInIntervalTicks",
                    "Average time between two walk-in customers of one shop, in ticks.", 900, 100, 72_000);
            b.pop();
        }
    }

    /** Player families (Stage 10): proposals, weddings, children, needs and chores. */
    public static final class Family {
        public final ModConfigSpec.IntValue proposeFriendship;
        public final ModConfigSpec.IntValue proposeRomance;
        public final ModConfigSpec.LongValue weddingCost;
        public final ModConfigSpec.IntValue weddingGuests;
        public final ModConfigSpec.IntValue weddingGatherSeconds;
        public final ModConfigSpec.IntValue weddingVowSeconds;
        public final ModConfigSpec.BooleanValue spouseKeepsJob;
        public final ModConfigSpec.IntValue maxChildren;
        public final ModConfigSpec.LongValue adoptionFee;
        public final ModConfigSpec.IntValue adoptionCandidates;
        public final ModConfigSpec.IntValue adoptionMinAge;
        public final ModConfigSpec.IntValue adoptionMaxAge;
        public final ModConfigSpec.IntValue babyDays;
        public final ModConfigSpec.IntValue babyMinMood;
        public final ModConfigSpec.IntValue daysPerYear;
        public final ModConfigSpec.IntValue schoolAge;
        public final ModConfigSpec.DoubleValue schoolStartHour;
        public final ModConfigSpec.DoubleValue schoolEndHour;
        public final ModConfigSpec.IntValue foodAdult;
        public final ModConfigSpec.IntValue foodChild;
        public final ModConfigSpec.IntValue maxPantry;
        public final ModConfigSpec.LongValue groceryPrice;
        public final ModConfigSpec.IntValue groceryDays;
        public final ModConfigSpec.IntValue mealCost;
        public final ModConfigSpec.IntValue funDecay;
        public final ModConfigSpec.IntValue attentionDecay;
        public final ModConfigSpec.IntValue hungerLoss;
        public final ModConfigSpec.IntValue talkAttention;
        public final ModConfigSpec.IntValue playFun;
        public final ModConfigSpec.IntValue homeworkAttention;
        public final ModConfigSpec.IntValue maxCatchUpDays;
        public final ModConfigSpec.IntValue visitDays;
        public final ModConfigSpec.IntValue choreIntervalTicks;
        public final ModConfigSpec.IntValue greetCooldownTicks;

        Family(LCConfigBuilder b) {
            b.push("family", "Player families: proposals with a ring, weddings, spouses moving in, children growing up and going to school, family needs and chores.");
            proposeFriendship = b.intRange("proposeFriendship", "Friendship points a partner needs before the player can propose with an engagement ring.", 90, 0, 100);
            proposeRomance = b.intRange("proposeRomance", "Romance points a partner needs before the player can propose.", 90, 0, 100);
            weddingCost = b.longRange("weddingCost", "What holding a wedding costs (officiant, flowers, fireworks), in cents. Paid from the checking account.", 50000L, 0L, 100000000L);
            weddingGuests = b.intRange("weddingGuests", "How many citizens come to a wedding as guests (besides invited players).", 6, 0, 16);
            weddingGatherSeconds = b.intRange("weddingGatherSeconds", "Seconds the guests have to gather before the ceremony starts. Invited players can join during this time.", 30, 5, 300);
            weddingVowSeconds = b.intRange("weddingVowSeconds", "How long the player has to answer the officiant (right-click the fiancé or the officiant) before the wedding is called off and refunded.", 120, 10, 600);
            spouseKeepsJob = b.bool("spouseKeepsJob", "A spouse who had a job keeps working there after moving in; otherwise they stay at home and keep house.", true);
            maxChildren = b.intRange("maxChildren", "Most children (born and adopted) one family can have.", 4, 0, 12);
            adoptionFee = b.longRange("adoptionFee", "Fee of the adoption agency, in cents.", 100000L, 0L, 100000000L);
            adoptionCandidates = b.intRange("adoptionCandidates", "How many children wait for a family each day.", 3, 1, 6);
            adoptionMinAge = b.intRange("adoptionMinAge", "Youngest age of a child offered for adoption.", 3, 0, 17);
            adoptionMaxAge = b.intRange("adoptionMaxAge", "Oldest age of a child offered for adoption.", 12, 0, 17);
            babyDays = b.intRange("babyDays", "In-game days between deciding to have a baby and its arrival.", 3, 0, 60);
            babyMinMood = b.intRange("babyMinMood", "Lowest spouse mood at which they agree to have a baby.", 40, 0, 100);
            daysPerYear = b.intRange("daysPerYear", "In-game days a family child needs to grow one year older.", 3, 1, 365);
            schoolAge = b.intRange("schoolAge", "Age from which family children go to the city school on weekdays.", 6, 3, 17);
            schoolStartHour = b.doubleRange("schoolStartHour", "Hour of the day the school day starts.", 8.0D, 0.0D, 23.5D);
            schoolEndHour = b.doubleRange("schoolEndHour", "Hour of the day the school day ends.", 15.0D, 0.5D, 24.0D);
            foodAdult = b.intRange("foodAdult", "Pantry food points an adult family member eats per day (an item adds its hunger points).", 6, 0, 40);
            foodChild = b.intRange("foodChild", "Pantry food points a child eats per day (babies eat half).", 4, 0, 40);
            maxPantry = b.intRange("maxPantry", "Most food points the family pantry holds.", 400, 10, 10000);
            groceryPrice = b.longRange("groceryPrice", "What the spouse pays for one food point when shopping for groceries, in cents.", 40L, 0L, 100000L);
            groceryDays = b.intRange("groceryDays", "How many days of food the spouse buys at once.", 2, 1, 14);
            mealCost = b.intRange("mealCost", "Pantry food points a home-cooked meal for the player uses.", 4, 1, 40);
            funDecay = b.intRange("funDecay", "How much the Fun need drops every day.", 20, 0, 100);
            attentionDecay = b.intRange("attentionDecay", "How much the Attention need drops every day.", 25, 0, 100);
            hungerLoss = b.intRange("hungerLoss", "How much the Food need drops on a day without enough food in the pantry.", 35, 0, 100);
            talkAttention = b.intRange("talkAttention", "Attention gained from the first family chat of the day.", 15, 0, 100);
            playFun = b.intRange("playFun", "Fun a child gains when the player plays with them (once a day).", 30, 0, 100);
            homeworkAttention = b.intRange("homeworkAttention", "Attention a schoolchild gains when the player helps with homework (once a day).", 15, 0, 100);
            maxCatchUpDays = b.intRange("maxCatchUpDays", "Most missed family days worked off at once after the player was offline.", 7, 1, 365);
            visitDays = b.intRange("visitDays", "Extra in-game days an invited friend may come in after the day of the invitation.", 1, 0, 30);
            choreIntervalTicks = b.intRange("choreIntervalTicks", "How often a family member at home looks for a chore (tidy up, take out trash, cook).", 400, 40, 24000);
            greetCooldownTicks = b.intRange("greetCooldownTicks", "How long a family member waits before greeting the same player again.", 6000, 200, 240000);
            b.pop();
        }
    }
    /** Smartphone and its apps (Stage 11): battery, calls, texts, taxi, emergency services, online shop, map and news. */
    public static final class Phone {
        public final ModConfigSpec.BooleanValue starterPhone;
        public final ModConfigSpec.DoubleValue drainPerMinute;
        public final ModConfigSpec.DoubleValue callDrainFactor;
        public final ModConfigSpec.DoubleValue standbyPerDay;
        public final ModConfigSpec.DoubleValue chargePerMinute;
        public final ModConfigSpec.DoubleValue textChance;
        public final ModConfigSpec.IntValue maxTextsPerDay;
        public final ModConfigSpec.IntValue callFriendship;
        public final ModConfigSpec.IntValue meetupFriendship;
        public final ModConfigSpec.IntValue meetupWindowTicks;
        public final ModConfigSpec.LongValue taxiBaseFare;
        public final ModConfigSpec.LongValue taxiPerBlock;
        public final ModConfigSpec.IntValue taxiWaitTicks;
        public final ModConfigSpec.LongValue ambulanceFee;
        public final ModConfigSpec.IntValue ambulanceCooldownTicks;
        public final ModConfigSpec.IntValue onlineMarkupPercent;
        public final ModConfigSpec.LongValue deliveryFee;
        public final ModConfigSpec.IntValue deliveryTicks;
        public final ModConfigSpec.BooleanValue remoteRealEstate;
        public final ModConfigSpec.BooleanValue remoteJobApplications;
        public final ModConfigSpec.IntValue locationShareMinutes;
        public final ModConfigSpec.IntValue routeMinutes;
        public final ModConfigSpec.IntValue newsPerDay;
        public final ModConfigSpec.LongValue priceLite;
        public final ModConfigSpec.LongValue pricePlus;
        public final ModConfigSpec.LongValue pricePro;
        public final ModConfigSpec.LongValue priceCase;
        public final ModConfigSpec.LongValue priceCharger;

        Phone(LCConfigBuilder b) {
            b.push("phone", "Smartphone: battery and charger, calls and texts with citizens and LAN players, taxi, police and ambulance, the online shop, map and news.");
            starterPhone = b.bool("starterPhone", "Every player gets a Smartphone Lite the first time they join a world.", true);
            drainPerMinute = b.doubleRange("drainPerMinute", "Battery percent used per real minute while the phone screen is open (Smartphone Lite uses 1.5x, Pro 0.6x).", 2.0D, 0.0D, 100.0D);
            callDrainFactor = b.doubleRange("callDrainFactor", "Battery use multiplier during a call.", 1.5D, 1.0D, 10.0D);
            standbyPerDay = b.doubleRange("standbyPerDay", "Battery percent a phone in the inventory loses per in-game day while not in use.", 20.0D, 0.0D, 100.0D);
            chargePerMinute = b.doubleRange("chargePerMinute", "Battery percent a charger adds per real minute (better models charge faster).", 25.0D, 1.0D, 100.0D);
            textChance = b.doubleRange("textChance", "Chance per day that a citizen friend texts the player on their own (small talk, an invitation or a request for help).", 0.25D, 0.0D, 1.0D);
            maxTextsPerDay = b.intRange("maxTextsPerDay", "Most texts citizens send one player on their own per day.", 3, 0, 20);
            callFriendship = b.intRange("callFriendship", "Friendship gained from the first friendly call (or text) with a citizen per day.", 2, 0, 20);
            meetupFriendship = b.intRange("meetupFriendship", "Friendship gained when the player comes to an agreed meeting.", 6, 0, 50);
            meetupWindowTicks = b.intRange("meetupWindowTicks", "How long (game ticks) a citizen waits at the meeting place.", 2000, 200, 24000);
            taxiBaseFare = b.longRange("taxiBaseFare", "Taxi base fare in cents.", 300L, 0L, 10000000L);
            taxiPerBlock = b.longRange("taxiPerBlock", "Taxi fare per block of distance, in cents.", 2L, 0L, 100000L);
            taxiWaitTicks = b.intRange("taxiWaitTicks", "Ticks until the taxi arrives after it was called.", 100, 0, 2400);
            ambulanceFee = b.longRange("ambulanceFee", "What an ambulance call costs, in cents.", 15000L, 0L, 100000000L);
            ambulanceCooldownTicks = b.intRange("ambulanceCooldownTicks", "Ticks before the ambulance can be called again.", 6000, 0, 240000);
            onlineMarkupPercent = b.intRange("onlineMarkupPercent", "Online shop prices compared to the store counter, in percent extra.", 10, 0, 500);
            deliveryFee = b.longRange("deliveryFee", "Delivery fee of an online order, in cents.", 500L, 0L, 10000000L);
            deliveryTicks = b.intRange("deliveryTicks", "Ticks until an online order arrives (half for Smartphone Pro).", 2400, 0, 240000);
            remoteRealEstate = b.bool("remoteRealEstate", "The Real Estate app may buy, rent and sell property from anywhere (otherwise only at an agency).", true);
            remoteJobApplications = b.bool("remoteJobApplications", "The Jobs app may apply for jobs from anywhere (otherwise only at a job board).", true);
            locationShareMinutes = b.intRange("locationShareMinutes", "Real minutes a shared live location stays visible to the friend.", 10, 1, 240);
            routeMinutes = b.intRange("routeMinutes", "Real minutes a GPS route stays active if the player does not arrive.", 30, 1, 600);
            newsPerDay = b.intRange("newsPerDay", "City news posts generated per in-game day.", 3, 0, 10);
            priceLite = b.longRange("priceLite", "Price of the Smartphone Lite in the online shop, in cents.", 29900L, 0L, 100000000L);
            pricePlus = b.longRange("pricePlus", "Price of the Smartphone Plus, in cents.", 69900L, 0L, 100000000L);
            pricePro = b.longRange("pricePro", "Price of the Smartphone Pro, in cents.", 129900L, 0L, 100000000L);
            priceCase = b.longRange("priceCase", "Price of a phone case, in cents.", 1500L, 0L, 100000000L);
            priceCharger = b.longRange("priceCharger", "Price of a phone charger, in cents.", 2500L, 0L, 100000000L);
            b.pop();
        }
    }
    /** Diagnostic content used to verify an installation. */
    public static final class Diagnostics {
        public final ModConfigSpec.IntValue terminalMaxCount;
        public final ModConfigSpec.IntValue cardCooldownTicks;

        Diagnostics(LCConfigBuilder b) {
            b.push("diagnostics", "Diagnostic Terminal and Diagnostic Card.");
            terminalMaxCount = b.intRange("terminalMaxCount",
                    "Highest value the Diagnostic Terminal counter can reach.", 100, 1, 10_000);
            cardCooldownTicks = b.intRange("cardCooldownTicks", "Cooldown of the Diagnostic Card in ticks.", 20, 0, 1_200);
            b.pop();
        }
    }
}
