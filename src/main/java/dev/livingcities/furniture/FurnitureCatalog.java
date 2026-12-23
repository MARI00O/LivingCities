package dev.livingcities.furniture;

import dev.livingcities.furniture.FurnitureType.Form;
import dev.livingcities.furniture.FurnitureType.Material;
import dev.livingcities.furniture.FurnitureType.Mount;
import dev.livingcities.furniture.FurnitureType.Use;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static dev.livingcities.furniture.FurnitureCategory.BATHROOM;
import static dev.livingcities.furniture.FurnitureCategory.BEDROOM;
import static dev.livingcities.furniture.FurnitureCategory.DECOR;
import static dev.livingcities.furniture.FurnitureCategory.ELECTRONICS;
import static dev.livingcities.furniture.FurnitureCategory.KITCHEN;
import static dev.livingcities.furniture.FurnitureCategory.LEISURE;
import static dev.livingcities.furniture.FurnitureCategory.LIGHTING;
import static dev.livingcities.furniture.FurnitureCategory.MATERIALS;
import static dev.livingcities.furniture.FurnitureCategory.OFFICE;
import static dev.livingcities.furniture.FurnitureCategory.OUTDOOR;
import static dev.livingcities.furniture.FurnitureCategory.SEATING;
import static dev.livingcities.furniture.FurnitureCategory.SHOP;
import static dev.livingcities.furniture.FurnitureCategory.TABLES;

/**
 * Every furniture type and variant of LivingCities. {@link #bootstrap()} registers one block and one item per
 * variant (before the registers are attached to the mod bus); afterwards the catalog answers lookups by id or block.
 */
public final class FurnitureCatalog {
    /** One registered piece: a type in one variant. */
    public record Entry(FurnitureType type, String variant, String id, DeferredBlock<Block> block, DeferredItem<Item> item) {
        public Block getBlock() {
            return block.get();
        }

        public Item getItem() {
            return item.get();
        }

        /** Translation key of the variant adjective/noun, or empty for single-variant types. */
        public String variantKey() {
            return type.variants().single() ? "" : "furniture.livingcities.variant." + type.variants().texturePrefix() + variant;
        }
    }

    private static final List<FurnitureType> TYPES = new ArrayList<>();
    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final Map<String, Entry> BY_ID = new LinkedHashMap<>();
    private static final Map<FurnitureType, List<Entry>> BY_TYPE = new LinkedHashMap<>();
    private static Map<Block, Entry> byBlock;
    private static boolean bootstrapped;

    private FurnitureCatalog() {
    }

    // ------------------------------------------------------------------------------------------------ definitions

    private static FurnitureType type(String id, FurnitureCategory category, VariantSet variants, Form form, Material material,
                                      long dollars) {
        FurnitureType type = new FurnitureType(id, category, variants, form, material, dollars * 100L);
        TYPES.add(type);
        return type;
    }

    private static void defineTypes() {
        VariantSet wood = VariantSet.WOOD;
        VariantSet fabric = VariantSet.FABRIC;
        // Seating
        type("sofa", SEATING, fabric, Form.CONNECT, Material.FABRIC, 450).seat()
                .shape(0, 0, 1, 16, 8, 15, 0, 8, 12, 16, 15, 16);
        type("armchair", SEATING, fabric, Form.SIMPLE, Material.FABRIC, 220).seat()
                .shape(0, 0, 1, 16, 8, 16, 0, 8, 12, 16, 16, 16, 0, 8, 1, 3.5, 11, 12, 12.5, 8, 1, 16, 11, 12);
        type("chair", SEATING, wood, Form.SIMPLE, Material.WOOD, 45).seat()
                .shape(2, 0, 2, 14, 9.5, 14, 2, 9.5, 12, 14, 16, 14);
        type("stool", SEATING, wood, Form.SIMPLE, Material.WOOD, 25).seat()
                .shape(3.5, 0, 3.5, 12.5, 10.5, 12.5);
        type("office_chair", SEATING, VariantSet.fabric("charcoal", "gray", "blue", "red"), Form.SIMPLE, Material.FABRIC, 120)
                .seat().shape(1, 0, 2, 15, 8, 14, 2.5, 8, 12.25, 13.5, 16, 15, 6.75, 6, 14, 9.25, 8, 15,
                        1, 8, 4, 2.75, 11, 10.5, 13.25, 8, 4, 15, 11, 10.5);
        type("bar_stool", SEATING, VariantSet.fabric("charcoal", "red", "blue", "beige"), Form.SIMPLE, Material.METAL, 40)
                .seat().shape(3.5, 0, 3.5, 12.5, 15, 12.5);
        // Tables
        type("dining_table", TABLES, wood, Form.SIMPLE, Material.WOOD, 150)
                .shape(0, 14, 0, 16, 16, 16, 1, 0, 1, 3, 14, 3, 13, 0, 1, 15, 14, 3, 1, 0, 13, 3, 14, 15, 13, 0, 13, 15, 14, 15);
        type("coffee_table", TABLES, wood, Form.SIMPLE, Material.WOOD, 80).shape(1, 0, 2, 15, 9, 14);
        type("desk", TABLES, wood, Form.SIMPLE, Material.WOOD, 140).storage(1)
                .shape(0, 14, 0, 16, 16, 16, 0.5, 0, 0, 6, 14, 15.5, 14, 0, 1, 15.5, 14, 2.5,
                        14, 0, 13.5, 15.5, 14, 15, 6, 10, 14, 14, 14, 15, 6, 12.5, 0.875, 14, 14, 4);
        // Bedroom
        type("bed", BEDROOM, fabric, Form.BED, Material.WOOD, 400);
        type("nightstand", BEDROOM, wood, Form.SIMPLE, Material.WOOD, 60).storage(1).shape(1.5, 0, 1, 14.5, 16, 14.5);
        type("wardrobe", BEDROOM, wood, Form.TALL, Material.WOOD, 300).storage(3)
                .shape(0, 0, 1, 16, 16, 16).upper(0, 0, 1, 16, 16, 16);
        type("dresser", BEDROOM, wood, Form.SIMPLE, Material.WOOD, 180).storage(2).shape(0, 0, 2, 16, 16, 16);
        type("bookshelf", BEDROOM, wood, Form.SIMPLE, Material.WOOD, 120).shape(0, 0, 2, 16, 16, 16);
        // Kitchen
        type("kitchen_counter", KITCHEN, wood, Form.SIMPLE, Material.WOOD, 160).storage(1).shape(0, 0, 0, 16, 16, 16);
        type("kitchen_cabinet", KITCHEN, wood, Form.SIMPLE, Material.WOOD, 90).mount(Mount.WALL).storage(1)
                .shape(0, 1, 7, 16, 15, 16);
        type("kitchen_sink", KITCHEN, VariantSet.NONE, Form.SIMPLE, Material.STONE, 200).shape(0, 0, 0, 16, 16, 16);
        type("stove", KITCHEN, VariantSet.FINISH, Form.SIMPLE, Material.METAL, 350).shape(0, 0, 0, 16, 16, 16);
        type("fridge", KITCHEN, VariantSet.FINISH, Form.TALL, Material.METAL, 600).storage(3)
                .shape(1, 0, 0.75, 15, 16, 16).upper(1, 0, 0.75, 15, 15, 16);
        type("microwave", KITCHEN, VariantSet.finish("white", "black"), Form.SIMPLE, Material.METAL, 90)
                .shape(2, 0, 4.5, 14, 7, 15);
        // Bathroom
        type("toilet", BATHROOM, VariantSet.NONE, Form.SIMPLE, Material.STONE, 180).seat()
                .shape(2.75, 0, 1.5, 13.25, 9, 16, 2.75, 9, 12, 13.25, 16, 16);
        type("bathroom_sink", BATHROOM, VariantSet.NONE, Form.SIMPLE, Material.STONE, 140).shape(2, 0, 4, 14, 12.5, 16, 6.75, 12.5, 10.25, 9.25, 16, 15.5);
        type("bathtub", BATHROOM, VariantSet.NONE, Form.LONG, Material.STONE, 500).shape(0, 0, 0, 16, 10, 16);
        type("shower", BATHROOM, VariantSet.NONE, Form.TALL, Material.GLASS, 450)
                // Open frame. ShowerBlock adds the leaves when closed.
                .shape(0, 0, 0, 16, 1, 16, 0, 1, 0, 2, 16, 16, 14, 1, 0, 16, 16, 16,
                        2, 1, 15, 14, 16, 16)
                .upper(0, 0, 0, 2, 15.5, 16, 14, 0, 0, 16, 15.5, 16, 2, 0, 15, 14, 15.5, 16,
                        2, 14.5, 0, 14, 15.5, 1.5);
        type("bathroom_mirror", BATHROOM, VariantSet.NONE, Form.SIMPLE, Material.GLASS, 60).mount(Mount.WALL)
                .shape(2, 2, 14.5, 14, 14, 16, 2, 1, 12.75, 14, 2, 16);
        type("washing_machine", BATHROOM, VariantSet.NONE, Form.SIMPLE, Material.METAL, 400).storage(1)
                .shape(0, 0, 0.5, 16, 16, 16);
        // Electronics
        type("tv", ELECTRONICS, VariantSet.finish("black", "steel"), Form.TOGGLE, Material.METAL, 550).light(6)
                .shape(3.75, 0, 5.5, 12.25, 0.5, 10.5, 6.875, 0.5, 7.5, 9.125, 3.75, 9,
                        0, 2.5, 7.3125, 16, 12, 8.5, 3.125, 3.75, 8.5, 12.875, 9.5, 9.25);
        type("computer", ELECTRONICS, VariantSet.finish("black", "white"), Form.TOGGLE, Material.METAL, 800).light(4)
                .shape(0.125, 0, 7, 3.875, 10.5, 15, 4, 3, 10, 15.75, 10.5, 12, 7, 0, 8, 13, 3, 14,
                        0.5, 0, 1, 15.5, 1.25, 7);
        // Lighting
        VariantSet shades = VariantSet.fabric("beige", "charcoal", "red", "green");
        type("floor_lamp", LIGHTING, shades, Form.TOGGLE, Material.FABRIC, 70).light(15).shape(4, 0, 4, 12, 16, 12);
        type("table_lamp", LIGHTING, shades, Form.TOGGLE, Material.FABRIC, 40).light(14).shape(4.5, 0, 4.5, 11.5, 10, 11.5);
        type("ceiling_lamp", LIGHTING, VariantSet.finish("white", "black"), Form.TOGGLE, Material.GLASS, 50)
                .mount(Mount.CEILING).light(15).shape(3, 7, 3, 13, 16, 13);
        type("wall_lamp", LIGHTING, VariantSet.finish("steel", "black"), Form.TOGGLE, Material.METAL, 45)
                .mount(Mount.WALL).light(14).shape(5.5, 4, 9, 10.5, 12, 16);
        // Decor
        type("rug", DECOR, fabric, Form.SIMPLE, Material.FABRIC, 60).shape(0, 0, 0, 16, 1, 16);
        type("curtains", DECOR, fabric, Form.CURTAIN, Material.FABRIC, 50).mount(Mount.WALL).passable()
                .shape(0, 0, 12, 16, 16, 16);
        type("plant", DECOR, VariantSet.PLANTS, Form.SIMPLE, Material.PLANT, 35).shape(3, 0, 3, 13, 16, 13);
        type("painting", DECOR, VariantSet.PAINTINGS, Form.SIMPLE, Material.WOOD, 120).mount(Mount.WALL)
                .shape(1, 1, 14.75, 15, 15, 16);
        type("wall_clock", DECOR, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 30).mount(Mount.WALL)
                .shape(3.5, 3.5, 14.75, 12.5, 12.5, 16);
        // Office
        type("office_desk", OFFICE, VariantSet.FINISH, Form.SIMPLE, Material.METAL, 220).storage(1)
                .shape(0, 14, 0, 16, 16, 16, 10, 0, 0, 15.5, 14, 15.5, 0.5, 0, 1, 1.75, 14, 2.25,
                        0.5, 0, 13.75, 1.75, 14, 15, 0.5, 0, 2.25, 1.75, 1.5, 13.75, 1.75, 7, 14, 10, 14, 15);
        type("filing_cabinet", OFFICE, VariantSet.finish("steel", "white"), Form.SIMPLE, Material.METAL, 110).storage(2)
                .shape(2, 0, 0, 14, 16, 16);
        type("water_cooler", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.STONE, 150).shape(4, 0, 3, 12, 16, 12);
        type("whiteboard", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 80).mount(Mount.WALL)
                .shape(0, 2, 13.5, 16, 15, 16);
        type("printer", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 250)
                .shape(1, 0, 4, 15, 7, 14, 3, 2, 0.5, 13, 2.5, 4, 3, 7, 11, 13, 11, 13,
                        1.5, 0.75, 3.75, 14.5, 1.75, 4, 1.75, 4.25, 3.75, 8.75, 5.875, 4);
        type("cubicle_partition", OFFICE, VariantSet.fabric("gray", "blue"), Form.SIMPLE, Material.FABRIC, 70)
                .shape(0, 0, 6.75, 16, 16, 9.25);
        // Shop
        type("display_shelf", SHOP, wood, Form.SIMPLE, Material.WOOD, 100).shape(0, 0, 2, 16, 16, 16);
        type("cash_register", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 300).use(Use.REGISTER)
                .shape(1, 0, 2, 15, 3, 14, 1.5, 3, 3, 14.5, 5, 10, 1.5, 3, 10, 14.5, 11, 13.5);
        type("clothes_rack", SHOP, VariantSet.NONE, Form.TALL, Material.METAL, 90)
                .shape(0, 0, 3, 16, 16, 13).upper(0, 0, 4, 16, 13, 12);
        type("display_case", SHOP, VariantSet.NONE, Form.SIMPLE, Material.GLASS, 250).storage(1).shape(0, 0, 0, 16, 16, 16);
        type("shop_freezer", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 450).storage(2).shape(0, 0, 0.5, 16, 12, 16);
        defineExtraTypes();
        defineStage13Types();
        defineCafe();
        // Renovation materials (full blocks)
        type("wallpaper", MATERIALS, VariantSet.WALLPAPER, Form.MATERIAL, Material.FABRIC, 8);
        type("floor_tile", MATERIALS, VariantSet.FLOOR_TILE, Form.MATERIAL, Material.STONE, 6);
        type("parquet", MATERIALS, VariantSet.PARQUET, Form.MATERIAL, Material.WOOD, 9);
        definePolice();
        defineFireStation();
        defineBank();
        defineForecourt();
        defineHotel();
        defineDepot();
        defineRotor();
        defineCivic();
        defineEstate();
        defineGarden();
        definePlay();
        defineEntry();
        defineBalcony();
        defineRetail();
    }

