package com.example.taczkills.mixin;

import com.example.taczkills.KillUpgrades;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Увеличивает урон, нанесённый игроком с «прокачанным» оружием TaCZ в руке.
     * Работает для любого источника урона, где атакующий (getAttacker) — игрок.
     */
    @ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true)
    private float taczkills$boostGunDamage(float amount, DamageSource source) {
        if (source.getAttacker() instanceof ServerPlayerEntity player && (Object) this != player) {
            ItemStack stack = player.getMainHandStack();
            if (KillUpgrades.isGun(stack)) {
                return (float) (amount * KillUpgrades.damageMultiplier(stack));
            }
        }
        return amount;
    }
}
