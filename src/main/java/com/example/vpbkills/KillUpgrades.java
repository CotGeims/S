package com.example.vpbkills;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Общая логика: что считается оружием, счётчик убийств, уровень, множитель урона. */
public final class KillUpgrades {
    public static final String KILLS_KEY = "VpbKills";

    public static boolean isGun(ItemStack stack) {
        if (stack.isEmpty()) return false;
        // Оружие не стакается; так мы не метим патроны и прочие расходники.
        if (stack.getMaxCount() != 1) return false;

        KillUpgradeConfig cfg = KillUpgradeConfig.get();
        Identifier id = Registries.ITEM.getId(stack.getItem());
        if (!cfg.gunItemIds.isEmpty()) {
            return cfg.gunItemIds.contains(id.toString());
        }
        return cfg.gunNamespaces.contains(id.getNamespace());
    }

    public static int getKills(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt == null ? 0 : nbt.getInt(KILLS_KEY);
    }

    public static void setKills(ItemStack stack, int kills) {
        stack.getOrCreateNbt().putInt(KILLS_KEY, kills);
    }

    public static int getLevel(int kills) {
        KillUpgradeConfig cfg = KillUpgradeConfig.get();
        return Math.min(cfg.maxLevel, 1 + kills / cfg.killsPerLevel);
    }

    public static double damageMultiplier(ItemStack stack) {
        KillUpgradeConfig cfg = KillUpgradeConfig.get();
        return 1.0 + cfg.damageBonusPerLevel * (getLevel(getKills(stack)) - 1);
    }

    private KillUpgrades() {
    }
}