    private static void defineRetail() {
        type("bolt_rack", SHOP, VariantSet.NONE, Form.TALL, Material.WOOD, 165)
                .shape(0,0,3,16,16,16)
                .upper(0,0,3,16,14,16);
        type("tool_wall", SHOP, VariantSet.NONE, Form.TALL, Material.METAL, 195)
                .shape(0,0,3,16,16,16)
                .upper(0,0,8,16,14,16);
        type("pantry_rack", SHOP, VariantSet.NONE, Form.TALL, Material.WOOD, 165)
                .shape(0,0,3,16,16,16)
                .upper(0,0,3,16,14,16);
        type("travel_rack", SHOP, VariantSet.NONE, Form.TALL, Material.METAL, 160)
                .shape(0,0,3,16,16,16)
                .upper(0,0,3,16,14,16);
        type("fitting_booth", SHOP, VariantSet.NONE, Form.TALL, Material.FABRIC, 240)
                .shape(0,0,0,1,16,16, 15,0,0,16,16,16, 1,0,15,15,16,16, 1,0,0,15,16,1.5)
                .upper(0,0,0,1,16,16, 15,0,0,16,16,16, 1,0,15,15,16,16, 1,0,0,15,16,1.5);
        type("boot_display", SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 100)
                .shape(0,0,1,16,9,15, 2,9,2,14,15,14);
        type("harvest_crate", SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 100)
                .shape(0,0,1,16,13,15, 1,13,2,15,15,14);
        type("builder_bin", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 105)
                .shape(0,0,1,16,9,15, 1,9,2,15,15,14);
        type("case_tray", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 75)
                .shape(1,0,2,15,2,14, 1,2,3,15,6.5,4, 1,2,7.5,15,9,14);
        type("cutting_table", SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 145).storage(1)
                .shape(0,14,0,16,16,16, 1,0,1,5,14,15, 13,0,1,15,14,15);
        type("shop_fascia", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 35).mount(Mount.WALL)
                .shape(0,1,13,16,15,16);
        type("shop_wrap", SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 135)
                .shape(0,0,0,16,16,16);
        type("packing_bags", SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 35).storage(1)
                .shape(1,0,2,15,10,14);
        for (String id : new String[]{"grocery_lightbox", "general_lightbox", "hardware_lightbox",
                "clothing_lightbox", "pharmacy_lightbox", "bakery_lightbox", "cafe_lightbox", "fuel_lightbox",
                "furniture_lightbox", "tailor_lightbox"}) {
            type(id, SHOP, VariantSet.NONE, Form.TOGGLE, Material.METAL, 95).mount(Mount.WALL).light(12)
                    .shape(0,0,12,16,16,16);
        }
    }

    private static void defineBalcony() {
        type("balcony_edge", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.STONE, 32).walkable()
                .shape(0,8,10,16,16,16);
        type("balcony_rail", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 65)
                .shape(0,0,13.5,16,16,16);
        type("balcony_glass", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.GLASS, 85)
                .shape(0,0,13.5,16,16,16);
        type("flower_rail", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 105)
                .shape(0,0,13.5,16,16,16, .5,5,6,15.5,14,13.5);
        type("balcony_window", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.GLASS, 135)
                .shape(0,0,13.5,16,16,16)
                .upper(0,0,13.5,8.5,16,16, 8.5,0,13.5,16,1,16, 8.5,15,13.5,16,16,16, 15,1,14,16,15,16);
        type("laundry_line", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.FABRIC, 90)
                .shape(0,0,13.5,1.5,15,16, 14.5,0,13.5,16,15,16, 1.5,13,14,14.5,14,15)
                .upper(0,0,13.5,1.5,15,16, 14.5,0,13.5,16,15,16, 1.5,3,13.5,14.5,14.5,15.5);
        type("striped_awning", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.FABRIC, 112).mount(Mount.WALL)
                .shape(0,10,11,16,15,16)
                .upper(0,6,1,16,9,3, 0,8,3,16,12,9, 0,10,9,16,15,16);
        type("rain_pipe", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 22).mount(Mount.WALL)
                .shape(5.5,0,10,10.5,16,16);
        type("rain_hopper", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 43).mount(Mount.WALL)
                .shape(6,0,10,10,8,15, 3.5,8,7.5,12.5,16,16);
        type("rain_shoe", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 35).mount(Mount.WALL)
                .shape(5.5,6,10,10.5,16,16, 5.5,3,2,10.5,8,14);
    }

