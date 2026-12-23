package dev.livingcities.citizen;

import net.minecraft.util.RandomSource;

/**
 * Procedural look of a citizen as compact layer ids. Packed into one {@code long} (4 bits per field, bit 52 for
 * slim arms). R36 maps these same fields to geometry and colours via CitizenStyle. The legacy layers remain
 * available to resource packs. Hair, beard and accessory ID 0 denote absence. Bits 53–56 select a uniform.
 * Bits 57–63 still identify a complete look, now used to vary a slim outfit and hair without changing genetics.
 */
public record CitizenAppearance(int skin, int eyes, int brows, int mouth, int beard, int hair, int hairColor,
                                int top, int topColor, int bottom, int bottomColor, int shoes, int accessory,
                                boolean slim, int uniform, int look) {
    public static final int SKINS = 10;
    public static final int EYES = 10;
    public static final int BROWS = 10;
    public static final int MOUTHS = 10;
    public static final int BEARDS = 10;
    public static final int HAIRSTYLES = 14;
    public static final int TOPS = 12;
    public static final int BOTTOMS = 10;
    public static final int SHOES = 10;
    public static final int ACCESSORIES = 10;
    /** Number of uniform textures. */
    public static final int UNIFORMS = 1;
    public static final int UNIFORM_NONE = 0;
    public static final int UNIFORM_POLICE = 1;
    /** Number of complete young woman looks ({@code textures/entity/citizen/young_woman/<n>.png}). */
    public static final int YOUNG_WOMAN_LOOKS = 96;
    public static final int LOOK_NONE = 0;

    /** Hair colours (RGB): natural shades, grey and white, and two dyed colours. */
    public static final int[] HAIR_COLORS = {
            0x1C1816, 0x3C281C, 0x604028, 0x8C6440, 0x80341E, 0xBE622C,
            0xDEBE78, 0xEEE4C8, 0x969696, 0xE8E8E8, 0x3C5ABE, 0xD25A96};
    /** Clothing colours (RGB) used to tint tops and bottoms. */
    public static final int[] CLOTH_COLORS = {
            0xEBEBEB, 0x28282E, 0x22305C, 0x3460B4, 0x78B4E1, 0x1E8282, 0x3C823C, 0x6E783C,
            0xE6C83C, 0xE17D28, 0xBE2828, 0x6E1E28, 0xE182AA, 0x6E3C96, 0x6E4B32, 0xBEAF96};

    /**
     * The skin tones of the {@code skin/<n>.png} layers (RGB), light to dark; the same palette as
     * {@code tools/texgen/generate_citizen_textures.py}. Used to match a player's skin for family children.
     */
    public static final int[] SKIN_TONES = {
            0xF6DCC8, 0xEFCFB4, 0xE6BC98, 0xD9A77F, 0xC99068, 0xB67B52, 0x9C6440, 0x7F4F31, 0x633C25, 0x4A2C1B};

    private static final int GREY = 8;
    private static final int WHITE = 9;
    private static final int[] MALE_HAIR = {1, 2, 3, 4, 9, 10, 12, 14};
    private static final int[] FEMALE_HAIR = {5, 6, 7, 8, 9, 11, 12, 14};
    private static final int[] MALE_BOTTOMS = {0, 1, 4, 5, 7, 8, 9};
    private static final int EARRINGS = 7;
    private static final int GLASSES = 1;

    public CitizenAppearance {
        skin = Math.floorMod(skin, SKINS);
        eyes = Math.floorMod(eyes, EYES);
        brows = Math.floorMod(brows, BROWS);
        mouth = Math.floorMod(mouth, MOUTHS);
        beard = Math.floorMod(beard, BEARDS + 1);
        hair = Math.floorMod(hair, HAIRSTYLES + 1);
        hairColor = Math.floorMod(hairColor, HAIR_COLORS.length);
        top = Math.floorMod(top, TOPS);
        topColor = Math.floorMod(topColor, CLOTH_COLORS.length);
        bottom = Math.floorMod(bottom, BOTTOMS);
        bottomColor = Math.floorMod(bottomColor, CLOTH_COLORS.length);
        shoes = Math.floorMod(shoes, SHOES);
        accessory = Math.floorMod(accessory, ACCESSORIES + 1);
        uniform = Math.floorMod(uniform, UNIFORMS + 1);
        look = Math.floorMod(look, YOUNG_WOMAN_LOOKS + 1);
    }

    /** The same look wearing the given uniform. */
    public CitizenAppearance withUniform(int uniform) {
        return new CitizenAppearance(skin, eyes, brows, mouth, beard, hair, hairColor, top, topColor, bottom, bottomColor,
                shoes, accessory, slim, uniform, look);
    }

    /** The same citizen with a complete drawn look ({@link #LOOK_NONE} = back to layers). */
    public CitizenAppearance withLook(int look) {
        return new CitizenAppearance(skin, eyes, brows, mouth, beard, hair, hairColor, top, topColor, bottom, bottomColor,
                shoes, accessory, slim, uniform, look);
    }

    /** Whether the model has slim arms (complete looks are always slim). */
    public boolean slimArms() {
        return slim || look != LOOK_NONE;
    }

    public long pack() {
        int[] fields = {skin, eyes, brows, mouth, beard, hair, hairColor, top, topColor, bottom, bottomColor, shoes, accessory};
        long packed = 0L;
        for (int i = 0; i < fields.length; i++) {
            packed |= ((long) (fields[i] & 0xF)) << (i * 4);
        }
        if (slim) {
            packed |= 1L << 52;
        }
        packed |= ((long) (uniform & 0xF)) << 53;
        packed |= ((long) (look & 0x7F)) << 57;
        return packed;
    }

    public static CitizenAppearance unpack(long packed) {
        int[] f = new int[13];
        for (int i = 0; i < f.length; i++) {
            f[i] = (int) ((packed >>> (i * 4)) & 0xF);
        }
        return new CitizenAppearance(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10], f[11], f[12],
                ((packed >>> 52) & 1L) != 0L, (int) ((packed >>> 53) & 0xFL), (int) ((packed >>> 57) & 0x7FL));
    }

    /** A random hairstyle for a child or adult of this gender (never bald). */
    public static int randomHair(RandomSource random, Gender gender) {
        int[] styles = gender == Gender.FEMALE ? FEMALE_HAIR : MALE_HAIR;
        return styles[random.nextInt(styles.length)];
    }

    /** Bottoms that fit the gender (skirts only for girls and women). */
    public static int randomBottom(RandomSource random, Gender gender) {
        return gender == Gender.FEMALE ? random.nextInt(BOTTOMS) : MALE_BOTTOMS[random.nextInt(MALE_BOTTOMS.length)];
    }

    /** A random look that fits the gender and age group. */
    public static CitizenAppearance random(RandomSource random, Gender gender, AgeGroup age) {
        boolean female = gender == Gender.FEMALE;
        boolean slim = female ? random.nextFloat() < 0.85F : random.nextFloat() < 0.1F;

        int hair;
        if (!female && age != AgeGroup.CHILD && random.nextFloat() < (age == AgeGroup.ELDER ? 0.3F : 0.06F)) {
            hair = age == AgeGroup.ELDER && random.nextBoolean() ? 13 : 0; // receding or bald
        } else {
            int[] styles = female ? FEMALE_HAIR : MALE_HAIR;
            hair = styles[random.nextInt(styles.length)];
        }

        int hairColor;
        if (age == AgeGroup.ELDER && random.nextFloat() < 0.75F) {
            hairColor = random.nextBoolean() ? GREY : WHITE;
        } else if (age == AgeGroup.ADULT && random.nextFloat() < 0.04F) {
            hairColor = 10 + random.nextInt(2);
        } else {
            hairColor = random.nextInt(8);
        }

        int beard = 0;
        if (!female && age != AgeGroup.CHILD && random.nextFloat() < (age == AgeGroup.ELDER ? 0.55F : 0.45F)) {
            beard = 1 + random.nextInt(BEARDS);
        }

        int bottom = female ? random.nextInt(BOTTOMS) : MALE_BOTTOMS[random.nextInt(MALE_BOTTOMS.length)];

        int accessory = 0;
        float accessoryChance = age == AgeGroup.ELDER ? 0.6F : 0.45F;
        if (random.nextFloat() < accessoryChance) {
            accessory = age == AgeGroup.ELDER && random.nextFloat() < 0.5F ? GLASSES : 1 + random.nextInt(ACCESSORIES);
            if (accessory == EARRINGS && !female && random.nextFloat() < 0.7F) {
                accessory = 0;
            }
        }

        return new CitizenAppearance(random.nextInt(SKINS), random.nextInt(EYES), random.nextInt(BROWS),
                random.nextInt(MOUTHS), beard, hair, hairColor, random.nextInt(TOPS), random.nextInt(CLOTH_COLORS.length),
                bottom, random.nextInt(CLOTH_COLORS.length), random.nextInt(SHOES), accessory, slim, UNIFORM_NONE, LOOK_NONE);
    }
}
