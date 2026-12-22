package com.example.taczkills.mixin;

import com.example.taczkills.KillUpgrades;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    /**
     * Прибавляет к уровню «Добычи» бонус от уровня оружия TaCZ в руке игрока.
     * Лут-таблицы и другие моды спрашивают именно этот метод, поэтому бонус работает везде.
     */
    @Inject(method = "getLooting", at = @At("RETURN"), cancellable = true)
    private static void taczkills$addLooting(LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        if (entity instanceof ServerPlayerEntity player) {
            ItemStack stack = player.getMainHandStack();
            if (KillUpgrades.isGun(stack)) {
                int bonus = KillUpgrades.lootingBonus(KillUpgrades.Progress.server(stack).level());
                if (bonus > 0) {
                    cir.setReturnValue(cir.getReturnValue() + bonus);
                }
            }
        }
    }
}
