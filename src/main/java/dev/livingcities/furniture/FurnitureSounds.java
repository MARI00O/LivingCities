package dev.livingcities.furniture;

import dev.livingcities.registry.LCSounds.Effect;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.common.util.DeferredSoundType;

import static dev.livingcities.registry.LCSounds.*;

/** Acoustic behaviour shared by every finish of a piece. Block sounds resolve after registry startup. */
public final class FurnitureSounds {
    private FurnitureSounds() {
    }

    private static SoundType fixture(Effect lift, Effect set, Effect tap) {
        return new DeferredSoundType(0.75F, 1.0F, lift, tap, set, tap, tap);
    }

    public static final SoundType SHELF = fixture(WOOD_LIFT, WOOD_SET, WOOD_TAP);
    private static final SoundType LINEN = fixture(FABRIC_RUSTLE, FABRIC_RUSTLE, FABRIC_RUSTLE);
    private static final SoundType GRATE = fixture(METAL_LIFT, METAL_SET, GRATE_STEP);
    private static final SoundType SOFT_TILE = fixture(MAT_STEP, MAT_STEP, MAT_STEP);
    private static final SoundType GARDEN = fixture(LEAF_BRUSH, ROOT_BALL, LEAF_BRUSH);
    private static final SoundType CARVED = fixture(STONE_SHIFT, STONE_SET, STONE_TAP);
    private static final SoundType PLANTER = fixture(PLANTER_SET, PLANTER_SET, PLANTER_SET);
    private static final SoundType CASE = fixture(GLASS_LIFT, GLASS_SET, GLASS_TAP);
    public static final SoundType POLE = fixture(POST_FREE, POST_FIX, POST_TAP);
    public static final SoundType CAST_IRON = fixture(CAST_LIFT, CAST_SET, CAST_TAP);
    public static final SoundType CITY_SEAT = fixture(CAST_LIFT, CAST_SET, WOOD_TAP);
    public static final SoundType MACHINE = fixture(METAL_LIFT, METAL_SET, METAL_TAP);
    private static final SoundType MANNEQUIN = fixture(FABRIC_RUSTLE, WOOD_SET, FABRIC_RUSTLE);
    private static final SoundType TRAY = fixture(CUP_CLINK, TRAY_SET, WOOD_TAP);
    private static final SoundType BOOKS = fixture(PAPER_TURN, BOOK_SET, BOOK_TAP);
    private static final SoundType CUFFS = fixture(CUFF_CHAIN, CUFF_CHAIN, CUFF_CHAIN);
    private static final SoundType BOX = fixture(EVIDENCE_OPEN, EVIDENCE_SEAL, BOOK_TAP);
    private static final SoundType BAG = fixture(FABRIC_RUSTLE, BAG_SET, FABRIC_RUSTLE);
    private static final SoundType TIRE = fixture(TIRE_SET, TIRE_SET, TIRE_SET);
    private static final SoundType CART = fixture(CART_WHEELS, CART_WHEELS, METAL_TAP);

