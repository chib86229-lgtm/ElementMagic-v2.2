package com.example.elementmagic.domain;

import com.example.elementmagic.data.MagicElement;
import com.example.elementmagic.data.PlayerMagicState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class DomainManager {
    public enum SplitMode { FULL, TOP, BOTTOM, HALF_CONTEST }

    public static class DomainZone {
        public final UUID ownerId;
        public final MagicElement element;
        public final Vec3 center;
        public final double radius;
        public final long createdTick;
        public long expireTick;
        public SplitMode mode = SplitMode.FULL;
        public UUID contestOpponentId;
        public long contestEndTick = -1L;

        public DomainZone(UUID ownerId, MagicElement element, Vec3 center, double radius, long createdTick, long durationTicks) {
            this.ownerId = ownerId;
            this.element = element;
            this.center = center;
            this.radius = radius;
            this.createdTick = createdTick;
            this.expireTick = createdTick + durationTicks;
        }
    }

    private final List<DomainZone> activeZones = new ArrayList<>();

    public void openOrOverlap(ServerPlayer caster, MagicElement element, Vec3 center, double radius, long tick, long durationTicks) {
        activeZones.removeIf(z -> z.ownerId.equals(caster.getUUID()));
        DomainZone newZone = new DomainZone(caster.getUUID(), element, center, radius, tick, durationTicks);

        for (DomainZone existing : activeZones) {
            if (existing.center.distanceTo(center) > existing.radius + radius) continue;

            if (Math.abs(existing.createdTick - tick) <= 2L) {
                existing.mode = SplitMode.HALF_CONTEST;
                newZone.mode = SplitMode.HALF_CONTEST;
                existing.contestOpponentId = caster.getUUID();
                newZone.contestOpponentId = existing.ownerId;
                long endTick = tick + 100L;
                existing.contestEndTick = endTick;
                newZone.contestEndTick = endTick;
                caster.sendSystemMessage(Component.literal("§c[Vùng] Mở cùng lúc! Nửa vùng & tranh chấp trong 5 giây — ai thấp máu hơn mất vùng!"));
            } else {
                existing.mode = SplitMode.TOP;
                newZone.mode = SplitMode.BOTTOM;
                caster.sendSystemMessage(Component.literal("§b[Vùng] Vùng chồng nhau: người ấn trước ở TRÊN, người sau ở DƯỚI."));
            }
        }
        activeZones.add(newZone);
    }

    public void tick(long currentTick, ServerLevel level, Map<UUID, ServerPlayer> onlinePlayers, Map<UUID, PlayerMagicState> states) {
        Iterator<DomainZone> it = activeZones.iterator();
        while (it.hasNext()) {
            DomainZone zone = it.next();
            if (currentTick >= zone.expireTick) {
                it.remove();
                continue;
            }
            if (zone.mode == SplitMode.HALF_CONTEST && currentTick >= zone.contestEndTick) {
                ServerPlayer owner = onlinePlayers.get(zone.ownerId);
                ServerPlayer opp = onlinePlayers.get(zone.contestOpponentId);
                if (owner != null && opp != null && owner.getHealth() < opp.getHealth()) {
                    owner.sendSystemMessage(Component.literal("§c[Vùng] Bạn thấp máu hơn nên đã mất vùng!"));
                    it.remove();
                    continue;
                }
                zone.mode = SplitMode.FULL;
                zone.contestOpponentId = null;
            }
            if (currentTick % 20L == 0L) {
                applyDomainEffects(level, zone, onlinePlayers, states);
            }
        }
    }

    private void applyDomainEffects(ServerLevel level, DomainZone zone, Map<UUID, ServerPlayer> onlinePlayers, Map<UUID, PlayerMagicState> states) {
        AABB box = new AABB(
                zone.center.x - zone.radius, zone.center.y - 16, zone.center.z - zone.radius,
                zone.center.x + zone.radius, zone.center.y + 32, zone.center.z + zone.radius
        );
        ServerPlayer owner = onlinePlayers.get(zone.ownerId);

        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            boolean isOwner = e.getUUID().equals(zone.ownerId);
            switch (zone.element) {
                case ICE -> {
                    if (!isOwner) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                        e.setTicksFrozen(Math.min(200, e.getTicksFrozen() + 40));
                        e.hurt(level.damageSources().freeze(), 1.5f);
                    }
                }
                case FIRE -> {
                    if (!isOwner) {
                        e.igniteForSeconds(3);
                        e.hurt(level.damageSources().onFire(), 2.0f);
                    }
                }
                case WATER -> {
                    if (!isOwner) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
                        PlayerMagicState st = states.get(e.getUUID());
                        if (st != null) st.mana = Math.max(0, st.mana - 5.0);
                    }
                }
                case PLANT -> {
                    if (isOwner) {
                        e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0));
                    } else {
                        e.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0));
                    }
                }
                case EARTH -> {
                    if (isOwner) {
                        e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1));
                    } else if (level.random.nextFloat() < 0.35f) {
                        e.hurt(level.damageSources().fallingBlock(e), 2.5f);
                    }
                }
                case LIGHTNING -> {
                    if (!isOwner) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
                        if (owner != null && owner.getHealth() < owner.getMaxHealth() * 0.5f) {
                            e.hurt(level.damageSources().lightningBolt(), 4.0f);
                        }
                    }
                }
                default -> {}
            }
        }
        var pType = switch (zone.element) {
            case ICE -> ParticleTypes.SNOWFLAKE;
            case FIRE -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.RAIN;
            case PLANT -> ParticleTypes.CHERRY_LEAVES;
            case EARTH -> ParticleTypes.CAMPFIRE_COSY_SMOKE;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            default -> ParticleTypes.CLOUD;
        };
        level.sendParticles(pType, zone.center.x, zone.center.y + 3, zone.center.z, 20, Math.min(20, zone.radius * 0.4), 2.0, Math.min(20, zone.radius * 0.4), 0.03);
    }

    public Optional<DomainZone> findOwnerDomain(UUID playerId) {
        return activeZones.stream().filter(z -> z.ownerId.equals(playerId)).findFirst();
    }
}
