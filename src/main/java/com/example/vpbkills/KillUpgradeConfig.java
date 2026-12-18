package com.example.vpbkills;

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

/** Настройки, файл: config/vpb_kill_upgrade.json (создаётся при первом запуске). */
public final class KillUpgradeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static KillUpgradeConfig instance;

    /** Предметы с этими пространствами имён считаются оружием (поддерживающим прокачку). */
    public List<String> gunNamespaces = new ArrayList<>(List.of("pointblank"));

    /**
     * Необязательный белый список точных id (например "pointblank:m4a1").
     * Если не пуст, прокачиваются только перечисленные предметы.
     */
    public List<String> gunItemIds = new ArrayList<>();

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

    /** Эволюция: когда оружие "from" набирает "kills" убийств, оно заменяется на "to". */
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
        Path path = FabricLoader.getInstance().getConfigDir().resolve("vpb_kill_upgrade.json");
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                KillUpgradeConfig loaded = GSON.fromJson(reader, KillUpgradeConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    return loaded;
                }
            } catch (Exception e) {
                VpbKillUpgradeMod.LOGGER.error("Не удалось прочитать {}, используются значения по умолчанию", path, e);
            }
        }
        KillUpgradeConfig defaults = new KillUpgradeConfig();
        try (Writer writer = Files.newBufferedWriter(path)) {
            GSON.toJson(defaults, writer);
        } catch (IOException e) {
            VpbKillUpgradeMod.LOGGER.error("Не удалось записать {}", path, e);
        }
        return defaults;
    }

    private void sanitize() {
        if (gunNamespaces == null) gunNamespaces = new ArrayList<>();
        if (gunItemIds == null) gunItemIds = new ArrayList<>();
        if (evolutions == null) evolutions = new ArrayList<>();
        if (killsPerLevel < 1) killsPerLevel = 1;
        if (maxLevel < 1) maxLevel = 1;
    }
}
