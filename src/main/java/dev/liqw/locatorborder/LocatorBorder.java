package dev.liqw.locatorborder;

import dev.liqw.locatorborder.config.ConfigManager;
import dev.liqw.locatorborder.config.LocatorBorderConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LocatorBorder {
    public static final String MOD_ID = "locator-border";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static void initialize() {
        ConfigManager.load();
    }

    public static LocatorBorderConfig getConfig() {
        return ConfigManager.get();
    }
}
