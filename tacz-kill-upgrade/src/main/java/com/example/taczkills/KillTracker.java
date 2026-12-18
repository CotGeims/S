package com.example.taczkills;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.Monster;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Считает убийства оружием TaCZ в руке, поднимает уровень и меняет GunId при эволюции. */
public final class KillTracker {

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(KillTracker::onDeath);
    }

    private static void onDeath(LivingEntity victim, DamageSource source) {
        if (!(source.getAttacker() instanceof ServerPlayerEntity player)) return;

        KillUpgradeConfig cfg = KillUpgradeConfig.get();
        if (cfg.hostileOnly && !(victim instanceof Monster)) return;

        ItemStack stack = player.getMainHandStack();
        if (!KillUpgrades.isGun(stack)) return;

        int gain = (victim instanceof WitherEntity || victim instanceof EnderDragonEntity) ? cfg.bossKillValue : 1;
        int oldLevel = KillUpgrades.Progress.server(stack).level();
        int kills = KillUpgrades.getKills(stack) + gain;
        KillUpgrades.setKills(stack, kills);

        KillUpgradeConfig.Evolution evo = KillUpgrades.findEvolution(KillUpgrades.getGunId(stack));
        if (evo != null && kills >= evo.kills) {
            evolve(player, stack, evo);
            return;
        }

        KillUpgrades.sync(stack);
        int newLevel = KillUpgrades.Progress.server(stack).level();
        if (newLevel > oldLevel) {
            player.sendMessage(Text.translatable("message.taczkills.levelup", newLevel)
                    .formatted(Formatting.GOLD), true);
            player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP,
                    SoundCategory.PLAYERS, 1.0f, 1.0f);
        }
    }

    /**
     * Эволюция = замена NBT-тега GunId. Остальной NBT (патроны, обвесы, режим огня, имя)
     * остаётся на месте; сбрасывается только наш счётчик.
     */
    private static void evolve(ServerPlayerEntity player, ItemStack stack, KillUpgradeConfig.Evolution evo) {
        String oldId = KillUpgrades.getGunId(stack);
        stack.getOrCreateNbt().putString(KillUpgradeConfig.get().gunIdKey, evo.to);
        stack.getOrCreateNbt().remove(KillUpgrades.PROGRESS_KEY);
        KillUpgrades.setKills(stack, 0);
        KillUpgrades.sync(stack);

        player.sendMessage(Text.translatable("message.taczkills.evolved", oldId, evo.to)
                .formatted(Formatting.LIGHT_PURPLE), true);
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    private KillTracker() {
    }
}
