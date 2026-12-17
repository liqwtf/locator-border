package dev.liqw.locatorborder.util;

import dev.liqw.locatorborder.config.LocatorBorderConfigAuto;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//~ if <26.4 'gui.GuiPipeline' -> 'renderer.RenderPipelines'
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.WaypointStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonColors;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.waypoints.PartialTickSupplier;
import net.minecraft.world.waypoints.TrackedWaypoint;

import java.util.Optional;
import java.util.UUID;

public class WaypointIcon {
    private static final Identifier LOCATOR_BAR_ARROW_UP = Identifier.withDefaultNamespace("hud/locator_bar_arrow_up");
    private static final Identifier LOCATOR_BAR_ARROW_DOWN = Identifier.withDefaultNamespace("hud/locator_bar_arrow_down");
    private static final int BASE_DOT_SIZE = 9;
    private static final int FACE_OUTLINE_PX = 1;
    private static final int SHADOW_OFFSET = 1;
    private static final float SHADOW_BRIGHTNESS = 0.25f;

    private final Minecraft minecraft;
    private final LocatorBorderConfigAuto config;

    public WaypointIcon(Minecraft minecraft, LocatorBorderConfigAuto config) {
        this.minecraft = minecraft;
        this.config = config;
    }

    public int getBaseSize(TrackedWaypoint waypoint, Entity cameraEntity) {
        boolean renderPlayerFace = config.waypoint.playerFace.enabled && waypoint.id().left().isPresent();

        if (renderPlayerFace) {
            float distance = Mth.sqrt((float) waypoint.distanceSquared(cameraEntity));
            return getPlayerFaceSize(distance);
        }

        return BASE_DOT_SIZE;
    }

    public void render(GuiGraphicsExtractor graphics, ScreenBounds.RenderState state, Entity cameraEntity, TrackedWaypoint waypoint, PartialTickSupplier tickSupplier) {
        UUID uuid = waypoint.id().left().orElse(null);
        PlayerInfo player = uuid != null ? minecraft.getConnection().getPlayerInfo(uuid) : null;
        boolean renderPlayerFace = config.waypoint.playerFace.enabled && uuid != null;

        float distance = Mth.sqrt((float) waypoint.distanceSquared(cameraEntity));
        int baseSize = renderPlayerFace ? getPlayerFaceSize(distance) : BASE_DOT_SIZE;
        float scale = getIconScale(state.animationProgress());
        int size = (int) (baseSize * scale);

        if (renderPlayerFace) {
            PlayerSkin skin = player != null ? player.getSkin() : DefaultPlayerSkin.get(uuid);
            int outlineColor = getOutlineColor(waypoint, config.waypoint.playerFace.outline.color);
            int outlineSize = size + Math.max(1, (int) (FACE_OUTLINE_PX * scale)) * 2;

            switch (config.waypoint.playerFace.outline.style) {
                case Border -> {
                    graphics.fill(-outlineSize / 2, -size / 2, (-outlineSize / 2) + outlineSize, (-size / 2) + size, state.setAlpha(outlineColor));
                    graphics.fill(-size / 2, -outlineSize / 2, (-size / 2) + size, (-outlineSize / 2) + outlineSize, state.setAlpha(outlineColor));
                }
                case Shadow -> {
                    int offset = (int) ((float) SHADOW_OFFSET * scale);

                    PlayerFaceExtractor.extractRenderState(graphics, skin, -size / 2 + offset, -size / 2 + offset, size, state.setAlpha(darken(outlineColor, SHADOW_BRIGHTNESS)));
                }
            }

            PlayerFaceExtractor.extractRenderState(graphics, skin, -size / 2, -size / 2, size, state.setAlpha(CommonColors.WHITE));
        } else {
            //~ if <26.2 'minecraft.gui.hud' -> 'minecraft'
            WaypointStyle style = minecraft.gui.hud.getWaypointStyles().get(waypoint.icon().style);
            int color = getWaypointColor(waypoint, config.waypoint.color);

            //~ if <26.4 'GuiPipeline.TEXT' -> 'RenderPipelines.GUI_TEXTURED'
            graphics.blitSprite(GuiPipeline.TEXT, style.sprite(distance), -size / 2, -size / 2, size, size, state.setAlpha(color));
        }

        boolean showName = player != null && config.waypoint.focus.labels.name;
        boolean showDistance = config.waypoint.focus.labels.distance;

        if ((showName || showDistance) && state.animationProgress() > 0f) {
            String nameText = showName ? player.getProfile().name() : null;
            String distanceText = showDistance ? (int) distance + "m" : null;

            renderLabels(graphics, nameText, distanceText, size, state);
        }

        Level level = cameraEntity.level();
        TrackedWaypoint.PitchDirection pitchDirection = waypoint.pitchDirectionToCamera(level, this.minecraft.gameRenderer, tickSupplier);

        if (config.waypoint.arrows && pitchDirection != TrackedWaypoint.PitchDirection.NONE) {
            Identifier arrowSprite = (pitchDirection == TrackedWaypoint.PitchDirection.DOWN) ? LOCATOR_BAR_ARROW_DOWN : LOCATOR_BAR_ARROW_UP;

            int xOffset;
            int yOffset;

            if (Math.abs(state.directionY()) > Math.abs(state.directionX())) {
                xOffset = (state.directionX() <= 0) ? (size / 2 + 2) : (-size / 2 - 7 - 2);
                yOffset = -5 / 2;
            } else {
                xOffset = -7 / 2;
                yOffset = (pitchDirection == TrackedWaypoint.PitchDirection.DOWN) ? (size / 2 + 2) : (-size / 2 - 5 - 2);
            }

            //~ if <26.4 'GuiPipeline.TEXT' -> 'RenderPipelines.GUI_TEXTURED'
            graphics.blitSprite(GuiPipeline.TEXT, arrowSprite, xOffset, yOffset, 7, 5, state.setAlpha(CommonColors.WHITE));
        }
    }

