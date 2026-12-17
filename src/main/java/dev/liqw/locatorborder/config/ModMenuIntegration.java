package dev.liqw.locatorborder.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.kikugie.fletching_table.fabric.Entrypoint;
import me.shedaniel.autoconfig.AutoConfigClient;

@Entrypoint
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> AutoConfigClient.getConfigScreen(LocatorBorderConfigAuto.class, parent).get();
    }

//    public ConfigScreenFactory<?> getModConfigScreenFactory() {
//        return screen -> LocatorBorderConfig.getConfigBuilder().setParentScreen(screen).build();
//    }
}