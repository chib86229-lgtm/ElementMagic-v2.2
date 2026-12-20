package com.example.elementmagic.entity;

import com.example.elementmagic.item.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class MobSpawnerHelper {
    public static void spawnMob(ServerLevel level, Vec3 pos, String type) {
        switch (type.toLowerCase()) {
            case "goblin" -> {
                Zombie g = EntityType.ZOMBIE.create(level);
                if (g != null) {
                    g.moveTo(pos);
                    g.setCustomName(Component.literal("§aGoblin Lv.5"));
                    g.setCustomNameVisible(true);
                    g.getAttribute(Attributes.MAX_HEALTH).setBaseValue(50.0);
                    g.setHealth(50.0f);
                    level.addFreshEntity(g);
                }
            }
            case "slime" -> {
                Slime s = EntityType.SLIME.create(level);
                if (s != null) {
                    s.moveTo(pos);
                    s.setCustomName(Component.literal("§bSlime Lv.1"));
                    s.setCustomNameVisible(true);
                    s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0);
                    s.setHealth(20.0f);
                    level.addFreshEntity(s);
                }
            }
            case "wolf" -> {
                Wolf w = EntityType.WOLF.create(level);
                if (w != null) {
                    w.moveTo(pos);
                    w.setCustomName(Component.literal("§eSói Lôi Lv.10"));
                    w.setCustomNameVisible(true);
                    level.addFreshEntity(w);
                }
            }
            case "orc" -> {
                Zombie o = EntityType.ZOMBIE.create(level);
                if (o != null) {
                    o.moveTo(pos);
                    o.setCustomName(Component.literal("§6Orc Lv.25"));
                    o.setCustomNameVisible(true);
                    o.getAttribute(Attributes.MAX_HEALTH).setBaseValue(120.0);
                    o.setHealth(120.0f);
                    level.addFreshEntity(o);
                }
            }
            case "boss" -> {
                Wolf b = EntityType.WOLF.create(level);
                if (b != null) {
                    b.moveTo(pos);
                    b.setCustomName(Component.literal("§d[BOSS] Sói Vương Ma Pháp Lôi Lv.20"));
                    b.setCustomNameVisible(true);
                    b.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0);
                    b.setHealth(300.0f);
                    b.setItemInHand(b.getUsedItemHand(), new ItemStack(ModItems.WOLF_KING_FANG));
                    level.addFreshEntity(b);
                }
            }
        }
    }
}
