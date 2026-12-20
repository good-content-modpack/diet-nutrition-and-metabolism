package com.bettercontent.bettersurvivalphysiology.nutrition;

/** Only Group entries participate in Diet, meal comparisons and completeness. */
public record NutritionSnapshot(float proteins, float fruits, float grains, float vegetables, float dairy,
                                float sugar, float spice, float alcohol) {
    public NutritionSnapshot(float proteins, float fruits, float grains, float vegetables, float dairy) {
        this(proteins, fruits, grains, vegetables, dairy, 0, 0, 0);
    }
    public static final NutritionSnapshot EMPTY = new NutritionSnapshot(0, 0, 0, 0, 0);

    public float actual(Group group) {
        return switch (group) {
            case PROTEINS -> proteins;
            case FRUITS -> fruits;
            case GRAINS -> grains;
            case VEGETABLES -> vegetables;
            case DAIRY -> dairy;
        };
    }

    public enum Group {
        PROTEINS("proteins"), FRUITS("fruits"), GRAINS("grains"), VEGETABLES("vegetables"), DAIRY("dairy");
        public final String id;
        Group(String id) { this.id = id; }
    }
}
