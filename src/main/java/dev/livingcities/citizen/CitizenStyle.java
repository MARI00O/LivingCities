package dev.livingcities.citizen;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure selection shared by residents, temporary pedestrians and phone portraits.
 * Nothing extra is rolled on load. The work uniform only replaces garments and incompatible accessories.
 */
public record CitizenStyle(List<Piece> pieces, boolean skirt, boolean slim) {
    public record Piece(String key, int dye) {}
    private static final int[] ALTERNATE = {0, 9, 15, 10, 16, 20, 17, 18, 19, 21, 3, 22, 14, 13, 12};
    private static final int[] SMART = {12, 13, 14, 15};
    private static final int[] JUNIOR = {2, 1, 0, 3, 10, 5, 6, 12, 8, 9, 14, 15};
    private static final int[] CLASSIC = {0, 1, 13, 3, 4, 5, 6, 7, 8, 9, 10, 15};

    public static int profile(Gender gender, AgeGroup group) {
        return group.ordinal() * 2 + (gender == Gender.FEMALE ? 1 : 0);
    }

    public static CitizenStyle select(CitizenAppearance a, int profile) {
        boolean child = profile < 2;
        boolean elder = profile >= 4;
        boolean uniform = a.uniform() == CitizenAppearance.UNIFORM_POLICE;
        boolean slim = a.slimArms();
        int fit = slim ? 1 : 0;
        int look = a.look();
        // Keep the 96 original complete-look IDs meaningful, without dropping inherited facial traits.
        int hair = ((a.eyes() + a.brows() + a.mouth() + look) & 1) == 0 ? a.hair() : ALTERNATE[a.hair()];
        int top = (a.top() + look % 12) % 12;
        if (child) top = JUNIOR[top];
        else if (elder) top = CLASSIC[top];
        else if ((a.topColor() + a.bottomColor() + look) % 3 == 0) top = SMART[top % SMART.length];
        int lower = a.bottom();
        int shoe = a.shoes();
        int accessory = a.accessory();
        int coat = (a.topColor() + look / 12) % 16;
        int pants = a.bottomColor();
        if (uniform) {
            top = 16;
            lower = shoe = 10;
            coat = pants = 0;
        }
        // Keep the original slim/wide choice. All garments are tailored for both.
        var parts = new ArrayList<Piece>(15);
        parts.add(new Piece("face" + profile, a.skin()));
        parts.add(new Piece("hands" + fit, a.skin()));
        parts.add(new Piece("eye" + a.eyes(), (a.eyes() * 3 + a.brows()) % 8));
        parts.add(new Piece("brow" + a.brows(), a.hairColor()));
        parts.add(new Piece("mouth" + a.mouth(), a.skin()));
        if (hair != 0) parts.add(new Piece("hair" + hair, a.hairColor()));
        if (!child && a.beard() > 0) parts.add(new Piece("beard" + a.beard(), a.hairColor()));
        parts.add(new Piece("top" + top + "_" + fit, coat));
        parts.add(new Piece("lower" + lower, pants));
        parts.add(new Piece("shoe" + shoe, 0));

        boolean tall = hair == 7 || hair == 8 || hair == 11 || hair == 19 || hair == 10;
        boolean longHair = hair == 5 || hair == 20 || hair == 22 || hair == 18;
        if (uniform) {
            if (!tall) parts.add(new Piece("extra11", 0));
            if (accessory != 1 && accessory != 4 && accessory != 7) accessory = 0;
        } else {
            if (accessory == 2 && (tall || hair == 15 || hair == 4 || hair == 16)) accessory = 4;
            if (accessory == 5 && (hair == 0 || hair == 13)) accessory = 7;
            if (accessory == 9 && tall) accessory = 1;
            if (accessory == 8 && (longHair || hair == 7 || top == 0 || top == 2 || top == 6)) accessory = 3;
            if ((accessory == 3 || accessory == 10) && top == 11) accessory = 7;
        }
        if (accessory != 0) {
            int dye = accessory == 6 || accessory == 8 || accessory == 9 ? (a.bottomColor() + a.shoes()) % 8 : 0;
            parts.add(new Piece("extra" + accessory, dye));
        }
        return new CitizenStyle(List.copyOf(parts), lower == 2 || lower == 3 || lower == 6, slim);
    }
}
