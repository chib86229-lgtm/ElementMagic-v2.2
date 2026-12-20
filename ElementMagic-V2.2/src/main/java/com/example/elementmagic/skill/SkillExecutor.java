package com.example.elementmagic.skill;

import com.example.elementmagic.data.MagicElement;
import com.example.elementmagic.data.PlayerMagicState;
import com.example.elementmagic.domain.DomainManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SkillExecutor {

    public static void cast(ServerPlayer p, PlayerMagicState state, int skill, DomainManager domains, long tick) {
        if (state.element == MagicElement.NONE) {
            p.sendSystemMessage(Component.literal("§7Bạn thuộc hệ Vô Ma Pháp."));
            return;
        }
        if (skill < 1 || skill > state.element.skillCount) {
            p.sendSystemMessage(Component.literal("§cHệ " + state.element.displayName + " chỉ có chiêu 1–" + state.element.skillCount));
            return;
        }
        double cost = 10.0 * skill * (1.0 + (state.magicLevel - 1) * 0.15);
        if (!state.consumeMana(cost)) {
            p.sendSystemMessage(Component.literal("§cKhông đủ mana! Cần " + (int) cost));
            return;
        }
        switch (state.element) {
            case ICE -> castIce(p, state, skill, domains, tick);
            case FIRE -> castFire(p, state, skill, domains, tick);
            case WATER -> castWater(p, state, skill, domains, tick);
            case PLANT -> castPlant(p, state, skill, domains, tick);
            case EARTH -> castEarth(p, state, skill, domains, tick);
            case LIGHTNING -> castLightning(p, state, skill, domains, tick);
            default -> {}
        }
    }

    private static void castIce(ServerPlayer p, PlayerMagicState s, int skill, DomainManager d, long tick) {
        ServerLevel lv = p.serverLevel();
        int lvl = s.magicLevel;
        switch (skill) {
            case 1 -> {
                Snowball proj = new Snowball(lv, p);
                proj.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.8f + lvl * 0.1f, 1.0f);
                lv.addFreshEntity(proj);
                p.sendSystemMessage(Component.literal("§b[Băng 1] Mảnh băng cường hóa!"));
            }
            case 2 -> {
                for (int i = 0; i < 3 + Math.min(5, lvl); i++) {
                    Snowball proj = new Snowball(lv, p);
                    proj.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.6f, 6.0f);
                    lv.addFreshEntity(proj);
                }
                p.sendSystemMessage(Component.literal("§b[Băng 2] Mưa mảnh băng liên thanh!"));
            }
            case 3 -> {
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6 + lvl), e -> e != p)
                  .forEach(e -> { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2)); e.setTicksFrozen(180); });
                p.sendSystemMessage(Component.literal("§b[Băng 3] Hơi lạnh làm chậm xung quanh!"));
            }
            case 4 -> d.openOrOverlap(p, MagicElement.ICE, p.position(), 18 + lvl, tick, 400L);
            case 5 -> {
                if (d.findOwnerDomain(p.getUUID()).isEmpty()) {
                    p.sendSystemMessage(Component.literal("§cChiêu 5 Băng chỉ dùng trong vùng của bản thân!"));
                    return;
                }
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12 + lvl), e -> e != p)
                  .forEach(e -> { e.setTicksFrozen(240); e.push(0, 1.4, 0); e.hurtMarked = true; e.hurt(lv.damageSources().freeze(), 10 + lvl * 2); });
                p.sendSystemMessage(Component.literal("§b[Băng 5] Băng chồi lên — đóng băng và hất tung!"));
            }
        }
    }

    private static void castFire(ServerPlayer p, PlayerMagicState s, int skill, DomainManager d, long tick) {
        ServerLevel lv = p.serverLevel();
        int lvl = s.magicLevel;
        switch (skill) {
            case 1 -> {
                Vec3 look = p.getLookAngle();
                SmallFireball fb = new SmallFireball(lv, p, look);
                fb.setPos(p.getX() + look.x, p.getEyeY(), p.getZ() + look.z);
                lv.addFreshEntity(fb);
                p.sendSystemMessage(Component.literal("§6[Lửa 1] Quả cầu lửa cường hóa!"));
            }
            case 2 -> {
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5 + lvl), e -> e != p)
                  .forEach(e -> { e.igniteForSeconds(5); e.hurt(lv.damageSources().onFire(), 6 + lvl * 2); });
                lv.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 50, 2.5, 2, 2.5, 0.08);
                p.sendSystemMessage(Component.literal("§6[Lửa 2] Lốc xoáy lửa!"));
            }
            case 3 -> {
                float ratio = p.getHealth() / p.getMaxHealth();
                float dmg = ratio <= 0.05f ? 5000f : Math.min(5000f, 120f / Math.max(0.02f, ratio));
                p.push(0, 1.5, 0); p.hurtMarked = true;
                lv.explode(p, p.getX(), p.getY() + 1, p.getZ(), 4 + lvl * 0.5f, false, Level.ExplosionInteraction.NONE);
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), e -> e != p)
                  .forEach(e -> e.hurt(lv.damageSources().explosion(p, p), dmg));
                p.sendSystemMessage(Component.literal("§c[Lửa 3] Bom lửa tự bộc phá! Sát thương: " + (int) dmg));
            }
            case 4 -> d.openOrOverlap(p, MagicElement.FIRE, p.position(), 200.0, tick, 400L);
            case 5 -> {
                if (p.getHealth() >= p.getMaxHealth() * 0.5f || d.findOwnerDomain(p.getUUID()).isEmpty()) {
                    p.sendSystemMessage(Component.literal("§cChiêu 5 Lửa chỉ kích hoạt khi máu < 50% và đang mở vùng!"));
                    return;
                }
                lv.explode(p, p.getX(), p.getY(), p.getZ(), 14f, false, Level.ExplosionInteraction.NONE);
                p.sendSystemMessage(Component.literal("§4[Lửa 5] MẶT TRỜI RƠI XUỐNG!"));
            }
        }
    }

    private static void castWater(ServerPlayer p, PlayerMagicState s, int skill, DomainManager d, long tick) {
        ServerLevel lv = p.serverLevel();
        int lvl = s.magicLevel;
        switch (skill) {
            case 1 -> {
                Snowball jet = new Snowball(lv, p);
                jet.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 2.8f, 0.5f);
                lv.addFreshEntity(jet);
                p.sendSystemMessage(Component.literal("§9[Nước 1] Tia nước áp lực cao!"));
            }
            case 2 -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1));
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4), e -> e != p)
                  .forEach(e -> { e.push(0, 1.1, 0); e.hurtMarked = true; });
                p.sendSystemMessage(Component.literal("§9[Nước 2] Bong bóng bảo vệ!"));
            }
            case 3 -> {
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(7), e -> e != p)
                  .forEach(e -> e.hurt(lv.damageSources().magic(), 8 + lvl * 2));
                p.sendSystemMessage(Component.literal("§9[Nước 3] Lưỡi đao nước chém tới!"));
            }
            case 4 -> d.openOrOverlap(p, MagicElement.WATER, p.position(), 22 + lvl, tick, 400L);
            case 5 -> {
                if (d.findOwnerDomain(p.getUUID()).isEmpty()) {
                    p.sendSystemMessage(Component.literal("§cChiêu 5 Nước chỉ dùng trong vùng!"));
                    return;
                }
                Vec3 dir = p.getLookAngle().normalize().scale(2.0);
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(18), e -> e != p)
                  .forEach(e -> { e.push(dir.x, 0.6, dir.z); e.hurtMarked = true; e.hurt(lv.damageSources().drown(), 16 + lvl * 3); });
                p.sendSystemMessage(Component.literal("§9[Nước 5] SÓNG THẦN càn quét!"));
            }
        }
    }

    private static void castPlant(ServerPlayer p, PlayerMagicState s, int skill, DomainManager d, long tick) {
        ServerLevel lv = p.serverLevel();
        int lvl = s.magicLevel;
        switch (skill) {
            case 1 -> {
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), e -> e != p)
                  .forEach(e -> e.hurt(lv.damageSources().magic(), 7 + lvl * 2));
                p.sendSystemMessage(Component.literal("§a[Cây 1] Mũi khoan cây bắn thẳng!"));
            }
            case 2 -> {
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1));
                p.sendSystemMessage(Component.literal("§a[Cây 2] Lá chắn gỗ và hoa hồi máu!"));
            }
            case 3 -> {
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), e -> e != p)
                  .forEach(e -> { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 5)); e.hurt(lv.damageSources().inWall(), 5 + lvl); });
                p.sendSystemMessage(Component.literal("§a[Cây 3] Vùng cây trói chặt gây ngạt!"));
            }
            case 4 -> d.openOrOverlap(p, MagicElement.PLANT, p.position(), 20 + lvl, tick, 400L);
            case 5 -> {
                float heal = Math.min(20f, 4f + (float) (s.mana * 0.05));
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(14), e -> e != p)
                  .forEach(e -> e.hurt(lv.damageSources().magic(), 10 + lvl * 2));
                p.heal(heal);
                p.sendSystemMessage(Component.literal("§a[Cây 5] Cây Cổ Thụ hút máu kẻ địch!"));
            }
        }
    }

    private static void castEarth(ServerPlayer p, PlayerMagicState s, int skill, DomainManager d, long tick) {
        ServerLevel lv = p.serverLevel();
        int lvl = s.magicLevel;
        switch (skill) {
            case 1 -> {
                Snowball rock = new Snowball(lv, p);
                rock.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.8f, 1.5f);
                lv.addFreshEntity(rock);
                p.sendSystemMessage(Component.literal("§e[Đất 1] Ném tảng đất!"));
            }
            case 2 -> {
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8 + lvl), e -> e != p)
                  .forEach(e -> { e.push(0, 1.2, 0); e.hurtMarked = true; e.hurt(lv.damageSources().fallingBlock(e), 8 + lvl * 2); });
                p.sendSystemMessage(Component.literal("§e[Đất 2] Động đất hất tung!"));
            }
            case 3 -> {
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(7), e -> e != p)
                  .forEach(e -> e.hurt(lv.damageSources().inWall(), 10 + lvl * 2));
                p.sendSystemMessage(Component.literal("§e[Đất 3] Ép đất gây ngạt!"));
            }
            case 4 -> d.openOrOverlap(p, MagicElement.EARTH, p.position(), 18 + lvl, tick, 400L);
            case 5 -> {
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), e -> e != p)
                  .forEach(e -> e.hurt(lv.damageSources().fallingBlock(e), 25 + lvl * 4));
                lv.explode(p, p.getX() + p.getLookAngle().x * 5, p.getY(), p.getZ() + p.getLookAngle().z * 5, 5f, false, Level.ExplosionInteraction.NONE);
                p.sendSystemMessage(Component.literal("§e[Đất 5] Cột đá từ trời rơi xuống!"));
            }
        }
    }

    private static void castLightning(ServerPlayer p, PlayerMagicState s, int skill, DomainManager d, long tick) {
        ServerLevel lv = p.serverLevel();
        int lvl = s.magicLevel;
        switch (skill) {
            case 1 -> {
                Vec3 t = p.position().add(p.getLookAngle().scale(10));
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(lv);
                if (bolt != null) { bolt.moveTo(t); lv.addFreshEntity(bolt); }
                p.sendSystemMessage(Component.literal("§e[Lôi 1] Giáo lôi giáng xuống!"));
            }
            case 2 -> {
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), e -> e != p)
                  .forEach(e -> { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4)); e.hurt(lv.damageSources().lightningBolt(), 7 + lvl * 2); });
                p.sendSystemMessage(Component.literal("§e[Lôi 2] Tia sét giật tê liệt!"));
            }
            case 3 -> {
                p.push(0, 1.4, 0); p.hurtMarked = true;
                for (int i = 0; i < 5; i++) {
                    Snowball orb = new Snowball(lv, p);
                    orb.shootFromRotation(p, p.getXRot(), p.getYRot() + (i - 2) * 12, 0, 2.2f, 1.0f);
                    lv.addFreshEntity(orb);
                }
                p.sendSystemMessage(Component.literal("§e[Lôi 3] 5 quả cầu lôi!"));
            }
            case 4 -> d.openOrOverlap(p, MagicElement.LIGHTNING, p.position(), 18 + lvl, tick, 400L);
            case 5 -> {
                if (p.getHealth() >= p.getMaxHealth() * 0.5f) {
                    p.sendSystemMessage(Component.literal("§cChiêu 5 Lôi chỉ kích hoạt khi máu < 50%!"));
                    return;
                }
                lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), e -> e != p)
                  .forEach(e -> {
                      LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(lv);
                      if (bolt != null) { bolt.moveTo(e.position()); lv.addFreshEntity(bolt); }
                  });
                p.sendSystemMessage(Component.literal("§6[Lôi 5] Sấm sét đánh liên tục!"));
            }
            case 6 -> {
                Vec3 dest = p.position().add(p.getLookAngle().scale(8));
                lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 25, 0.5, 1, 0.5, 0.1);
                p.teleportTo(dest.x, dest.y, dest.z);
                p.sendSystemMessage(Component.literal("§b[Lôi 6] Dịch chuyển để lại tàn ảnh điện!"));
            }
        }
    }
}
