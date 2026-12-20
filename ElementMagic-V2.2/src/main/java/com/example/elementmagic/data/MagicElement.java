package com.example.elementmagic.data;

public enum MagicElement {
    NONE("Vô Ma Pháp", MagicRarity.COMMON, 0),
    EARTH("Đất", MagicRarity.COMMON, 5),
    FIRE("Lửa", MagicRarity.RARE, 5),
    ICE("Băng", MagicRarity.EPIC, 5),
    WATER("Nước", MagicRarity.EPIC, 5),
    PLANT("Cây", MagicRarity.EPIC, 5),
    LIGHTNING("Lôi", MagicRarity.MYTHIC, 6);

    public final String displayName;
    public final MagicRarity defaultRarity;
    public final int skillCount;

    MagicElement(String displayName, MagicRarity defaultRarity, int skillCount) {
        this.displayName = displayName;
        this.defaultRarity = defaultRarity;
        this.skillCount = skillCount;
    }

    public float getDamageMultiplierAgainst(MagicElement target) {
        if (this == NONE || target == NONE) return 1.0f;
        return switch (this) {
            case ICE -> (target == WATER || target == PLANT) ? 1.5f : (target == FIRE ? 0.5f : 1.0f);
            case FIRE -> (target == PLANT || target == ICE) ? 1.5f : (target == WATER || target == EARTH ? 0.5f : 1.0f);
            case WATER -> (target == FIRE) ? 1.5f : (target == ICE || target == PLANT ? 0.5f : 1.0f);
            case PLANT -> (target == WATER) ? 1.5f : (target == FIRE ? 0.5f : 1.0f);
            case EARTH -> (target == FIRE || target == LIGHTNING) ? 1.5f : (target == WATER || target == PLANT ? 0.5f : 1.0f);
            case LIGHTNING -> (target == WATER || target == PLANT) ? 1.5f : (target == EARTH ? 0.5f : 1.0f);
            default -> 1.0f;
        };
    }
}
