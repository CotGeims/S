package com.example.taczkills;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Общая логика: что считается оружием TaCZ, счётчик убийств, уровень, множитель урона.
 * Прогресс хранится в NBT оружия, в подтеге "TaczKills", и синхронизируется на клиент
 * вместе с предметом, поэтому полоса уровня работает и на сервере.
 */
public final class KillUpgrades {
    public static final String PROGRESS_KEY = "TaczKills";

    /** Оружие TaCZ: предмет с непустым тегом GunId (и, если заданы, подходящий id предмета и оружия). */
    public static boolean isGun(ItemStack stack) {
        if (stack.isEmpty()) return false;
        KillUpgradeConfig cfg = KillUpgradeConfig.get();

        String gunId = getGunId(stack);
        if (gunId.isEmpty()) return false;

        if (!cfg.requiredItemIds.isEmpty()) {
            Identifier id = Registries.ITEM.getId(stack.getItem());
            if (!cfg.requiredItemIds.contains(id.toString())) return false;
        }
        return cfg.upgradableGunIds.isEmpty() || cfg.upgradableGunIds.contains(gunId);
    }

    public static String getGunId(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt == null ? "" : nbt.getString(KillUpgradeConfig.get().gunIdKey);
    }

    public static int getKills(ItemStack stack) {
        NbtCompound tag = stack.getSubNbt(PROGRESS_KEY);
        return tag == null ? 0 : tag.getInt("Kills");
    }

    public static void setKills(ItemStack stack, int kills) {
        stack.getOrCreateSubNbt(PROGRESS_KEY).putInt("Kills", kills);
    }

    /** Записывает в NBT всё, что нужно клиенту для полосы уровня (по настройкам сервера). */
    public static void sync(ItemStack stack) {
        Progress p = Progress.server(stack);
        NbtCompound tag = stack.getOrCreateSubNbt(PROGRESS_KEY);
        tag.putInt("Kills", p.kills());
        tag.putInt("Level", p.level());
        tag.putInt("MaxLevel", p.maxLevel());
        tag.putInt("Step", p.step());
    }

    public static double damageMultiplier(ItemStack stack) {
        KillUpgradeConfig cfg = KillUpgradeConfig.get();
        return 1.0 + cfg.damageBonusPerLevel * (Progress.server(stack).level() - 1);
    }

    /** Бонус к уровню зачарования «Добыча» для данного уровня оружия (0, если ещё не открыт). */
    public static int lootingBonus(int level) {
        KillUpgradeConfig cfg = KillUpgradeConfig.get();
        if (cfg.lootingPerLevel <= 0 || level < cfg.lootStartLevel) return 0;
        return (level - cfg.lootStartLevel + 1) * cfg.lootingPerLevel;
    }

    /** Снимок прогресса оружия. */
    public record Progress(int kills, int level, int maxLevel, int step) {
        public boolean isMax() {
            return level >= maxLevel;
        }

        public int inLevel() {
            return isMax() ? step : kills - (level - 1) * step;
        }

        public int remaining() {
            return isMax() ? 0 : step - inLevel();
        }

        public float fraction() {
            return Math.min(1f, inLevel() / (float) step);
        }

        private static Progress build(int kills, int step, int maxLevel) {
            step = Math.max(1, step);
            maxLevel = Math.max(1, maxLevel);
            int level = Math.min(maxLevel, 1 + kills / step);
            return new Progress(kills, level, maxLevel, step);
        }

        /** По настройкам этого экземпляра игры (сервер или одиночная игра). */
        public static Progress server(ItemStack stack) {
            KillUpgradeConfig cfg = KillUpgradeConfig.get();
            return build(getKills(stack), cfg.killsPerLevel, cfg.maxLevel);
        }

        /** Для клиента: берёт значения, записанные сервером; до первого убийства считает по локальному конфигу. */
        public static Progress client(ItemStack stack) {
            NbtCompound tag = stack.getSubNbt(PROGRESS_KEY);
            if (tag == null || !tag.contains("Step")) {
                return server(stack);
            }
            return build(tag.getInt("Kills"), tag.getInt("Step"), tag.getInt("MaxLevel"));
        }
    }

    private KillUpgrades() {
    }
}
