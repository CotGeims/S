package com.example.vpbkills;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.Monster;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

/** Считает убийства оружием в руке, поднимает уровень и запускает эволюцию. */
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
        int oldLevel = KillUpgrades.getLevel(KillUpgrades.getKills(stack));
        int kills = KillUpgrades.getKills(stack) + gain;
        KillUpgrades.setKills(stack, kills);

        if (tryEvolve(player, stack, kills)) return;

        int newLevel = KillUpgrades.getLevel(kills);
        if (newLevel > oldLevel) {
            player.sendMessage(Text.translatable("message.vpbkills.levelup", stack.getName(), newLevel)
                    .formatted(Formatting.GOLD), true);
            player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP,
                    SoundCategory.PLAYERS, 1.0f, 1.0f);
        }
    }

    private static boolean tryEvolve(ServerPlayerEntity player, ItemStack stack, int kills) {
        Identifier currentId = Registries.ITEM.getId(stack.getItem());
        for (KillUpgradeConfig.Evolution evo : KillUpgradeConfig.get().evolutions) {
            if (evo.from == null || evo.to == null) continue;
            if (!evo.from.equals(currentId.toString()) || kills < evo.kills) continue;

            Identifier targetId = Identifier.tryParse(evo.to);
            if (targetId == null || !Registries.ITEM.containsId(targetId)) {
                VpbKillUpgradeMod.LOGGER.warn("Эволюция: предмет '{}' не найден, пропускаю", evo.to);
                continue;
            }

            Item target = Registries.ITEM.get(targetId);
            ItemStack evolved = new ItemStack(target);
            NbtCompound oldNbt = stack.getNbt();
            if (oldNbt != null) {
                // Переносим весь NBT (имя, зачарования, износ, а возможно и патроны/обвесы),
                // сбрасываем только наш счётчик.
                NbtCompound copy = oldNbt.copy();
                copy.remove(KillUpgrades.KILLS_KEY);
                evolved.setNbt(copy);
            }

            player.sendMessage(Text.translatable("message.vpbkills.evolved", stack.getName(), evolved.getName())
                    .formatted(Formatting.LIGHT_PURPLE), true);
            player.setStackInHand(Hand.MAIN_HAND, evolved);
            player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundCategory.PLAYERS, 1.0f, 1.0f);
            return true;
        }
        return false;
    }

    private KillTracker() {
    }
}
