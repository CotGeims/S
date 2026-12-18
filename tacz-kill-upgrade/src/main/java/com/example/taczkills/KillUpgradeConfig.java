package com.example.taczkills;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Настройки, файл: config/tacz_kill_upgrade.json (создаётся при первом запуске). */
public final class KillUpgradeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static KillUpgradeConfig instance;

    /** id предметов-оружия TaCZ (все стволы это один предмет, отличаются NBT-тегом GunId). */
    public List<String> gunItemIds = new ArrayList<>(List.of("tacz:modern_kinetic_weapon"));

    /** Имя NBT-тега с id конкретного оружия. */
    public String gunIdKey = "GunId";

    /** Белый список id оружия (например "tacz:glock_17"). Пусто = прокачивается любое. */
    public List<String> upgradableGunIds = new ArrayList<>();

    /** Сколько убийств на один уровень. */
    public int killsPerLevel = 25;

    /** Максимальный уровень (старт с 1). */
    public int maxLevel = 5;

    /** Прибавка к урону за каждый уровень выше первого: 0.10 = +10%. */
    public double damageBonusPerLevel = 0.10;

    /** true: считаются только враждебные мобы. */
    public boolean hostileOnly = true;

    /** Сколько убийств засчитывается за Визера и Дракона Края. */
    public int bossKillValue = 25;

    /** Показывать полосу уровня на экране (клиент). */
    public boolean showHud = true;

    /** Положение полосы: HOTBAR_RIGHT, BOTTOM_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER. */
    public String hudAnchor = "HOTBAR_RIGHT";

    /** Сдвиг полосы в пикселях интерфейса относительно якоря. */
    public int hudOffsetX = 0;
    public int hudOffsetY = 0;

    /**
     * Эволюция: когда оружие с GunId "from" набирает "kills" убийств,
     * его GunId меняется на "to".
     */
    public List<Evolution> evolutions = new ArrayList<>();

    public static class Evolution {
        public String from;
        public String to;
        public int kills;
    }

    public static KillUpgradeConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static KillUpgradeConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("tacz_kill_upgrade.json");
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                KillUpgradeConfig loaded = GSON.fromJson(reader, KillUpgradeConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    return loaded;
                }
            } catch (Exception e) {
                TaczKillUpgradeMod.LOGGER.error("Не удалось прочитать {}, используются значения по умолчанию", path, e);
            }
        }
        KillUpgradeConfig defaults = new KillUpgradeConfig();
        try (Writer writer = Files.newBufferedWriter(path)) {
            GSON.toJson(defaults, writer);
        } catch (IOException e) {
            TaczKillUpgradeMod.LOGGER.error("Не удалось записать {}", path, e);
        }
        return defaults;
    }

    private void sanitize() {
        if (gunItemIds == null) gunItemIds = new ArrayList<>();
        if (upgradableGunIds == null) upgradableGunIds = new ArrayList<>();
        if (evolutions == null) evolutions = new ArrayList<>();
        if (gunIdKey == null || gunIdKey.isEmpty()) gunIdKey = "GunId";
        if (hudAnchor == null) hudAnchor = "HOTBAR_RIGHT";
        if (killsPerLevel < 1) killsPerLevel = 1;
        if (maxLevel < 1) maxLevel = 1;
    }
}
