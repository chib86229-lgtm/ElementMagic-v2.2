package com.example.elementmagic;

import com.example.elementmagic.data.MagicElement;
import com.example.elementmagic.data.MagicRarity;
import com.example.elementmagic.data.PlayerMagicState;
import com.example.elementmagic.domain.DomainManager;
import com.example.elementmagic.entity.MobSpawnerHelper;
import com.example.elementmagic.item.ModItems;
import com.example.elementmagic.network.CastSkillPayload;
import com.example.elementmagic.skill.SkillExecutor;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.*;

public class ElementMagicMod implements ModInitializer {
    public static final String MOD_ID = "elementmagic";
    public static final Map<UUID, PlayerMagicState> PLAYER_STATES = new HashMap<>();
    private final DomainManager domainManager = new DomainManager();
    private final Random random = new Random();
    private long serverTick = 0L;

    @Override
    public void onInitialize() {
        ModItems.register();

        PayloadTypeRegistry.playC2S().register(CastSkillPayload.TYPE, CastSkillPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CastSkillPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer p = context.player();
                PlayerMagicState s = PLAYER_STATES.get(p.getUUID());
                if (s != null) {
                    SkillExecutor.cast(p, s, payload.skill(), domainManager, serverTick);
                }
            });
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            PLAYER_STATES.computeIfAbsent(player.getUUID(), id -> {
                MagicElement el = MagicRarity.rollInitialElement(random);
                MagicRarity rarity = MagicRarity.rollRarity(random);
                player.sendSystemMessage(Component.literal(
                    "§e[ElementMagic V2] Hệ: §b" + el.displayName + " §e| Độ hiếm: §d" + rarity.displayName
                ));
                return new PlayerMagicState(el, rarity);
            });
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            serverTick++;
            Map<UUID, ServerPlayer> online = new HashMap<>();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                online.put(p.getUUID(), p);
                PlayerMagicState s = PLAYER_STATES.get(p.getUUID());
                if (s != null) {
                    s.syncLevelFromXp(p);
                    if (serverTick % 20L == 0L) s.regenMana(5.0);
                    if (s.element == MagicElement.FIRE) {
                        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
                    }
                }
            }
            if (server.overworld() != null) {
                domainManager.tick(serverTick, server.overworld(), online, PLAYER_STATES);
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, reg, env) -> {
            dispatcher.register(Commands.literal("magic")
                .then(Commands.literal("info").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    PlayerMagicState s = PLAYER_STATES.get(p.getUUID());
                    if (s == null) return 0;
                    p.sendSystemMessage(Component.literal(
                        "§eHệ: §b" + s.element.displayName +
                        " §e| Độ hiếm: §d" + s.rarity.displayName +
                        " §e| LV: §a" + s.magicLevel +
                        " §e| Mana: §9" + (int) s.mana + "/" + (int) s.maxMana
                    ));
                    return 1;
                }))
                .then(Commands.literal("cast")
                    .then(Commands.argument("skill", IntegerArgumentType.integer(1, 6))
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            PlayerMagicState s = PLAYER_STATES.get(p.getUUID());
                            if (s != null) SkillExecutor.cast(p, s, IntegerArgumentType.getInteger(ctx, "skill"), domainManager, serverTick);
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("spawn")
                    .then(Commands.argument("type", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String t = StringArgumentType.getString(ctx, "type");
                            MobSpawnerHelper.spawnMob(p.serverLevel(), p.position().add(2, 0, 2), t);
                            p.sendSystemMessage(Component.literal("§aĐã triệu hồi: " + t));
                            return 1;
                        })
                    )
                )
            );
        });
    }
}