    private static void defineEntry() {
        type("entry_panel", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.METAL, 145).mount(Mount.WALL).light(5)
                .shape(4.5, 1.25, 12.875, 11.5, 12, 16);
        type("entry_phone", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.METAL, 75).mount(Mount.WALL).light(4)
                .shape(5.25,.25,12,10.75,11.75,16);
        type("porch_light", LIGHTING, VariantSet.NONE, Form.TOGGLE, Material.METAL, 60).mount(Mount.WALL).light(14)
                .shape(1.25,3,10,14.75,10,16);
        type("parcel_locker", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 195).storage(2)
                .shape(.75,0,4.75,15.25,15.375,16);
        type("notice_case", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 78).mount(Mount.WALL)
                .shape(.5,1.5,13.5,15.5,14.5,16);
        type("air_unit", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.METAL, 235).mount(Mount.WALL)
                .shape(.25,1,7.25,16,13.25,16);
        type("court_brick", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.STONE, 14).shape(0,0,0,16,16,16);
        type("entry_tile", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.STONE, 14).shape(0,0,0,16,16,16);
        type("boot_grate", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 34).shape(0,0,0,16,16,16);
    }

    private static void definePlay() {
        type("play_spinner", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.METAL, 180)
                .shape(2, 0, 2, 14, 4, 14, 0, 4, 0, 16, 10, 16, 1, 10, 11, 15, 15, 15);
        type("play_slide", OUTDOOR, VariantSet.NONE, Form.LONG, Material.METAL, 205)
                .shape(0,0,1, 4,3.25,15, 4,0,1, 8,4.875,15, 8,0,1, 12,6.5,15, 12,0,1, 16,8.25,15)
                .upper(0,0,1, 4,9.875,15, 4,0,1, 8,11.5,15, 8,0,1, 13,12,15, 13,0,1, 16,6,15);
        type("sandpit", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 58)
                .shape(0,0,0, 16,4,16, 2,4,3, 10,8,12, 10,4,6, 14,8,11);
        type("spring_pony", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 105).seat()
                .shape(3,0,3, 13,1.5,13, 6,1.5,5, 10,6,11, 4,6,1, 12,8,15, 5,8,0, 11,15,5);
        type("pull_up_bar", OUTDOOR, VariantSet.NONE, Form.TALL, Material.METAL, 145).use(Use.STRENGTH)
                .shape(.5,0,4, 4.5,3,12, 11.5,0,4, 15.5,3,12, 1.5,3,7, 3.5,16,9, 12.5,3,7, 14.5,16,9)
                .upper(1.5,0,7, 3.5,15,9, 12.5,0,7, 14.5,15,9, 0,12,6.75, 16,14,9.25);
        type("park_stepper", OUTDOOR, VariantSet.NONE, Form.TALL, Material.METAL, 265).use(Use.CARDIO)
                .shape(1,0,1, 15,2,15, 2,2,1.5, 14,6,11, 6.5,2,11, 9.5,16,14)
                .upper(6.5,0,11, 9.5,6,14, 1,4,5, 15,6,14, 5,6,10, 11,10,14);
        type("play_rubber", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 12).shape(0,0,0,16,16,16);
        type("track_rubber", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 12).shape(0,0,0,16,16,16);
    }

    private static void defineGarden() {
        type("pearl_fountain", OUTDOOR, VariantSet.NONE, Form.TALL, Material.STONE, 390).light(12)
                .shape(2.25, 0, 2.25, 13.75, 5, 13.75, 0, 5, 0, 16, 8.875, 16, 6, 8.875, 6, 10, 16, 10)
                .upper(5.375, 0, 5.375, 10.625, 2.5, 10.625, 3.125, 2.5, 3.125, 12.875, 6.375, 12.875,
                        6.375, 6.375, 6.375, 9.625, 8.5, 9.625);
        type("pool_border", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.STONE, 25)
                .shape(0, 0, 0, 16, 16, 16);
        type("blossom_tree", OUTDOOR, VariantSet.NONE, Form.TALL, Material.PLANT, 135)
                .shape(1.75, 0, 1.75, 14.25, 8.25, 14.25, 6, 8.25, 6.75, 9.25, 16, 9.25)
                .upper(6, 0, 6.75, 9.25, 3, 9.25, 0, 2.5, 4, 16, 9, 12.5,
                        4.5, 5, .875, 11, 9, 15.25, 3.5, 9, 3.75, 13.75, 14, 12.5);
        type("garden_cypress", OUTDOOR, VariantSet.NONE, Form.TALL, Material.PLANT, 115)
                .shape(1.75, 0, 1.75, 14.25, 8.25, 14.25, 6.875, 8.25, 6.875, 9.125, 12, 9.125,
                        2.75, 12, 2.75, 13.25, 16, 13.25)
                .upper(2.75, 0, 2.75, 13.25, 4, 13.25, 3.875, 4, 3.875, 12.125, 8.75, 12.125,
                        5.125, 8.75, 5.125, 10.875, 13.875, 10.875, 7, 13.875, 7, 9, 15.75, 9);
        type("box_hedge", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.PLANT, 32)
                .shape(0, 0, 1.75, 16, 11.75, 14.25);
        type("hydrangea", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.PLANT, 42)
                .shape(.5, 0, .5, 15.5, 7, 15.5, 1, 7, 1, 15, 13.75, 14.5, 6, 13.75, 6, 9, 15.375, 9);
        type("sun_border", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.PLANT, 55)
                .shape(0, 0, 2, 16, 5.625, 14, 1, 5.625, 3, 15, 12.875, 13);
        type("sage_trough", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.PLANT, 64)
                .shape(0, 0, 2, 16, 5.625, 14, 1, 5.625, 3, 15, 7.5, 13, 1.5, 7.5, 4, 14.5, 15.75, 11.5);
        type("agave_urn", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.PLANT, 80)
                .shape(2.375, 0, 2.375, 13.625, 7.625, 13.625, .875, 7.625, 6, 15.125, 11.625, 10,
                        6, 7.625, .875, 10, 11.625, 15.125, 3.375, 11.625, 3.375, 12.625, 14, 12.625,
                        7, 14, 7, 9, 15.5, 9);
    }

    private static void defineEstate() {
        type("citrus_planter", DECOR, VariantSet.NONE, Form.SIMPLE, Material.PLANT, 75)
                .shape(3.375, 0, 3.375, 12.625, 6.125, 12.625, 7.375, 6.125, 7.375, 8.625, 11.25, 8.625,
                        2, 9, 2.25, 14.25, 15.875, 13.75);
        type("house_model", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.WOOD, 115).light(6)
                .shape(.5, 0, .75, 15.5, 1.875, 15.25, 3.25, 1.875, 3.5, 12.75, 7.5, 13,
                        5.25, 7.5, 3.5, 10.75, 10.125, 13, 1, 1.875, 8, 3, 5.875, 10, 12.875, 1.875, 4.375, 14.875, 6.25, 6.375);
        type("apartment_model", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.WOOD, 140).light(7)
                .shape(.5, 0, .75, 15.5, 1.875, 15.25, 3, 1.875, 4.25, 9, 15, 12.5,
                        9, 1.875, 6.25, 13.5, 9.5, 12.75, 4.875, 15, 7, 8, 15.875, 10.75);
        type("shop_model", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.WOOD, 120).light(6)
                .shape(.5, 0, .75, 15.5, 1.875, 15.25, 2, 1.875, 5.75, 14, 8.25, 13.875,
                        2, 5.125, 3.25, 14, 7, 5.75, 5, 8.25, 5.75, 11, 9.875, 6.375);
        type("plan_easel", OFFICE, VariantSet.NONE, Form.TALL, Material.WOOD, 190)
                .shape(1.75, 0, 3, 4, 1.5, 14.5, 12, 0, 3, 14.25, 1.5, 14.5,
                        2, 1.5, 7.25, 3.75, 8, 9.25, 12.25, 1.5, 7.25, 14, 8, 9.25,
                        .5, 7.5, 3, 15.5, 8, 7.25, .75, 8, 5.375, 15.25, 16, 9.25)
                .upper(.75, 0, 5.375, 15.25, 13.375, 9.25, 5, 13.375, 5, 11, 14.125, 7);
        type("key_display", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.METAL, 95)
                .shape(.75, 0, 9, 15.25, 15.25, 15.75, 1, 0, 7, 15, .875, 9);
        type("agency_desk", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 195).storage(1)
                .shape(1.125, 0, 1.5, 2.875, 14.25, 14.5, 13.125, 0, 1.5, 14.875, 14.25, 14.5,
                        2.875, 9.25, 2, 13.125, 14.25, 14, 2.875, 3.5, 3, 13.125, 9.25, 4, 0, 14.25, 0, 16, 16, 16);
        type("lounge_chair", SEATING, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 125).seat()
                .shape(1.5, 0, 1.5, 14.5, 8.375, 14.5, 2.5, 8.375, 11.375, 13.5, 15.625, 15,
                        1, 8.375, 2.75, 2.5, 11, 14, 13.5, 8.375, 2.75, 15, 11, 14);
        type("estate_sign", DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 125).mount(Mount.WALL)
                .shape(0, 2.75, 14.375, 16, 13.25, 16);
    }

