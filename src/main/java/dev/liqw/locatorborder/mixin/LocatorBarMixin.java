package dev.liqw.locatorborder.mixin;

import dev.liqw.locatorborder.LocatorBorder;
import dev.liqw.locatorborder.config.LocatorBorderConfigAuto;
import dev.liqw.locatorborder.util.ScreenBounds;
import dev.liqw.locatorborder.util.WaypointIcon;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//~ if <26.2 'LocatorBar' -> 'LocatorBarRenderer'
import net.minecraft.client.gui.contextualbar.LocatorBar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.waypoints.PartialTickSupplier;

//~ if <26.2 'LocatorBar' -> 'LocatorBarRenderer'
@Mixin(LocatorBar.class)
public abstract class LocatorBarMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    public void onRender(GuiGraphicsExtractor graphics, /*? if <26.4 {*//*DeltaTracker deltaTracker, *//*? }*/ CallbackInfo ci) {
        LocatorBorderConfigAuto config = LocatorBorder.getConfig();

        if (!config.enabled) return;

        ci.cancel();

        Entity cameraEntity = this.minecraft.getCameraEntity();
        if (cameraEntity == null || this.minecraft.player == null) return;

        Level level = cameraEntity.level();
        //~ if <26.2 'mainCamera' -> 'getMainCamera'
        Camera camera = this.minecraft.gameRenderer.mainCamera();

        boolean isFrozen = level.tickRateManager().isEntityFrozen(cameraEntity);
        //~ if <26.4 'graphics.deltaTracker()' -> 'deltaTracker'
        PartialTickSupplier tickSupplier = _ -> graphics.deltaTracker().getGameTimeDeltaPartialTick(!isFrozen);

        this.minecraft.player.connection.getWaypointManager().forEachWaypoint(cameraEntity, waypoint -> {
            if (waypoint.id().left().filter(cameraEntity.getUUID()::equals).isPresent()) return;

            ScreenBounds bounds = new ScreenBounds(this.minecraft, graphics, config, waypoint);
            WaypointIcon icon = new WaypointIcon(this.minecraft, config);
            float angle = (float) waypoint.yawAngleToCamera(level, camera, tickSupplier);
            int size = icon.getBaseSize(waypoint, cameraEntity);

            bounds.project(angle, size, size, (g, state) -> {
                icon.render(g, state, cameraEntity, waypoint, tickSupplier);
            });
        });
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    public void onRenderBackground(GuiGraphicsExtractor graphics, /*? if <26.4 {*//*DeltaTracker deltaTracker, *//*? }*/ CallbackInfo ci) {
        if (LocatorBorder.getConfig().enabled) ci.cancel();
    }
}