package com.example.elementmagic.item;

import com.example.elementmagic.ElementMagicMod;
import com.example.elementmagic.data.PlayerMagicState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ModItems {
    public static Item MANA_COMMON, MANA_RARE, MANA_EPIC, MANA_MYTHIC, MANA_CHAMPION, WOLF_KING_FANG;

    public static void register() {
        MANA_COMMON = registerMana("mana_potion_common", 5.0);
        MANA_RARE = registerMana("mana_potion_rare", 20.0);
        MANA_EPIC = registerMana("mana_potion_epic", 40.0);
        MANA_MYTHIC = registerMana("mana_potion_mythic", 70.0);
        MANA_CHAMPION = registerMana("mana_potion_champion", 90.0);
        WOLF_KING_FANG = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath(ElementMagicMod.MOD_ID, "wolf_king_fang"),
            new Item(new Item.Properties())
        );
    }

    private static Item registerMana(String name, double percent) {
        return Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath(ElementMagicMod.MOD_ID, name),
            new Item(new Item.Properties().stacksTo(16)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!level.isClientSide && player instanceof ServerPlayer sp) {
                        PlayerMagicState st = ElementMagicMod.PLAYER_STATES.get(sp.getUUID());
                        if (st != null) {
                            st.restoreManaPercent(percent);
                            sp.sendSystemMessage(Component.literal("§b[Thuốc Mana] Hồi +" + (int) percent + "% mana (" + (int) st.mana + "/" + (int) st.maxMana + ")"));
                        }
                        if (!sp.getAbilities().instabuild) stack.shrink(1);
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }
            }
        );
    }
}
