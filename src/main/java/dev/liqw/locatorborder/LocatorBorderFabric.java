package dev.liqw.locatorborder;

import dev.kikugie.fletching_table.fabric.Entrypoint;
import net.fabricmc.api.ClientModInitializer;

@Entrypoint
public class LocatorBorderFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LocatorBorder.initialize();
    }
}