    private static void defineCivic() {
        type("vacancy_kiosk", ELECTRONICS, VariantSet.NONE, Form.TALL, Material.METAL, 440)
                .shape(1, 0, 2, 15, 2.5, 15, 3, 2.5, 4.625, 13, 16, 13)
                .upper(2, 0, 2, 14, 3.25, 13.5, .5, 3.25, 3, 15.5, 14.75, 9, 3, 3.25, 9, 13, 13, 13);
        type("archive_cabinet", OFFICE, VariantSet.NONE, Form.TALL, Material.METAL, 260).storage(3)
                .shape(.5, 0, 1, 15.5, 16, 15.25).upper(.5, 0, 1, 15.5, 14, 15.25);
        type("service_desk", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 150).storage(1)
                .shape(0, 0, 1.5, 16, 14, 15, 0, 14, 0, 16, 16, 16);
        type("civic_seat", SEATING, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 90).seat()
                .shape(1, 0, 1.25, 15, 8.25, 14, 1, 8.25, 12.25, 15, 15.75, 14.75,
                        .5, 8.25, 2, 1.5, 11, 12.25, 14.5, 8.25, 2, 15.5, 11, 12.25);
        type("document_tray", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 45).storage(1)
                .shape(1.375, 0, 1.375, 14.625, 7.25, 14.5);
        type("office_stamp", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.METAL, 65)
                .shape(1, 0, 2, 15, .75, 14, 2.5, .75, 5, 9.5, 11.75, 10, 10.75, .75, 6, 14.5, 9, 11);
        type("civic_directory", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 220).light(5)
                .shape(1, 0, 3, 15, 1, 14, 5, 1, 7, 11, 6, 12, .5, 2.25, 3.75, 15.5, 15.25, 7);
        type("civic_sign", DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 130).mount(Mount.WALL)
                .shape(0, 2.625, 14.25, 16, 13.375, 16);
    }

    private static void defineRotor() {
        type("hydraulic_press", SHOP, VariantSet.NONE, Form.TALL, Material.METAL, 760)
                .shape(.5, 0, 1, 15.5, 12, 16, .25, 12, 2.5, 2.75, 16, 14.5, 13.25, 12, 2.5, 15.75, 16, 14.5,
                        3.125, 12, 3.75, 12.875, 14, 13.75)
                .upper(.25, 0, 2.5, 2.75, 7.75, 14.5, 13.25, 0, 2.5, 15.75, 7.75, 14.5,
                        3.25, 3, 3.625, 12.75, 7.75, 13.875, .25, 7.75, 2, 15.75, 13.75, 15, 4.5, 13.75, 5, 11.5, 15, 12);
        type("milling_machine", SHOP, VariantSet.NONE, Form.TALL, Material.METAL, 680)
                .shape(.5, 0, 1, 15.5, 12, 16, 2, 12, 1, 10, 15.75, 9.5, 9.75, 12, 9, 15, 16, 15)
                .upper(9.75, 0, 9, 15, 10.75, 15, 2, 4, 3, 15.75, 11, 9, 3, 11, 4, 8, 12.875, 9,
                        4, 2, 5, 7.5, 6.75, 8.5);
        type("arc_welder", SHOP, VariantSet.NONE, Form.TOGGLE, Material.METAL, 310).light(12)
                .shape(.25, 0, 1, 15.75, 6.5, 15, 8.25, 6.5, 2.5, 15.5, 15.75, 14.25, 2, 6.5, 2, 8.25, 12, 12);
        type("factory_belt", SHOP, VariantSet.NONE, Form.TOGGLE, Material.METAL, 175)
                .shape(0, 9.25, 1, 16, 12, 15, 1, 0, 1.75, 15, 9.25, 14.25);
        type("breaker_panel", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 95).mount(Mount.WALL)
                .shape(2, 1.25, 9, 14, 14.75, 16);
        type("valve_pipe", SHOP, VariantSet.NONE, Form.TOGGLE, Material.METAL, 80).mount(Mount.WALL)
                .shape(5, 0, 10, 11, 16, 16, 3, 3, 3.5, 13, 13, 10);
        type("tool_cabinet", SHOP, VariantSet.NONE, Form.TALL, Material.METAL, 290).storage(3)
                .shape(.5, 0, 1.5, 15.5, 16, 15.5).upper(.5, 0, 1.5, 15.5, 14.125, 15.5);
        type("vise_bench", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 190).use(Use.CRAFT)
                .shape(0, 0, 0, 16, 12.5, 16, 1.25, 12.5, .25, 7.25, 16, 7);
        type("rotor_sign", DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 145).mount(Mount.WALL).light(5)
                .shape(0, 2.625, 14, 16, 13.375, 16);
    }

    private static void defineDepot() {
        type("cargo_rack", SHOP, VariantSet.NONE, Form.TALL, Material.METAL, 230)
                .shape(0, 0, .5, 16, 16, 15.5).upper(0, 0, .5, 16, 16, 15.5);
        type("freight_pallet", SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 75)
                .shape(.25, 0, .25, 15.75, 11.375, 15.75);
        type("pallet_jack", SHOP, VariantSet.NONE, Form.TALL, Material.METAL, 425)
                .shape(1.5, 1.875, 4, 14.5, 12, 15.75, 3, 0, .5, 13, 7.5, 4, 6, 7.5, 1, 10, 16, 3)
                .upper(4.625, 0, 1.25, 11.375, 5.25, 3);
        type("inbound_bin", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 130).storage(2)
                .shape(.5, 0, .625, 15.5, 15.75, 15.375);
        type("dispatch_bin", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 155).storage(3)
                .shape(.5, 0, .625, 15.5, 16, 15.375);
        type("roller_line", SHOP, VariantSet.NONE, Form.TOGGLE, Material.METAL, 440).light(4)
                .shape(0, 9, 1, 16, 12, 15, 1, 0, 2, 15, 9, 14, 4, 5.875, .375, 12, 9, 2);
        type("dock_beacon", LIGHTING, VariantSet.NONE, Form.TOGGLE, Material.METAL, 55).light(13)
                .shape(4.5, 0, 4.5, 11.5, 6.5, 11.5);
        type("depot_sign", DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 140).mount(Mount.WALL).light(5)
                .shape(0, 3, 14, 16, 13, 16);
    }

    private static void defineHotel() {
        type("hotel_desk", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 285)
                .shape(0, 0, 1, 16, 14, 15, 0, 14, 0, 16, 16, 16);
        type("hotel_bell", DECOR, VariantSet.NONE, Form.TOGGLE, Material.METAL, 35)
                .shape(5, 0, 5, 11, 3.75, 11);
        type("hotel_sign", DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 155).mount(Mount.WALL).light(6)
                .shape(0, 2, 14, 16, 14, 16);
        type("luggage_cart", BEDROOM, VariantSet.NONE, Form.TALL, Material.METAL, 220).storage(3)
                .shape(.5, 0, 2.5, 15.5, 16, 13.5).upper(.5, 0, 3, 15.5, 10, 13);
        type("suitcase", BEDROOM, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 85).storage(1)
                .shape(4, 0, 5, 12, 10.5, 11);
        type("hotel_safe", BEDROOM, VariantSet.NONE, Form.SIMPLE, Material.METAL, 360)
                .shape(1.5, 0, 2.5, 14.5, 10, 14);
        type("quiet_sign", DECOR, VariantSet.NONE, Form.TOGGLE, Material.METAL, 35).mount(Mount.WALL)
                .shape(2, 1, 14, 14, 9, 16);
        type("hotel_door", BEDROOM, VariantSet.NONE, Form.TALL, Material.METAL, 475)
                .shape(0, 0, 6, 16, 16, 10).upper(0, 0, 6, 16, 16, 10);
    }

    private static void defineForecourt() {
        type("fuel_pump", OUTDOOR, VariantSet.NONE, Form.TALL, Material.METAL, 590).light(5)
                .shape(0, 0, 2, 16, 1, 14, 4, 1, 3, 15.5, 16, 13, 0, 4, 5, 4, 16, 9)
                .upper(3.5, 0, 2.5, 16, 13, 13.5, 0, 0, 5, 3.5, 10, 9);
        type("service_pylon", OUTDOOR, VariantSet.NONE, Form.TALL, Material.METAL, 215).light(9)
                .shape(1, 0, 4, 15, 2, 12, 2, 2, 6, 14, 16, 10)
                .upper(1, 0, 5.5, 15, 15, 10.5);
        type("air_compressor", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.METAL, 240).light(3)
                .shape(1, 0, 3, 15, 9, 13, 2, 9, 4, 14, 14, 12);
        type("garage_wheel", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.METAL, 65)
                .shape(2, 0, 5, 14, 10, 11).upper(2, 0, 5, 14, 12, 11);
        type("tool_cart", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 215).storage(3)
                .shape(1, 0, 2.5, 15, 16, 13.5);
        type("tool_board", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 95).mount(Mount.WALL)
                .shape(0, 1, 13, 16, 15, 16);
        type("work_light", LIGHTING, VariantSet.NONE, Form.TOGGLE, Material.METAL, 65).light(14)
                .shape(2, 0, 4, 14, 2, 12, 2, 2, 5, 14, 10, 11);
        type("safety_bollard", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 35)
                .shape(5, 0, 5, 11, 1, 11, 6, 1, 6, 10, 13, 10);
    }