    static void applyFixture(BlockBehaviour.Properties properties, String id) {
        switch (id) {
            case "house_model", "apartment_model", "shop_model", "plan_easel", "agency_desk" -> properties.sound(SHELF);
            case "lounge_chair" -> properties.sound(MANNEQUIN);
            case "fitting_booth", "bolt_rack" -> properties.sound(MANNEQUIN);
            case "boot_display", "harvest_crate", "shop_wrap", "cutting_table", "pantry_rack", "dressing_mirror" -> properties.sound(SHELF);
            case "packing_bags" -> properties.sound(fixture(BAG_UNFOLD, BAG_CREASE, PAPER_TURN));
            case "case_tray", "shop_fascia", "tool_wall", "builder_bin", "travel_rack", "sewing_machine",
                    "grocery_lightbox", "general_lightbox", "hardware_lightbox", "clothing_lightbox", "pharmacy_lightbox",
                    "bakery_lightbox", "cafe_lightbox", "fuel_lightbox", "furniture_lightbox", "tailor_lightbox" -> properties.sound(MACHINE);
            case "balcony_edge" -> properties.sound(CARVED);
            case "balcony_glass", "balcony_window" -> properties.sound(CASE);
            case "balcony_rail", "flower_rail", "rain_pipe", "rain_hopper", "rain_shoe" -> properties.sound(MACHINE);
            case "striped_awning", "laundry_line" -> properties.sound(LINEN);
            case "entry_panel", "entry_phone", "porch_light", "parcel_locker", "notice_case", "air_unit" -> properties.sound(MACHINE);
            case "entry_tile", "court_brick" -> properties.sound(CARVED);
            case "boot_grate" -> properties.sound(GRATE);
            case "play_rubber", "track_rubber" -> properties.sound(SOFT_TILE);
            case "play_slide", "play_spinner", "spring_pony", "pull_up_bar", "park_stepper" -> properties.sound(MACHINE);
            case "sandpit" -> properties.sound(SHELF);
            case "pearl_fountain", "pool_border" -> properties.sound(CARVED);
            case "hydrangea", "box_hedge" -> properties.sound(GARDEN);
            case "blossom_tree", "garden_cypress", "sun_border", "sage_trough", "agave_urn" -> properties.sound(PLANTER);
            case "citrus_planter" -> properties.sound(PLANTER);
            case "key_display", "estate_sign" -> properties.sound(MACHINE);
            case "vacancy_kiosk", "civic_directory", "office_stamp", "archive_cabinet", "civic_sign" -> properties.sound(MACHINE);
            case "civic_seat" -> properties.sound(MANNEQUIN);
            case "document_tray" -> properties.sound(BOOKS);
            case "service_desk" -> properties.sound(SHELF);
            case "hydraulic_press", "milling_machine", "arc_welder", "factory_belt", "breaker_panel",
                    "valve_pipe", "tool_cabinet", "vise_bench", "rotor_sign" -> properties.sound(MACHINE);
            case "cargo_rack", "roller_line", "dock_beacon", "depot_sign", "inbound_bin", "dispatch_bin" -> properties.sound(MACHINE);
            case "freight_pallet" -> properties.sound(SHELF);
            case "pallet_jack" -> properties.sound(CART);
            case "hotel_desk" -> properties.sound(SHELF);
            case "hotel_door", "hotel_bell", "hotel_sign", "hotel_safe", "quiet_sign" -> properties.sound(MACHINE);
            case "suitcase" -> properties.sound(BAG);
            case "luggage_cart" -> properties.sound(CART);
            case "fuel_pump", "service_pylon", "air_compressor", "safety_bollard", "work_light", "tool_board" -> properties.sound(MACHINE);
            case "garage_wheel" -> properties.sound(TIRE);
            case "tool_cart" -> properties.sound(CART);
            case "bank_sign", "bank_lamp", "safe", "teller_window", "deposit_boxes", "cash_counter" -> properties.sound(MACHINE);
            case "bank_counter" -> properties.sound(SHELF);
            case "fire_sign", "fire_desk", "fire_alarm", "fire_dispatch", "air_pack", "fire_hose", "fire_extinguisher",
                    "engine_front", "engine_frame", "engine_rear", "engine_cab", "engine_shutter", "engine_pump" -> properties.sound(MACHINE);
            case "armory_locker", "patrol_locker", "fire_locker", "police_counter", "police_camera", "police_terminal", "patrol_radio" -> properties.sound(MACHINE);
            case "case_board" -> properties.sound(SHELF);
            case "case_files" -> properties.sound(BOOKS);
            case "handcuffs" -> properties.sound(CUFFS);
            case "evidence_box" -> properties.sound(BOX);
            case "school_desk", "teacher_desk", "chalkboard", "globe" -> properties.sound(SHELF);
            case "school_chair", "school_locker", "school_bell", "microscope" -> properties.sound(MACHINE);
            case "lab_glassware" -> properties.sound(CASE);
            case "open_textbook", "book_stack" -> properties.sound(BOOKS);
            case "school_bag" -> properties.sound(BAG);
            case "hospital_bed", "iv_stand", "vital_monitor", "xray_viewer", "bedside_cabinet",
                    "medical_cart", "pharmacy_counter", "pharmacy_shelf", "pharmacy_sign" -> properties.sound(MACHINE);
            case "display_shelf", "crate", "cafe_counter", "cafe_table", "cafe_menu", "bakery_menu", "cafe_chair" -> properties.sound(SHELF);
            case "medicine_case", "display_case", "pastry_case", "bread_case", "gumball_machine" -> properties.sound(CASE);
            case "cash_register", "vending_machine", "shop_freezer", "clothes_rack", "magazine_rack" -> properties.sound(MACHINE);
            case "shopping_cart" -> properties.sound(CART);
            case "mannequin", "cafe_booth" -> properties.sound(MANNEQUIN);
            case "cafe_tray", "cup_station" -> properties.sound(TRAY);
            case "cafe_pendant" -> properties.sound(MACHINE);
        }
    }

