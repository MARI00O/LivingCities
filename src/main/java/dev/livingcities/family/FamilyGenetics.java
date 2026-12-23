package dev.livingcities.family;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenAppearance;
import dev.livingcities.citizen.Gender;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * How a baby looks: a blend of the spouse (a citizen with a known look) and the player, whose skin tone and hair colour
 * the client samples from the player's own skin when the family screen opens. Without a sample the player's side is
 * a random natural tone near the spouse's.
 */
public final class FamilyGenetics {
    /** Natural hair colours (no grey, white or dyed colours) in {@link CitizenAppearance#HAIR_COLORS}. */
    private static final int NATURAL_HAIR = 8;

    private FamilyGenetics() {
    }

    /** The look of a newborn of the given gender. {@code playerSkin}/{@code playerHair} are palette indices or -1. */
    public static CitizenAppearance blend(RandomSource random, Gender gender, CitizenAppearance spouse, int playerSkin, int playerHair) {
        CitizenAppearance base = CitizenAppearance.random(random, gender, AgeGroup.CHILD);
        int other = playerSkin >= 0 ? playerSkin : Mth.clamp(spouse.skin() + random.nextInt(3) - 1, 0, CitizenAppearance.SKINS - 1);
        int low = Math.min(spouse.skin(), other);
        int high = Math.max(spouse.skin(), other);
        // Somewhere between the two parents, usually close to the middle.
        int skin = (low + high + random.nextInt(2)) / 2;
        if (high - low >= 2 && random.nextInt(4) == 0) {
            skin = low + random.nextInt(high - low + 1);
        }
        int spouseHair = natural(spouse.hairColor(), random);
        int playerSide = playerHair >= 0 ? natural(playerHair, random) : natural(random.nextInt(NATURAL_HAIR), random);
        int hairColor = random.nextBoolean() ? spouseHair : playerSide;
        if (random.nextInt(5) == 0) {
            // A shade in between.
            hairColor = Mth.clamp((spouseHair + playerSide) / 2, 0, NATURAL_HAIR - 1);
        }
        int eyes = random.nextInt(3) < 2 ? spouse.eyes() : base.eyes();
        int brows = random.nextBoolean() ? spouse.brows() : base.brows();
        int mouth = random.nextBoolean() ? spouse.mouth() : base.mouth();
        int hair = CitizenAppearance.randomHair(random, gender);
        return new CitizenAppearance(skin, eyes, brows, mouth, 0, hair, hairColor, base.top(), base.topColor(),
                CitizenAppearance.randomBottom(random, gender), base.bottomColor(), base.shoes(), 0,
                gender == Gender.FEMALE, CitizenAppearance.UNIFORM_NONE, CitizenAppearance.LOOK_NONE);
    }

    /** A random child look for an adoption candidate. */
    public static CitizenAppearance randomChild(RandomSource random, Gender gender) {
        CitizenAppearance look = CitizenAppearance.random(random, gender, AgeGroup.CHILD);
        return new CitizenAppearance(look.skin(), look.eyes(), look.brows(), look.mouth(), 0, look.hair(),
                natural(look.hairColor(), random), look.top(), look.topColor(), look.bottom(), look.bottomColor(),
                look.shoes(), look.accessory(), look.slim(), CitizenAppearance.UNIFORM_NONE, CitizenAppearance.LOOK_NONE);
    }

    /** The nearest skin tone of the palette to an RGB colour sampled from a player skin, or -1 for none. */
    public static int nearestSkin(int rgb) {
        return rgb < 0 ? -1 : nearest(rgb, CitizenAppearance.SKIN_TONES, CitizenAppearance.SKIN_TONES.length);
    }

    /** The nearest natural hair colour of the palette to an RGB colour, or -1 for none. */
    public static int nearestHair(int rgb) {
        return rgb < 0 ? -1 : nearest(rgb, CitizenAppearance.HAIR_COLORS, NATURAL_HAIR);
    }

    private static int natural(int hairColor, RandomSource random) {
        return hairColor >= 0 && hairColor < NATURAL_HAIR ? hairColor : random.nextInt(NATURAL_HAIR);
    }

    private static int nearest(int rgb, int[] palette, int count) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int best = 0;
        long bestDistance = Long.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            int pr = (palette[i] >> 16) & 0xFF;
            int pg = (palette[i] >> 8) & 0xFF;
            int pb = palette[i] & 0xFF;
            long distance = 2L * (r - pr) * (r - pr) + 4L * (g - pg) * (g - pg) + 3L * (b - pb) * (b - pb);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }
}
