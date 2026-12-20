package com.example.elementmagic.data;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class PlayerMagicState {
    public MagicElement element;
    public MagicRarity rarity;
    public int magicLevel = 1;
    public double mana;
    public double maxMana;

    public PlayerMagicState(MagicElement element, MagicRarity rarity) {
        this.element = element;
        this.rarity = rarity;
        this.maxMana = 100.0 + (rarity.tierLevel - 1) * 40.0;
        this.mana = this.maxMana;
    }

    public void syncLevelFromXp(ServerPlayer player) {
        int newLevel = Math.max(1, 1 + (player.experienceLevel / 5));
        if (newLevel != this.magicLevel) {
            this.magicLevel = newLevel;
            this.maxMana = 100.0 + (rarity.tierLevel - 1) * 40.0 + (magicLevel - 1) * 25.0;
            this.mana = Math.min(this.mana, this.maxMana);
            var hpAttr = player.getAttribute(Attributes.MAX_HEALTH);
            if (hpAttr != null) {
                hpAttr.setBaseValue(20.0 + (magicLevel - 1) * 2.0);
            }
        }
    }

    public void regenMana(double amount) {
        this.mana = Math.min(this.maxMana, this.mana + amount);
    }

    public void restoreManaPercent(double percent) {
        this.mana = Math.min(this.maxMana, this.mana + this.maxMana * (percent / 100.0));
    }

    public boolean consumeMana(double cost) {
        if (this.mana < cost) return false;
        this.mana -= cost;
        return true;
    }
}
