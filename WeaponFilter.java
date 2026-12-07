package com.example.triggerbot.config;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

/** Profilin hangi elde tutulan silahla calisacagini belirler. */
public enum WeaponFilter {
    ANY,
    SWORD,
    NETHERITE_SWORD_OR_AXE;

    public boolean matches(ItemStack stack) {
        return switch (this) {
            case ANY -> true;
            case SWORD -> stack.isIn(ItemTags.SWORDS);
            case NETHERITE_SWORD_OR_AXE -> stack.isOf(Items.NETHERITE_SWORD) || stack.isOf(Items.NETHERITE_AXE);
        };
    }
}
