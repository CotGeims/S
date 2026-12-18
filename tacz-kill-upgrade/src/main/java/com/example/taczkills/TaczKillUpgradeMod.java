package com.example.taczkills;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TaczKillUpgradeMod implements ModInitializer {
    public static final String MOD_ID = "taczkills";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        KillUpgradeConfig.get();
        KillTracker.register();
    }
}