    public static Effect storage(String id, boolean open) {
        return switch (id) {
            case "packing_bags" -> open ? BAG_UNFOLD : BAG_CREASE;
            case "cutting_table" -> open ? WOOD_DRAWER : DRAWER_STOP;
            case "parcel_locker" -> open ? PARCEL_OPEN : PARCEL_SHUT;
            case "agency_desk" -> open ? PORTFOLIO_SLIDE : PORTFOLIO_STOP;
            case "archive_cabinet", "service_desk" -> open ? ARCHIVE_SLIDE : ARCHIVE_CATCH;
            case "document_tray" -> open ? FILE_LIFT : FILE_RETURN;
            case "tool_cabinet" -> open ? TOOL_SLIDE : TOOL_LOCK;
            case "inbound_bin", "dispatch_bin" -> open ? BIN_UNLATCH : BIN_LATCH;
            case "suitcase", "luggage_cart" -> open ? CASE_UNZIP : CASE_ZIP;
            case "tool_cart" -> open ? TOOL_SLIDE : TOOL_LOCK;
            case "safe" -> open ? SAFE_OPEN : SAFE_SHUT;
            case "deposit_boxes" -> open ? METAL_DRAWER : DRAWER_STOP;
            case "fire_desk" -> open ? BAY_DRAWER : BAY_STOP;
            case "armory_locker" -> open ? ARMORY_UNLOCK : ARMORY_LATCH;
            case "patrol_locker", "fire_locker" -> FABRIC_RUSTLE;
            case "evidence_box" -> open ? EVIDENCE_OPEN : EVIDENCE_SEAL;
            case "school_locker" -> open ? LOCKER_OPEN : LOCKER_CLOSE;
            case "school_bag" -> open ? ZIP_OPEN : ZIP_CLOSE;
            case "school_desk" -> open ? PAPER_TURN : BOOK_SET;
            case "teacher_desk" -> open ? WOOD_DRAWER : DRAWER_STOP;
            case "bedside_cabinet", "medical_cart" -> open ? CART_OPEN : CART_CLOSE;
            case "pharmacy_shelf" -> PACK_RUSTLE;
            case "medicine_case" -> open ? GLASS_SLIDE : GLASS_STOP;
            case "cafe_tray" -> open ? CUP_CLINK : TRAY_SET;
            case "display_case", "pastry_case", "bread_case" -> open ? GLASS_SLIDE : GLASS_STOP;
            case "shop_freezer" -> open ? FREEZER_SLIDE : FREEZER_STOP;
            case "fridge", "cooler" -> open ? FRIDGE_OPEN : FRIDGE_SHUT;
            case "desk", "nightstand", "kitchen_drawer", "dresser", "vanity_table", "tv_stand" ->
                    open ? WOOD_DRAWER : DRAWER_STOP;
            case "office_desk", "filing_cabinet" -> open ? METAL_DRAWER : DRAWER_STOP;
            case "dishwasher", "washing_machine", "dryer", "recycling_bin" ->
                    open ? APPLIANCE : APPLIANCE_STOP;
            case "storage_jar" -> JAR_LID;
            case "laundry_basket" -> FABRIC_RUSTLE;
            default -> open ? CUPBOARD : CUPBOARD_STOP;
        };
    }

    static Effect power(String id, boolean on) {
        return switch (id) {
            case "balcony_window" -> on ? SASH_SLIDE : SASH_LATCH;
            case "laundry_line" -> on ? LINE_HANG : LINE_FOLD;
            case "striped_awning" -> on ? SHADE_OUT : SHADE_IN;
            case "police_camera" -> on ? CAMERA_PAN : CAMERA_STOP;
            case "police_terminal" -> on ? TERMINAL_BOOT : TERMINAL_SLEEP;
            case "patrol_radio" -> on ? DISPATCH_IN : DISPATCH_OUT;
            case "vital_monitor" -> on ? MONITOR_ON : MONITOR_OFF;
            case "tv" -> on ? TV_ON : TV_OFF;
            case "computer", "laptop" -> on ? COMPUTER_ON : COMPUTER_OFF;
            case "range_hood", "ceiling_fan", "air_unit" -> on ? FAN_START : FAN_STOP;
            case "toaster" -> on ? TOASTER_DOWN : TOASTER_POP;
            case "grill", "fire_pit", "fireplace", "candle_holder" -> on ? IGNITE : FIRE_OUT;
            default -> on ? SWITCH_ON : SWITCH_OFF;
        };
    }

    static Effect cooking(String id) {
        return switch (id) {
            case "microwave" -> MICROWAVE_DONE;
            case "built_in_oven" -> OVEN_READY;
            default -> SIZZLE;
        };
    }

    static Effect exercise(String id) {
        return switch (id) {
            case "punching_bag" -> PUNCH;
            case "dumbbell_rack" -> WEIGHTS;
            case "park_stepper" -> STEP_PUMP;
            case "pull_up_bar" -> GRIP_BAR;
            case "exercise_bike" -> PEDALS;
            default -> TREADMILL;
        };
    }
}
