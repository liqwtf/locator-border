package dev.liqw.locatorborder;

import dev.liqw.locatorborder.config.ConfigManager;
import dev.liqw.locatorborder.config.LocatorBorderConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LocatorBorder {
    public static final String PREFIX = "locator-border";
    public static final Logger LOGGER = LoggerFactory.getLogger(PREFIX);
    public static final String ID = /*$ id*/ "locator-border";


    public static void initialize() {
        ConfigManager.load();
    }

    public static LocatorBorderConfig getConfig() {
        return ConfigManager.get();
    }
}
