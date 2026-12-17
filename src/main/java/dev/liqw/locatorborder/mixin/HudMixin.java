package dev.liqw.locatorborder.mixin;

import dev.liqw.locatorborder.LocatorBorder;
import dev.liqw.locatorborder.config.LocatorBorderConfigAuto;
import dev.liqw.locatorborder.util.CardinalDirections;
import dev.liqw.locatorborder.util.ScreenBounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//~ if <26.2 'Hud' -> 'Gui'
import net.minecraft.client.gui.Hud;
//~ if <26.2 'LocatorBar' -> 'LocatorBarRenderer'
import net.minecraft.client.gui.contextualbar.LocatorBar;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//~ if <26.2 'Hud' -> 'Gui'
@Mixin(Hud.class)
public abstract class HudMixin {
    @Shadow @Final private Minecraft minecraft;
    //~ if <26.2 'LocatorBar' -> 'LocatorBarRenderer'
    @Unique private LocatorBar renderer;

    @ModifyVariable(method = "nextContextualInfoState", at = @At("STORE"), name = "canShowLocatorInfo")
    public boolean forceLocatorStateOff(boolean canShowLocatorInfo) {
        if (LocatorBorder.getConfig().enabled) return false;
        return canShowLocatorInfo;
    }

    @Inject(method = "extractHotbarAndDecorations", at = @At("TAIL"))
    public void renderLocatorBorder(GuiGraphicsExtractor graphics, /*? if <26.4 {*//*DeltaTracker deltaTracker, *//*? }*/ CallbackInfo ci) {
        LocatorBorderConfigAuto config = LocatorBorder.getConfig();

        if (config.enabled && this.minecraft.player != null && this.minecraft.player.connection.getWaypointManager().hasWaypoints()) {
            if (this.renderer == null) {
                //~ if <26.2 'LocatorBar' -> 'LocatorBarRenderer'
                this.renderer = new LocatorBar(this.minecraft);
            }

            this.renderer.extractRenderState(graphics /*? if <26.4 {*//*, deltaTracker*//*? }*/);
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    public void renderCardinalDirections(GuiGraphicsExtractor graphics, /*? if <26.4 {*//*DeltaTracker deltaTracker, *//*? }*/ CallbackInfo ci) {
        LocatorBorderConfigAuto config = LocatorBorder.getConfig();

        //~ if <26.2 'gui.hud.isHidden()' -> 'options.hideGui'
        if (!config.enabled || this.minecraft.gui.hud.isHidden() || !config.compass.enabled) return;

        Entity cameraEntity = this.minecraft.getCameraEntity();
        if (cameraEntity == null) return;

        float yaw = cameraEntity.getYRot();

        for (CardinalDirections.Direction point : CardinalDirections.DIRECTIONS) {
            if (point.isIntercardinal() && !config.compass.intercardinal) continue;

            ScreenBounds bounds = new ScreenBounds(this.minecraft, graphics, config);
            Font font = this.minecraft.font;

            bounds.project(point.angle() - yaw, (g, state) -> {
                g.centeredText(font, point.label(), 0, -font.lineHeight / 2, state.setAlpha(point.getColor()));
            });
        }
    }
}