    private static void defineBank() {
        type("bank_sign", DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 125).mount(Mount.WALL)
                .shape(0, 3, 14.125, 16, 13, 16);
        type("bank_counter", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 210)
                .shape(0, 0, 1, 16, 13.5, 15, 0, 13.5, 0, 16, 16, 16);
        type("bank_lamp", LIGHTING, VariantSet.NONE, Form.TOGGLE, Material.METAL, 65).light(13)
                .shape(4, 0, 5, 12, 1.875, 11, 6.75, 1.875, 8, 9.25, 6.375, 10, 2.5, 5.75, 4.125, 13.5, 9, 8.375);
        type("cash_counter", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 295).light(4)
                .shape(2.5, 0, 3, 13.5, 6.25, 13, 3.25, 6.25, 7, 12.75, 8.75, 12);
        type("teller_window", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.METAL, 185).light(6)
                .shape(0, 0, 6, 16, 16, 10, 4, .5, 4, 12, .75, 12, .875, 0, 3, 3.625, 2.25, 5.75);
        type("deposit_boxes", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 460).storage(2)
                .shape(0, 0, 1, 16, 16, 16);
    }

    private static void defineFireStation() {
        type("fire_sign", DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 95).mount(Mount.WALL)
                .shape(0, 2, 14.125, 16, 14, 16);
        type("fire_dispatch", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 720).light(6)
                .shape(.75, 0, 2, 15.25, 2.5, 14, 1, 2.5, 8.5, 15, 11, 13);
        type("fire_alarm", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 125).mount(Mount.WALL).light(10)
                .shape(4, 1, 12, 12, 15, 16, 5, 8, 11, 11, 14, 12);
        type("fire_extinguisher", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.METAL, 165)
                .shape(5.5, 0, 5.5, 10.5, 10, 10.5, 5, 10, 6, 11, 12.5, 10, 4, 3, 6, 5.5, 11, 9);
        type("fire_hose", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.METAL, 310).mount(Mount.WALL)
                .shape(1, 1, 10.25, 15, 15, 16, 10.5, 2, 9.5, 14, 13, 10.25);
        type("air_pack", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.METAL, 390)
                .shape(3, 0, 5, 13, 14, 12.5, 4, 2, 3.5, 11, 9, 5);
        type("fire_desk", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 230).storage(2)
                .shape(.5, 0, 1.5, 15.5, 14.5, 15, 0, 14.5, 1, 16, 16, 15.5);
        // Two-block sections fit inside the existing three-block doors with a clear side aisle.
        for (String id : new String[]{"engine_front", "engine_frame", "engine_rear"}) {
            type(id, DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 320)
                    .shape(0, 4, 0, 16, 16, 16, 0, 0, 2, 16, 4, 14);
        }
        type("engine_cab", DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 450)
                .shape(0, 0, 1.5, 16, 13, 16, 0, 13, 5, 16, 15, 10);
        for (String id : new String[]{"engine_shutter", "engine_pump"}) {
            type(id, DECOR, VariantSet.NONE, Form.LONG, Material.METAL, 310)
                    .shape(0, 0, 0, 16, 12, 16, 0, 12, 0, 16, 15, 16);
        }
    }

    private static void definePolice() {
        type("armory_locker", OFFICE, VariantSet.NONE, Form.TALL, Material.METAL, 440)
                .storage(4).shape(.5, 0, 4.375, 15.5, 16, 16, 2.375, 12.25, 3.25, 4.5, 16, 4.375)
                .upper(.5, 0, 4.25, 15.5, 14, 16, 2.375, 0, 3.25, 4.5, 1, 4.25, 10.25, 6, 3.75, 11.125, 6.875, 4.25);
        for (String id : new String[]{"patrol_locker", "fire_locker"}) {
            type(id, OFFICE, VariantSet.NONE, Form.TALL, Material.METAL, 440)
                    .storage(4).shape(.5, 0, 4.5, 15.5, 16, 16).upper(.5, 0, 4.25, 15.5, 14, 16);
        }
        type("police_counter", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 180)
                .shape(0, 0, .625, 16, 14, 15, 0, 14, 0, 16, 16, 16);
        type("police_terminal", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 740).light(4)
                .shape(1, 0, 2, 15, 1, 13, 6, 1, 9, 10, 3, 12, 2, 3, 9, 14, 10, 12);
        type("police_camera", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 220).mount(Mount.WALL)
                .shape(6, 9, 8.9375, 10, 13, 16, 6.5, 7, 12, 9.5, 10, 16);
        type("case_board", OFFICE, VariantSet.NONE, Form.LONG, Material.WOOD, 135).mount(Mount.WALL)
                .shape(0, .75, 13.5, 16, 15, 16);
        type("patrol_radio", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 130)
                .shape(6.5, 0, 6.4, 9.5, 1, 9.5, 6.875, 1, 7, 9, 4.125, 9, 7, 4.125, 7.5, 7.5, 5.5, 8);
        type("handcuffs", DECOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 34)
                .shape(5, 0, 6.75, 11, .5, 9.25);
        type("evidence_box", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 68)
                .storage(1).shape(4, 0, 4.9375, 12, 5, 11);
        type("case_files", DECOR, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 22)
                .shape(5, 0, 5.5, 11, 1, 10.5);
    }

    private static void defineCafe() {
        type("school_desk", TABLES, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 85).storage(1)
                .shape(0, 14, 1, 16, 16, 15, 1, 0, 2, 3, 14, 14, 13, 0, 2, 15, 14, 14, 3, 10, 4, 13, 14, 14);
        type("school_chair", SEATING, VariantSet.NONE, Form.SIMPLE, Material.METAL, 45).seat()
                .shape(2, 0, 2, 14, 8, 14, 2, 8, 12, 14, 16, 14);
        type("teacher_desk", TABLES, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 210).storage(2)
                .shape(0, 14, 0, 16, 16, 16, 1, 0, 1, 7, 14, 15, 13, 0, 1, 15, 14, 15, 7, 6, 13, 13, 14, 15);
        type("chalkboard", OFFICE, VariantSet.NONE, Form.LONG, Material.WOOD, 120)
                .mount(Mount.WALL).use(Use.CHALKBOARD).shape(0, 1, 14, 16, 15, 16, 0, 1, 12, 16, 2, 14);
        type("school_bell", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.METAL, 95)
                .mount(Mount.WALL).use(Use.SCHOOL_BELL).shape(3, 2, 10, 13, 14, 16);
        type("school_locker", OFFICE, VariantSet.NONE, Form.TALL, Material.METAL, 155)
                .storage(3).shape(0, 0, 3, 16, 16, 16).upper(0, 0, 3, 16, 16, 16);
        type("school_bag", DECOR, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 52)
                .storage(1).shape(4.875, 0, 5.9375, 11.125, 6.6, 10.0625, 7, 6.6, 8, 9, 7.5625, 8.5);
        type("open_textbook", DECOR, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 18)
                .shape(1, 0, 2, 15, 2, 14);
        type("microscope", OFFICE, VariantSet.NONE, Form.TOGGLE, Material.METAL, 320)
                .light(6).shape(3, 0, 3, 13, 2, 14, 4, 2, 4, 12, 15, 13);
        type("lab_glassware", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.GLASS, 85)
                .shape(1, 0, 3, 15, 10, 13);

        // Medical equipment is available individually in the same catalogue as the city furnishings.
        type("hospital_bed", BEDROOM, VariantSet.NONE, Form.BED, Material.METAL, 650);
        type("iv_stand", OFFICE, VariantSet.NONE, Form.TALL, Material.METAL, 180)
                .shape(2, 0, 2, 14, 3, 14, 7, 3, 7, 9, 16, 9).upper(7, 0, 7, 9, 16, 9, 2, 5, 6, 14, 16, 10);
        type("vital_monitor", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 530).light(5)
                .shape(3, 0, 4, 13, 3, 12, 1, 3, 4, 15, 13, 12);
        type("xray_viewer", ELECTRONICS, VariantSet.NONE, Form.TOGGLE, Material.METAL, 360).light(10)
                .shape(2, 0, 4, 14, 2, 13, 1, 2, 8, 15, 16, 12);
        type("bedside_cabinet", BEDROOM, VariantSet.NONE, Form.SIMPLE, Material.METAL, 135).storage(1)
                .shape(0.5, 0, 1, 15.5, 16, 15.5);
        type("medical_cart", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 210).storage(2)
                .shape(1, 0, 2, 15, 12, 14, 2, 12, 4, 13, 16, 12);
        type("pharmacy_counter", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 195).shape(0, 0, 0, 16, 16, 16);
        type("medicine_case", SHOP, VariantSet.NONE, Form.SIMPLE, Material.GLASS, 240).storage(2)
                .shape(0, 0, 0, 16, 16, 16);
        type("pharmacy_shelf", SHOP, VariantSet.NONE, Form.TALL, Material.METAL, 290).storage(3)
                .shape(0, 0, 5, 16, 16, 16).upper(0, 0, 5, 16, 16, 16);
        type("pharmacy_sign", SHOP, VariantSet.NONE, Form.TOGGLE, Material.METAL, 110).mount(Mount.WALL).light(13)
                .shape(5, 1, 13, 11, 15, 16, 1, 5, 13, 15, 11, 16);

        type("cafe_counter", SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 175).shape(0, 0, 0, 16, 16, 16);
        type("cafe_table", TABLES, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 105)
                .shape(0, 14, 0, 16, 16, 16, 6, 1, 6, 10, 14, 10, 2, 0, 2, 14, 1, 14);
        type("cafe_chair", SEATING, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 65).seat()
                .shape(2, 0, 2, 14, 8, 14, 2, 8, 12, 14, 16, 14);
        type("cafe_booth", SEATING, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 120).seat()
                .shape(0, 0, 1, 16, 8, 16, 0, 8, 12, 16, 16, 16);
        type("cafe_tray", SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 22).storage(1)
                .shape(1, 0, 2, 15, 1.5, 14, 2, 1.5, 4, 8, 6, 11, 8, 1.5, 4, 14, 3.5, 12);
        type("cup_station", SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 32).shape(1, 0, 3, 15, 9.5, 13);
        for (String id : List.of("pastry_case", "bread_case")) {
            type(id, SHOP, VariantSet.NONE, Form.SIMPLE, Material.GLASS, 265).storage(1).shape(0, 0, 0, 16, 16, 16);
        }
        for (String id : List.of("cafe_menu", "bakery_menu")) {
            type(id, SHOP, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 38).mount(Mount.WALL)
                    .shape(0.5, 0.5, 14.5, 15.5, 15.5, 16);
        }
        type("cafe_pendant", LIGHTING, VariantSet.NONE, Form.TOGGLE, Material.METAL, 65)
                .mount(Mount.CEILING).light(14).shape(3, 3, 3, 13, 9, 13, 6, 9, 6, 10, 16, 10);
    }

