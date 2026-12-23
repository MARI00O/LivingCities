package dev.livingcities.citizen;

/** Pairs for /lc citizen preview 1–16 and the offline viewer. No saved citizens are involved. */
public final class OutfitSamples {
    private OutfitSamples() {}

    public record Sample(Gender gender, AgeGroup group, CitizenAppearance appearance) {}
    // gender, life stage, skin, eyes, brows, mouth, beard, hair, colour, top, dye, lower, dye, shoes, extra
    private static final int[][] SAMPLES = {
        {0,1,6,3,2,3,3,4,0,3,2,5,15,1,10}, {1,1,2,2,1,5,0,6,1,8,7,3,14,1,5},
        {0,1,2,0,3,9,0,10,2,2,9,7,2,0,0}, {1,1,8,7,0,5,0,11,0,4,4,9,1,3,7},
        {0,1,4,5,7,0,8,3,1,7,2,1,1,5,1}, {1,1,1,9,3,3,0,7,4,2,5,4,3,8,3},
        {0,1,3,4,6,1,0,9,6,0,5,0,2,0,2}, {1,1,5,6,1,3,0,8,2,11,5,0,2,7,7},
        {0,0,5,0,4,7,0,2,2,3,5,5,3,3,8}, {1,0,1,2,8,7,0,8,3,1,11,2,2,3,5},
        {0,2,4,1,2,1,9,13,9,8,14,4,7,5,4}, {1,2,2,8,6,4,0,6,8,2,5,3,1,4,1},
        {0,1,7,5,0,3,1,2,0,16,2,1,0,1,0}, {1,1,3,7,2,5,0,6,2,16,2,0,0,2,4},
        {0,1,9,4,5,1,6,4,0,9,10,1,1,2,0}, {1,1,3,0,9,8,0,5,3,6,12,0,2,9,5},
        {0,1,0,8,8,1,0,2,3,5,6,0,2,4,6}, {1,1,4,3,6,1,0,7,1,3,3,2,5,3,0},
        {0,1,3,0,1,2,2,4,0,12,4,7,2,6,0}, {1,1,6,6,9,2,0,11,0,14,13,6,2,4,7},
        {0,1,1,1,3,7,0,12,10,10,3,5,1,9,3}, {1,1,2,0,1,1,0,5,11,5,0,6,11,6,2},
        {0,1,5,7,0,1,5,0,1,15,0,9,6,2,4}, {1,1,0,9,2,5,0,9,0,13,15,8,0,4,6},
        {0,0,2,2,1,3,0,1,6,2,10,1,3,0,9}, {1,0,7,3,1,5,0,7,0,6,12,4,1,8,8},
        {0,2,8,5,0,9,7,2,8,7,3,1,1,5,1}, {1,2,5,0,4,1,0,5,9,8,11,6,2,9,7},
        {0,1,2,9,5,2,0,14,1,1,11,0,3,7,9}, {1,1,3,8,2,5,0,6,5,0,13,9,1,6,10},
        {0,1,6,4,1,3,10,12,2,4,4,5,7,1,0}, {1,1,1,5,3,6,0,14,1,7,1,8,3,5,1}
    };
    public static final int PAIRS = SAMPLES.length / 2;

    public static Sample get(int index) {
        int[] v = SAMPLES[index];
        int top = v[9], dye = v[10];
        boolean uniform = top == 16;
        if (v[1] == 1 && !uniform) {
            while (((dye + v[12]) % 3 == 0) != (top >= 12)) dye = (dye + 1) % 16;
        }
        var a = new CitizenAppearance(v[2], v[3], v[4], v[5], v[6], v[7], v[8], top % 12, dye,
                v[11], v[12], v[13], v[14], v[0] == 1, uniform ? CitizenAppearance.UNIFORM_POLICE : 0, 0);
        return new Sample(Gender.values()[v[0]], AgeGroup.values()[v[1]], a);
    }
}
