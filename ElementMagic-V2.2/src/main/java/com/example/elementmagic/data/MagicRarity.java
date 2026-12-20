package com.example.elementmagic.data;

import java.util.Random;

public enum MagicRarity {
    COMMON("Phổ Thông", 60.0, 1),
    RARE("Hiếm", 40.0, 2),
    EPIC("Sử Thi", 10.0, 3),
    MYTHIC("Huyền Thoại", 2.0, 4),
    CHAMPION("Vô Địch", 0.1, 5);

    public final String displayName;
    public final double weight;
    public final int tierLevel;

    MagicRarity(String displayName, double weight, int tierLevel) {
        this.displayName = displayName;
        this.weight = weight;
        this.tierLevel = tierLevel;
    }

    public static MagicRarity rollRarity(Random random) {
        double total = 0.0;
        for (MagicRarity r : values()) total += r.weight;
        double pick = random.nextDouble() * total;
        for (MagicRarity r : values()) {
            pick -= r.weight;
            if (pick <= 0.0) return r;
        }
        return COMMON;
    }

    public static MagicElement rollInitialElement(Random random) {
        if (random.nextDouble() < 0.20) return MagicElement.NONE;
        MagicElement[] pool = {
            MagicElement.EARTH, MagicElement.FIRE, MagicElement.ICE,
            MagicElement.WATER, MagicElement.PLANT, MagicElement.LIGHTNING
        };
        return pool[random.nextInt(pool.length)];
    }
}