    /**
     * The second furniture set (added after Stage 8): kitchen gadgets, more storage, garden and patio pieces and a few
     * home extras. All models and textures are original (tools/furnigen).
     */
    private static void defineExtraTypes() {
        VariantSet wood = VariantSet.WOOD;
        VariantSet fabric = VariantSet.FABRIC;
        // Kitchen
        type("kitchen_drawer", KITCHEN, wood, Form.SIMPLE, Material.WOOD, 170).storage(1).shape(0, 0, 0, 16, 16, 16);
        type("toaster", KITCHEN, VariantSet.finish("white", "steel", "black", "red"), Form.TOGGLE, Material.METAL, 35)
                .shape(3.75, 0, 4.75, 13.5, 6, 11.25);
        type("range_hood", KITCHEN, VariantSet.FINISH, Form.TOGGLE, Material.METAL, 160).mount(Mount.WALL).light(10)
                .shape(1, 3, 4, 15, 8, 16, 5, 8, 11, 11, 16, 16);
        type("cutting_board", KITCHEN, wood, Form.SIMPLE, Material.WOOD, 15).shape(2, 0, 4, 15.5, 1.5, 12);
        type("storage_jar", KITCHEN, wood, Form.SIMPLE, Material.GLASS, 20).storage(1).shape(4, 0, 4, 12, 11.5, 12);
        // Bedroom
        type("storage_cabinet", BEDROOM, wood, Form.SIMPLE, Material.WOOD, 150).storage(2).shape(0.75, 0, 1.5, 15.25, 16, 16);
        // Bathroom
        type("towel_rack", BATHROOM, fabric, Form.SIMPLE, Material.FABRIC, 25).mount(Mount.WALL)
                .shape(2, 3, 12.25, 14, 11.5, 16);
        // Electronics
        type("laptop", ELECTRONICS, VariantSet.finish("black", "steel", "white"), Form.TOGGLE, Material.METAL, 650).light(3)
                .shape(2, 0, 1.9375, 14, 1.25, 11.125, 2, 1.25, 10, 14, 5, 12.75,
                        2, 5, 11.5, 14, 8.375, 14);
        // Lighting
        type("ceiling_fan", LIGHTING, wood, Form.TOGGLE, Material.WOOD, 130).mount(Mount.CEILING).light(13)
                .shape(3, 10, 3, 13, 16, 13);
        // Decor
        type("door_mat", DECOR, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 15).shape(1, 0, 3, 15, 0.75, 13);
        type("recycling_bin", DECOR, VariantSet.NONE, Form.SIMPLE, Material.METAL, 40).storage(1)
                .shape(2.5, 0, 2.5, 13.5, 15, 13.5);
        // Outdoor
        type("grill", OUTDOOR, VariantSet.finish("black", "red", "blue", "green"), Form.TOGGLE, Material.METAL, 260).light(8)
                .shape(1.5, 0, 3, 16, 11, 13.5, 1.5, 11, 12.5, 12.5, 17, 13.5);
        type("cooler", OUTDOOR, VariantSet.finish("red", "blue", "green", "white"), Form.SIMPLE, Material.METAL, 60).storage(1)
                .shape(1.75, 0, 3.75, 14.25, 11.5, 12.25);
        type("deck_chair", OUTDOOR, wood, Form.SIMPLE, Material.WOOD, 75).seat()
                .shape(2, 0, 1, 14, 7, 12, 2, 6, 11, 14, 15, 16);
        type("parasol", OUTDOOR, fabric, Form.TALL, Material.FABRIC, 140)
                .shape(4, 0, 4, 12, 1.5, 12, 7, 1.5, 7, 9, 16, 9).upper(0, 10, 0, 16, 14, 16, 7, 0, 7, 9, 10, 9);
        type("trampoline", OUTDOOR, fabric, Form.SIMPLE, Material.FABRIC, 280).bouncy().shape(0, 0, 0, 16, 5.5, 16);
        // Shop
        type("crate", SHOP, wood, Form.SIMPLE, Material.WOOD, 30).storage(2).shape(0.5, 0, 0.5, 15.5, 14, 15.5);
    }