    private static int darken(int color, float factor) {
        int a = (color >> 24) & 0xFF;
        int r = (int) (((color >> 16) & 0xFF) * factor);
        int g = (int) (((color >> 8) & 0xFF) * factor);
        int b = (int) ((color & 0xFF) * factor);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int getPlayerFaceSize(float distance) {
        if (config.waypoint.playerFace.distanceScale) {
            if (distance >= WaypointStyle.DEFAULT_FAR_DISTANCE) return 4;
            if (distance >= WaypointStyle.DEFAULT_NEAR_DISTANCE) return 6;
        }
        return 8;
    }

    private float getIconScale(float animationProgress) {
        return Mth.lerp(animationProgress, 1.0f, config.waypoint.focus.scale);
    }

    private Optional<Integer> getOverrideColor(TrackedWaypoint waypoint) {
        return waypoint.id().left().map(minecraft.getConnection()::getPlayerInfo).map(info -> config.overrideCache.get(info.getProfile().name().toLowerCase())).map(o -> 0xFF000000 | o.color);
    }

    public int getWaypointColor(TrackedWaypoint waypoint, LocatorBorderConfigAuto.Waypoint.Color source) {
        return getOverrideColor(waypoint).orElseGet(() -> switch (source) {
            case Waypoint -> waypoint.icon().color.orElseGet(() ->
                    waypoint.id().map(
                            uuid -> ARGB.setBrightness(ARGB.color(255, uuid.hashCode()), 0.9F),
                            string -> ARGB.setBrightness(ARGB.color(255, string.hashCode()), 0.9F)
                    ));
            case Team -> waypoint.id().left()
                    .map(minecraft.getConnection()::getPlayerInfo)
                    .map(info -> minecraft.level.getScoreboard().getPlayersTeam(info.getProfile().name()))
                    .map(PlayerTeam::getColor)
                    //~ if <26.2 'get().rgb()' -> 'getColor()'
                    .map(teamColor -> ARGB.opaque(teamColor.get().rgb()))
                    .orElse(CommonColors.WHITE);
        });
    }

    private int getOutlineColor(TrackedWaypoint waypoint, LocatorBorderConfigAuto.Waypoint.PlayerFace.Outline.Color source) {
        return getOverrideColor(waypoint).orElseGet(() -> switch (source) {
            case Waypoint -> getWaypointColor(waypoint, LocatorBorderConfigAuto.Waypoint.Color.Waypoint);
            case Team -> getWaypointColor(waypoint, LocatorBorderConfigAuto.Waypoint.Color.Team);
            case Black -> CommonColors.BLACK;
        });
    }

    private void renderLabels(GuiGraphicsExtractor graphics, String name, String distanceText, int iconSize, ScreenBounds.RenderState state) {
        int lineHeight = minecraft.font.lineHeight;
        int lineSpacing = 2;
        int marginX = 6, marginY = 4;

        float directionX = state.directionX();
        float directionY = state.directionY();
        float screenWidth = state.centerX() * 2f;
        float alpha = state.animationProgress();

        int totalLines = (name != null ? 1 : 0) + (distanceText != null ? 1 : 0);
        int blockHeight = totalLines * lineHeight + (totalLines - 1) * lineSpacing;

        int nameWidth = name != null ? minecraft.font.width(name) : 0;
        int distanceWidth = distanceText != null ? minecraft.font.width(distanceText) : 0;
        int maxWidth = Math.max(nameWidth, distanceWidth);

        int anchorX, anchorY;

        if (Math.abs(directionY) > Math.abs(directionX)) {
            int centeredX = -maxWidth / 2;
            float screenLeft = state.x() + centeredX;
            float screenRight = screenLeft + maxWidth;

            if (screenLeft < 0 || screenRight > screenWidth) {
                anchorX = screenLeft < 0 ? (iconSize / 2 + marginX) : (-iconSize / 2 - maxWidth - marginX);
                anchorY = -blockHeight / 2;
            } else {
                anchorX = centeredX;
                anchorY = (directionY > 0) ? (-iconSize / 2 - blockHeight - marginY) : (iconSize / 2 + marginY);
            }
        } else {
            anchorX = (directionX > 0) ? (-iconSize / 2 - maxWidth - marginX) : (iconSize / 2 + marginX);
            anchorY = -blockHeight / 2;
        }

        int yOffset = 0;

        if (name != null) {
            int x = anchorX + (maxWidth - nameWidth) / 2;
            graphics.text(minecraft.font, name, x, anchorY + yOffset, state.setAlpha(CommonColors.WHITE, alpha));
            yOffset += lineHeight + lineSpacing;
        }

        if (distanceText != null) {
            int x = anchorX + (maxWidth - distanceWidth) / 2;
            graphics.text(minecraft.font, distanceText, x, anchorY + yOffset, state.setAlpha(CommonColors.WHITE, alpha));
        }
    }
}
