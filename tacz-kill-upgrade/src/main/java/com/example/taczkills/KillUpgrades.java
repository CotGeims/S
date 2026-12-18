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

    /** Оружие TaCZ: нужный предмет и непустой GunId (и, если задан, id из белого списка). */
    public static boolean isGun(ItemStack stack) {
        if (stack.isEmpty()) return false;
        KillUpgradeConfig cfg = KillUpgradeConfig.get();
        Identifier id = Registries.ITEM.getId(stack.getItem());
        if (!cfg.gunItemIds.contains(id.toString())) return false;

        String gunId = getGunId(stack);
        if (gunId.isEmpty()) return false;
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

    public static KillUpgradeConfig.Evolution findEvolution(String gunId) {
        for (KillUpgradeConfig.Evolution evo : KillUpgradeConfig.get().evolutions) {
            if (evo.from != null && evo.to != null && !evo.to.isEmpty() && evo.from.equals(gunId)) {
                return evo;
            }
        }
        return null;
    }

    /** Записывает в NBT всё, что нужно клиенту для полосы уровня (по настройкам сервера). */
    public static void sync(ItemStack stack) {
        Progress p = Progress.server(stack);
        NbtCompound tag = stack.getOrCreateSubNbt(PROGRESS_KEY);
        tag.putInt("Kills", p.kills());
        tag.putInt("Level", p.level());
        tag.putInt("MaxLevel", p.maxLevel());
        tag.putInt("Step", p.step());
        tag.putInt("ToEvolve", p.toEvolve());
        tag.putString("EvolveTo", p.evolveTo());
    }

    public static double damageMultiplier(ItemStack stack) {
        KillUpgradeConfig cfg = KillUpgradeConfig.get();
        return 1.0 + cfg.damageBonusPerLevel * (Progress.server(stack).level() - 1);
    }

    /** Снимок прогресса оружия. */
    public record Progress(int kills, int level, int maxLevel, int step, int toEvolve, String evolveTo) {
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

        /** Сколько убийств до эволюции, или -1 если эволюции нет. */
        public int evolveRemaining() {
            return toEvolve > 0 ? Math.max(0, toEvolve - kills) : -1;
        }

        private static Progress build(int kills, int step, int maxLevel, int toEvolve, String evolveTo) {
            step = Math.max(1, step);
            maxLevel = Math.max(1, maxLevel);
            int level = Math.min(maxLevel, 1 + kills / step);
            return new Progress(kills, level, maxLevel, step, toEvolve, evolveTo);
        }

        /** По настройкам этого экземпляра игры (сервер или одиночная игра). */
        public static Progress server(ItemStack stack) {
            KillUpgradeConfig cfg = KillUpgradeConfig.get();
            KillUpgradeConfig.Evolution evo = findEvolution(getGunId(stack));
            return build(getKills(stack), cfg.killsPerLevel, cfg.maxLevel,
                    evo == null ? 0 : evo.kills, evo == null ? "" : evo.to);
        }

        /** Для клиента: берёт значения, записанные сервером; до первого убийства считает по локальному конфигу. */
        public static Progress client(ItemStack stack) {
            NbtCompound tag = stack.getSubNbt(PROGRESS_KEY);
            if (tag == null || !tag.contains("Step")) {
                return server(stack);
            }
            return build(tag.getInt("Kills"), tag.getInt("Step"), tag.getInt("MaxLevel"),
                    tag.getInt("ToEvolve"), tag.getString("EvolveTo"));
        }
    }

    private KillUpgrades() {
    }
}