    /**
     * The third furniture set (Stage 13): many decorative pieces and working ones (a workbench, a coffee machine, a
     * radio, instruments, sports equipment, vending machinesвЂ¦). Uses are handled by {@link FurnitureUses}. Existing
     * types only gain uses here, never variants (generated rooms pick variants by index).
     */
    private static void defineStage13Types() {
        VariantSet wood = VariantSet.WOOD;
        VariantSet fabric = VariantSet.FABRIC;
        // Uses of older pieces
        existing("bookshelf").enchantPower(1.0F);
        existing("kitchen_sink").use(Use.WATER);
        existing("bathroom_sink").use(Use.WATER);
        existing("water_cooler").use(Use.WATER);
        existing("stove").use(Use.COOK);
        existing("microwave").use(Use.COOK);
        existing("grill").use(Use.COOK);
        existing("wall_clock").use(Use.CLOCK);
        // Seating
        type("rocking_chair", SEATING, wood, Form.SIMPLE, Material.WOOD, 110).seat()
                .shape(2, 0, 1, 14, 9.5, 13, 2, 9.5, 11, 14, 16, 15.5);
        type("bean_bag", SEATING, fabric, Form.SIMPLE, Material.FABRIC, 70).seat().shape(1.5, 0, 1.5, 14.5, 6, 14.5,
                2, 6, 9, 14, 12.5, 14.5);
        type("ottoman", SEATING, fabric, Form.SIMPLE, Material.FABRIC, 55).seat().shape(2, 0, 2, 14, 8.5, 14);
        type("gaming_chair", SEATING, VariantSet.fabric("red", "blue", "green", "pink"), Form.SIMPLE, Material.FABRIC, 260)
                .seat().shape(1, 0, 2, 15, 8, 14, 2, 8, 12, 14, 14, 15, 4, 14, 12, 12, 16, 15,
                        2.75, 8, 3, 4.25, 8.625, 12, 11.75, 8, 3, 13.25, 8.625, 12,
                        1, 8, 4, 2.75, 11, 10.5, 13.25, 8, 4, 15, 11, 10.5);
        // Tables
        type("side_table", TABLES, wood, Form.SIMPLE, Material.WOOD, 45).shape(3, 0, 3, 13, 11.5, 13);
        type("round_table", TABLES, wood, Form.SIMPLE, Material.WOOD, 130).shape(0.5, 14, 0.5, 15.5, 16, 15.5, 6, 0, 6, 10, 14, 10);
        // Bedroom
        type("crib", BEDROOM, wood, Form.SIMPLE, Material.WOOD, 160).shape(1, 0, 1, 15, 13, 15);
        type("toy_box", BEDROOM, wood, Form.SIMPLE, Material.WOOD, 50).storage(2).shape(0.75, 0, 2.25, 15.25, 10.5, 14.25);
        type("vanity_table", BEDROOM, wood, Form.SIMPLE, Material.WOOD, 210).storage(1).shape(0, 0, 5.5, 16, 16, 16);
        type("dressing_mirror", BEDROOM, wood, Form.TALL, Material.GLASS, 120).shape(2, 0, 6, 14, 16, 13)
                .upper(2.5, 0, 8.75, 13.5, 14, 10.5);
        type("coat_rack", BEDROOM, wood, Form.SIMPLE, Material.WOOD, 35).shape(4, 0, 4.5, 12, 16, 11.5);
        type("shoe_rack", BEDROOM, wood, Form.SIMPLE, Material.WOOD, 40).storage(1).shape(0.5, 0, 4.5, 15.5, 11, 15.5);
        type("tall_bookcase", BEDROOM, wood, Form.TALL, Material.WOOD, 240).enchantPower(1.0F)
                .shape(0, 0, 2, 16, 16, 16).upper(0, 0, 1.5, 16, 16, 16);
        // Kitchen
        type("kitchen_island", KITCHEN, wood, Form.SIMPLE, Material.WOOD, 260).storage(1).shape(0, 0, 0, 16, 16, 16);
        type("coffee_machine", KITCHEN, VariantSet.finish("black", "steel", "white"), Form.SIMPLE, Material.METAL, 180)
                .use(Use.COFFEE).shape(4, 0, 2.75, 12, 12.5, 13);
        type("kettle", KITCHEN, VariantSet.finish("white", "steel", "red"), Form.SIMPLE, Material.METAL, 30).use(Use.TEA)
                .shape(4.5, 0, 2.5, 11.5, 8, 13.5);
        type("blender", KITCHEN, VariantSet.finish("white", "black", "red"), Form.SIMPLE, Material.METAL, 45)
                .shape(5, 0, 4.75, 12, 12, 11);
        type("fruit_bowl", KITCHEN, VariantSet.NONE, Form.SIMPLE, Material.STONE, 20)
                .shape(5.5, 0, 5.5, 10.5, 0.5, 10.5, 4, 0.5, 4, 12, 1.5, 12,
                        3, 1.5, 4, 13, 3, 12, 4, 1.5, 3, 12, 3, 13,
                        4.5, 3, 4.5, 11.625, 5.25, 12, 4.5, 5.25, 7, 11.5, 6.125, 11);
        type("spice_rack", KITCHEN, wood, Form.SIMPLE, Material.WOOD, 25).mount(Mount.WALL).shape(1, 2.5, 11.5, 15, 14, 16);
        type("built_in_oven", KITCHEN, VariantSet.FINISH, Form.SIMPLE, Material.METAL, 420).use(Use.COOK)
                .shape(0, 0, 0, 16, 16, 16);
        type("dishwasher", KITCHEN, VariantSet.FINISH, Form.SIMPLE, Material.METAL, 380).storage(1).shape(0, 0, 0, 16, 16, 16);
        type("kitchen_trash", KITCHEN, VariantSet.finish("steel", "white", "black"), Form.SIMPLE, Material.METAL, 30)
                .use(Use.TRASH).shape(3.25, 0, 2.5, 12.75, 15.5, 12.25);
        // Bathroom
        type("bath_mat", BATHROOM, fabric, Form.SIMPLE, Material.FABRIC, 15).walkable().shape(1.5, 0, 3, 14.5, 0.75, 13);
        type("toilet_paper", BATHROOM, VariantSet.NONE, Form.SIMPLE, Material.METAL, 8).mount(Mount.WALL)
                .shape(4.5, 1.5, 11.25, 11.5, 9.5, 16);
        type("bathroom_cabinet", BATHROOM, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 75).mount(Mount.WALL).storage(1)
                .shape(2, 1, 10.25, 14, 15, 16);
        type("dryer", BATHROOM, VariantSet.NONE, Form.SIMPLE, Material.METAL, 350).storage(1).shape(0, 0, 0.25, 16, 16, 16);
        type("laundry_basket", BATHROOM, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 20).storage(1)
                .shape(2.75, 0, 2.5, 13.25, 11, 13.5);
        // Electronics
        type("radio", ELECTRONICS, wood, Form.TOGGLE, Material.WOOD, 120).use(Use.MUSIC).light(2)
                .shape(3, 0, 5.75, 13, 15, 11);
        type("game_console", ELECTRONICS, VariantSet.NONE, Form.SIMPLE, Material.METAL, 400).shape(3.25, 0, 2, 13.5, 2.5, 12);
        type("tv_stand", ELECTRONICS, wood, Form.SIMPLE, Material.WOOD, 140).storage(1).shape(0, 0, 1, 16, 16, 16);
        // Lighting
        type("chandelier", LIGHTING, VariantSet.NONE, Form.TOGGLE, Material.METAL, 380).mount(Mount.CEILING).light(15)
                .shape(0.75, 6.5, 0.75, 15.25, 16, 15.25);
        type("candle_holder", LIGHTING, VariantSet.NONE, Form.TOGGLE, Material.METAL, 25).light(12)
                .shape(5, 0, 5, 12.5, 12.5, 11);
        // Decor
        type("vase", DECOR, VariantSet.finish("white", "blue", "red", "green", "yellow", "black"), Form.SIMPLE, Material.STONE, 40)
                .shape(4, 0, 4, 12, 16, 12);
        type("globe", DECOR, wood, Form.SIMPLE, Material.WOOD, 60).use(Use.CARTOGRAPHY)
                .shape(2, 0, 2, 14, 15, 14);
        type("photo_frames", DECOR, wood, Form.SIMPLE, Material.WOOD, 25).shape(2.5, 0, 7.25, 13.5, 7, 9);
        type("book_stack", DECOR, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 20).shape(2, 0, 3, 14, 6, 13);
        type("aquarium", DECOR, VariantSet.NONE, Form.TOGGLE, Material.GLASS, 320).light(8).shape(0, 0, 2, 16, 16, 14);
        type("fireplace", DECOR, VariantSet.NONE, Form.TOGGLE, Material.STONE, 650).light(15).warmth()
                .shape(0, 0, 0, 16, 16, 16);
        type("grandfather_clock", DECOR, wood, Form.TALL, Material.WOOD, 450).use(Use.CLOCK).shape(2, 0, 4, 14, 16, 15)
                .upper(1.5, 0, 3.5, 14.5, 16, 15.5);
        type("wall_calendar", DECOR, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 10).mount(Mount.WALL).use(Use.CALENDAR)
                .shape(3.5, 2, 15.25, 12.5, 14, 16);
        type("wall_shelf", DECOR, wood, Form.SIMPLE, Material.WOOD, 35).mount(Mount.WALL).shape(0, 3, 10, 16, 15, 16);
        type("statue", DECOR, VariantSet.NONE, Form.SIMPLE, Material.STONE, 300).shape(3, 0, 3, 13, 16, 13);
        // Office
        type("safe", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 700).storage(3).shape(1, 0, 0, 15, 15, 16);
        type("shredder", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 90).use(Use.TRASH).shape(2.5, 0, 3.25, 13.5, 16, 12.5);
        type("drafting_table", OFFICE, wood, Form.SIMPLE, Material.WOOD, 230).use(Use.CARTOGRAPHY)
                .shape(0.5, 0, 1, 15.5, 15.25, 15);
        type("corkboard", OFFICE, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 30).mount(Mount.WALL).shape(0, 2, 14.75, 16, 15, 16);
        type("server_rack", OFFICE, VariantSet.NONE, Form.TALL, Material.METAL, 1200).light(4).shape(1, 0, 0.25, 15, 16, 16)
                .upper(0.75, 0, 0.25, 15.25, 16, 16);
        // Shop
        type("vending_machine", SHOP, VariantSet.finish("red", "blue", "black"), Form.TALL, Material.METAL, 900).use(Use.SNACK)
                .light(6).shape(0, 0, 0, 16, 16, 16).upper(0, 0, 0, 16, 16, 16);
        type("gumball_machine", SHOP, VariantSet.finish("red", "blue", "green"), Form.SIMPLE, Material.GLASS, 80)
                .use(Use.GUMBALL).shape(4.5, 0, 4.5, 11.5, 15.5, 11.5);
        type("shopping_cart", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 60)
                .shape(2, 0, 1, 14, 6, 14, 1.5, 6, 0.5, 14.5, 12.5, 13, 1.5, 11.5, 13, 14.5, 14, 15.5);
        type("magazine_rack", SHOP, VariantSet.NONE, Form.SIMPLE, Material.METAL, 70).shape(2, 0, 3, 14, 15, 13);
        type("mannequin", SHOP, fabric, Form.TALL, Material.FABRIC, 110).shape(3, 0, 5, 13, 16, 11).upper(3, 0, 6, 13, 14, 10);
        // Leisure
        type("piano", LEISURE, wood, Form.SIMPLE, Material.WOOD, 1500).instrument(NoteBlockInstrument.HARP)
                .shape(0, 0, 1, 16, 16, 16);
        type("guitar_stand", LEISURE, wood, Form.SIMPLE, Material.WOOD, 320).instrument(NoteBlockInstrument.GUITAR)
                .shape(4, 0, 6.75, 12, 16, 11);
        type("drum_kit", LEISURE, VariantSet.finish("red", "blue", "black"), Form.SIMPLE, Material.METAL, 700)
                .instrument(NoteBlockInstrument.BASEDRUM).shape(0, 0, 3, 16, 15.5, 16);
        type("arcade_machine", LEISURE, VariantSet.finish("black", "blue", "red"), Form.TALL, Material.METAL, 1100)
                .use(Use.ARCADE).light(7).shape(1, 0, 0.5, 15, 16, 16).upper(0.5, 0, 2.5, 15.5, 16, 16);
        type("pool_table", LEISURE, wood, Form.LONG, Material.WOOD, 1300).shape(0, 0, 0, 16, 15.5, 16);
        type("dartboard", LEISURE, VariantSet.NONE, Form.SIMPLE, Material.WOOD, 45).mount(Mount.WALL).use(Use.DARTS)
                .shape(1, 1, 12, 15, 15, 16);
        type("treadmill", LEISURE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 800).use(Use.CARDIO)
                .shape(0.5, 0, 0.75, 15.5, 4, 16, 0.5, 4, 0.75, 15.5, 16, 4);
        type("exercise_bike", LEISURE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 550).use(Use.CARDIO)
                .shape(4, 0, 1, 12, 16, 15);
        type("punching_bag", LEISURE, VariantSet.NONE, Form.SIMPLE, Material.FABRIC, 150).use(Use.STRENGTH)
                .shape(2, 0, 5, 14, 16, 15.5);
        type("dumbbell_rack", LEISURE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 200).use(Use.STRENGTH)
                .shape(1, 0, 4, 15, 12.25, 12);
        type("sewing_machine", LEISURE, VariantSet.NONE, Form.SIMPLE, Material.METAL, 260).use(Use.LOOM)
                .shape(1,0,3,15,2,13, 1,2,5,14,9,11);
        type("workbench", LEISURE, wood, Form.SIMPLE, Material.WOOD, 180).use(Use.CRAFT).shape(0, 0, 0, 16, 16, 16);
        type("easel", LEISURE, wood, Form.SIMPLE, Material.WOOD, 65).shape(2, 0, 4.5, 14, 16, 13);
        // Outdoor
        type("picnic_table", OUTDOOR, wood, Form.LONG, Material.WOOD, 210).seat().shape(0, 0, 0, 16, 12.5, 16);
        type("fire_pit", OUTDOOR, VariantSet.NONE, Form.TOGGLE, Material.STONE, 180).light(15).warmth().use(Use.COOK)
                .shape(1, 0, 1, 15, 4, 15);
        type("planter", OUTDOOR, wood, Form.SIMPLE, Material.WOOD, 45).shape(0.75, 0, 2.75, 15.25, 13, 13.25);
        type("garden_gnome", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.STONE, 20).shape(4, 0, 5.5, 12, 15.5, 10.5);
        type("bird_bath", OUTDOOR, VariantSet.NONE, Form.SIMPLE, Material.STONE, 70).use(Use.WATER).shape(2, 0, 2, 14, 11.5, 14);
        type("bicycle", OUTDOOR, VariantSet.finish("red", "blue", "green", "yellow", "black"), Form.SIMPLE, Material.METAL, 240)
                .shape(4.5, 0, 0.5, 11.5, 11, 15.5);
        type("doghouse", OUTDOOR, wood, Form.SIMPLE, Material.WOOD, 150).shape(0.5, 0, 0.5, 15.5, 15, 15.5);
        type("garden_lamp", OUTDOOR, VariantSet.finish("black", "steel"), Form.TOGGLE, Material.METAL, 60).light(15)
                .shape(5, 0, 5, 11, 16, 11);
    }

