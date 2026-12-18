package com.example.vpbkills;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VpbKillUpgradeMod implements ModInitializer {
    public static final String MOD_ID = "vpbkills";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        KillUpgradeConfig.get();
        KillTracker.register();
    }
}
