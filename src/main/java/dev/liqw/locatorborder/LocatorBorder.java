package dev.liqw.locatorborder;

import dev.liqw.locatorborder.config.LocatorBorderConfig;
import dev.liqw.locatorborder.config.LocatorBorderConfigAuto;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigHolder;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LocatorBorder {
    public static final String MOD_ID = "locator-border";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static void initialize() {
        ConfigHolder<LocatorBorderConfigAuto> holder = AutoConfig.register(LocatorBorderConfigAuto.class, GsonConfigSerializer::new);

        holder.registerSaveListener(((_, config) -> {
            config.validatePostLoad();
            return InteractionResult.SUCCESS;
        }));
    }

    public static LocatorBorderConfigAuto getConfig() {
        return AutoConfig.getConfigHolder(LocatorBorderConfigAuto.class).getConfig();
    }
}