    /** An already defined type (to give it a use). */
    private static FurnitureType existing(String id) {
        FurnitureType type = type(id);
        if (type == null) {
            throw new IllegalStateException("Unknown furniture type " + id);
        }
        return type;
    }

    // ------------------------------------------------------------------------------------------------ registration

    /** Defines all types and registers their blocks and items. Called once before the registers are attached. */
    public static void bootstrap() {
        if (bootstrapped) {
            return;
        }
        bootstrapped = true;
        defineTypes();
        for (FurnitureType type : TYPES) {
            List<Entry> ofType = new ArrayList<>();
            for (String variant : type.variants().ids()) {
                String id = type.blockId(variant);
                DeferredBlock<Block> block = LCBlocks.BLOCKS.register(id, () -> createBlock(type, variant));
                DeferredItem<Item> item = LCItems.ITEMS.register(id, () -> type.form() == Form.BED
                        ? new BedItem(block.get(), new Item.Properties().stacksTo(1))
                        : type.id().equals("clothes_rack") ? new ClothesRack.RailItem(block.get())
                        : new BlockItem(block.get(), new Item.Properties()));
                Entry entry = new Entry(type, variant, id, block, item);
                ofType.add(entry);
                ENTRIES.add(entry);
                BY_ID.put(id, entry);
            }
            BY_TYPE.put(type, Collections.unmodifiableList(ofType));
        }
    }

    private static Block createBlock(FurnitureType type, String variant) {
        BlockBehaviour.Properties properties = properties(type);
        if (type.form() == Form.MATERIAL) {
            return new Block(properties);
        }
        if (type.form() == Form.BED) {
            return new FurnitureBedBlock(type, variant, properties);
        }
        if (type.id().equals("clothes_rack")) return new GarmentRailBlock(type, variant, properties);
        if (type.id().equals("fitting_booth")) return new FittingBoothBlock(type, variant, properties);
        if (BalconyFixtureBlock.handles(type.id())) return new BalconyFixtureBlock(type, variant, properties);
        if (type.id().equals("hotel_door")) return new HotelDoorBlock(type, variant, properties);
        if (type.hasStorage()) {
            return new FurnitureStorageBlock(type, variant, properties);
        }
        if (type.id().equals("shower")) {
            return new ShowerBlock(type, variant, properties);
        }
        return new FurnitureBlock(type, variant, properties);
    }

    private static BlockBehaviour.Properties properties(FurnitureType type) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of();
        switch (type.material()) {
            case WOOD -> properties.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(1.5F);
            case FABRIC -> properties.mapColor(MapColor.WOOL).sound(SoundType.WOOL).strength(0.8F);
            case METAL -> properties.mapColor(MapColor.METAL).sound(SoundType.METAL).strength(2.0F);
            case STONE -> properties.mapColor(MapColor.QUARTZ).sound(SoundType.STONE).strength(1.5F);
            case GLASS -> properties.mapColor(MapColor.NONE).sound(SoundType.GLASS).strength(0.6F);
            case PLANT -> properties.mapColor(MapColor.PLANT).sound(SoundType.AZALEA).strength(0.5F);
        }
        if (type.form() == Form.MATERIAL) {
            return properties;
        }
        FurnitureSounds.applyFixture(properties, type.id());
        properties.noOcclusion().isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false);
        if (type.isPassable()) {
            properties.noCollission();
        }
        if (type.multiBlock()) {
            properties.pushReaction(PushReaction.BLOCK);
        }
        int light = type.light();
        if (light > 0) {
            if (type.form() == Form.TOGGLE || type.id().equals("pearl_fountain")) {
                properties.lightLevel(state -> state.hasProperty(BlockStateProperties.LIT)
                        && state.getValue(BlockStateProperties.LIT) ? light : 0);
            } else {
                properties.lightLevel(state -> light);
            }
        }
        return properties;
    }

    // ------------------------------------------------------------------------------------------------ lookups

    public static List<FurnitureType> types() {
        return Collections.unmodifiableList(TYPES);
    }

    public static List<Entry> entries() {
        return Collections.unmodifiableList(ENTRIES);
    }

    public static List<Entry> entries(FurnitureType type) {
        return BY_TYPE.getOrDefault(type, List.of());
    }

    public static Optional<Entry> byId(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    /** Looks up by our registry name or a full id ({@code livingcities:sofa_red}). */
    public static Optional<Entry> byName(String name) {
        ResourceLocation location = ResourceLocation.tryParse(name);
        if (location != null && location.getNamespace().equals(dev.livingcities.LivingCities.MOD_ID)) {
            return byId(location.getPath());
        }
        return byId(name);
    }

    public static Optional<Entry> byBlock(Block block) {
        if (byBlock == null) {
            Map<Block, Entry> map = new IdentityHashMap<>();
            ENTRIES.forEach(entry -> map.put(entry.getBlock(), entry));
            byBlock = map;
        }
        return Optional.ofNullable(byBlock.get(block));
    }

    public static Optional<Entry> byState(BlockState state) {
        return byBlock(state.getBlock());
    }

    public static Optional<Entry> byItem(Item item) {
        return item instanceof BlockItem blockItem ? byBlock(blockItem.getBlock()) : Optional.empty();
    }

    /** The entry of a type in a variant, or the type's first variant if it has no such variant. */
    public static Entry of(String typeId, String variant) {
        Entry exact = BY_ID.get(typeId + "_" + variant);
        if (exact != null) {
            return exact;
        }
        Entry single = BY_ID.get(typeId);
        if (single != null) {
            return single;
        }
        for (Entry entry : ENTRIES) {
            if (entry.type().id().equals(typeId)) {
                return entry;
            }
        }
        throw new IllegalArgumentException("Unknown furniture type " + typeId);
    }

    @Nullable
    public static FurnitureType type(String id) {
        for (FurnitureType type : TYPES) {
            if (type.id().equals(id)) {
                return type;
            }
        }
        return null;
    }

    /** All furniture blocks (no renovation materials). */
    public static List<Block> furnitureBlocks() {
        return ENTRIES.stream().filter(entry -> entry.type().form() != Form.MATERIAL).map(Entry::getBlock).toList();
    }

    /** Blocks with an inventory (their main block carries a {@link FurnitureStorageBlockEntity}). */
    public static Block[] storageBlocks() {
        return ENTRIES.stream().filter(entry -> entry.type().hasStorage()).map(Entry::getBlock).toArray(Block[]::new);
    }

    /** Blocks whose non-main parts (and, for beds, both parts) carry an empty {@link FurniturePartBlockEntity}. */
    public static Block[] partBlocks() {
        return ENTRIES.stream().filter(entry -> entry.type().form() == Form.BED
                        || entry.type().id().equals("clothes_rack")
                        || entry.type().hasStorage() && entry.type().multiBlock())
                .map(Entry::getBlock).toArray(Block[]::new);
    }

    public static List<Block> allBlocks() {
        return ENTRIES.stream().map(Entry::getBlock).toList();
    }

    /** Wood variant matching a city palette's planks (oak for woods we have no furniture finish for). */
    public static String woodOf(BlockState planks) {
        String path = BuiltInRegistries.BLOCK.getKey(planks.getBlock()).getPath();
        for (String wood : VariantSet.WOOD_IDS) {
            if (path.equals(wood + "_planks")) {
                return wood;
            }
        }
        if (path.startsWith("mangrove") || path.startsWith("crimson")) {
            return "cherry";
        }
        if (path.startsWith("jungle") || path.startsWith("acacia")) {
            return "spruce";
        }
        return "oak";
    }
}
