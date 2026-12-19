package dev.liqw.locatorborder.util;

import dev.liqw.locatorborder.config.LocatorBorderConfig;
import dev.liqw.locatorborder.config.LocatorBorderConfig.*;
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

    private static final boolean SHOW_PITCH_ARROWS = false;

    private final Minecraft minecraft;
    private final LocatorBorderConfig config;

    public WaypointIcon(Minecraft minecraft, LocatorBorderConfig config) {
        this.minecraft = minecraft;
        this.config = config;
    }

    public int getBaseSize(TrackedWaypoint waypoint, Entity cameraEntity) {
        if (config.general.styling.playerFaces.enabled) {
            float distance = Mth.sqrt((float) waypoint.distanceSquared(cameraEntity));
            return getPlayerFaceSize(distance);
        }

        return BASE_DOT_SIZE;
    }

    public void render(GuiGraphicsExtractor graphics, ScreenBounds.RenderState state, Entity cameraEntity, TrackedWaypoint waypoint, PartialTickSupplier tickSupplier) {
        UUID uuid = waypoint.id().left().orElse(null);
        PlayerInfo player = ScreenBounds.playerInfo(minecraft, waypoint);
        String playerName = player != null ? player.getProfile().name() : null;
        PlayerOverride override = config.overrideFor(playerName);
        boolean renderPlayerFace = shouldRenderFace(waypoint);

        float distance = Mth.sqrt((float) waypoint.distanceSquared(cameraEntity));
        int baseSize = renderPlayerFace ? getPlayerFaceSize(distance) : BASE_DOT_SIZE;
        float scale = getIconScale(state.animationProgress());
        int size = (int) (baseSize * scale);

        if (renderPlayerFace) {
            PlayerSkin skin = player != null ? player.getSkin() : DefaultPlayerSkin.get(uuid);

            switch (config.general.styling.playerFaces.outline.style) {
                case BORDER -> {
                    int outlineColor = outlineColor(waypoint, playerName, override);
                    int outlineSize = size + Math.max(1, (int) (FACE_OUTLINE_PX * scale)) * 2;

                    graphics.fill(-outlineSize / 2, -size / 2, (-outlineSize / 2) + outlineSize, (-size / 2) + size, state.setAlpha(outlineColor));
                    graphics.fill(-size / 2, -outlineSize / 2, (-size / 2) + size, (-outlineSize / 2) + outlineSize, state.setAlpha(outlineColor));
                }
                case SHADOW -> {
                    // Like text shadow: a darkened copy of the base color, offset down-right.
                    int offset = (int) ((float) SHADOW_OFFSET * scale);
                    int shadowColor = darken(baseColor(waypoint, playerName, override), SHADOW_BRIGHTNESS);

                    PlayerFaceExtractor.extractRenderState(graphics, skin, -size / 2 + offset, -size / 2 + offset, size, state.setAlpha(shadowColor));
                }
                case NONE -> { }
            }

            PlayerFaceExtractor.extractRenderState(graphics, skin, -size / 2, -size / 2, size, state.setAlpha(CommonColors.WHITE));
        } else {
            //~ if <26.2 'minecraft.gui.hud' -> 'minecraft'
            WaypointStyle style = minecraft.gui.hud.getWaypointStyles().get(waypoint.icon().style);
            int color = baseColor(waypoint, playerName, override);

            //~ if <26.4 'GuiPipeline.TEXT' -> 'RenderPipelines.GUI_TEXTURED'
            graphics.blitSprite(GuiPipeline.TEXT, style.sprite(distance), -size / 2, -size / 2, size, size, state.setAlpha(color));
        }

        boolean showName = player != null;
        boolean showDistance = config.peek.labels.distance;

        if ((showName || showDistance) && state.animationProgress() > 0f) {
            String nameText = showName ? playerName : null;
            String distanceText = showDistance ? (int) distance + "m" : null;
            boolean followsBorder = renderPlayerFace && config.general.styling.playerFaces.outline.style == Style.Outline.BORDER;
            int labelColor = labelColor(waypoint, playerName, override, followsBorder);

            renderLabels(graphics, nameText, distanceText, size, state, labelColor);
        }

        if (SHOW_PITCH_ARROWS) {
            Level level = cameraEntity.level();
            TrackedWaypoint.PitchDirection pitchDirection = waypoint.pitchDirectionToCamera(level, this.minecraft.gameRenderer, tickSupplier);

            if (pitchDirection != TrackedWaypoint.PitchDirection.NONE) {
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
    }

    private boolean shouldRenderFace(TrackedWaypoint waypoint) {
        return config.general.styling.playerFaces.enabled && waypoint.id().left().isPresent();
    }

    private int getPlayerFaceSize(float distance) {
        if (config.general.styling.playerFaces.distanceScale) {
            if (distance >= WaypointStyle.DEFAULT_FAR_DISTANCE) return 4;
            if (distance >= WaypointStyle.DEFAULT_NEAR_DISTANCE) return 6;
        }
        return 8;
    }

    private float getIconScale(float animationProgress) {
        return Mth.lerp(animationProgress, 1.0f, config.peek.styling.scale);
    }

    private static int opaque(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    private int waypointColor(TrackedWaypoint waypoint) {
        return waypoint.icon().color.orElseGet(() ->
                waypoint.id().map(
                        uuid -> ARGB.setBrightness(ARGB.color(255, uuid.hashCode()), 0.9F),
                        string -> ARGB.setBrightness(ARGB.color(255, string.hashCode()), 0.9F)
                ));
    }

    private int teamColor(String playerName) {
        if (playerName == null || minecraft.level == null) return CommonColors.WHITE;

        return Optional.ofNullable(minecraft.level.getScoreboard().getPlayersTeam(playerName))
                .map(PlayerTeam::getColor)
                //~ if <26.2 'get().rgb()' -> 'getColor()'
                .map(teamColor -> ARGB.opaque(teamColor.get().rgb()))
                .orElse(CommonColors.WHITE);
    }

    private int baseColor(TrackedWaypoint waypoint, String playerName, PlayerOverride override) {
        Color.Override mode = override == null ? Color.Override.INHERIT : override.color;

        return switch (mode) {
            case CUSTOM -> opaque(override.customColor);
            case WAYPOINT -> waypointColor(waypoint);
            case TEAM -> teamColor(playerName);
            case INHERIT -> config.general.styling.color == Color.Waypoint.TEAM
                    ? teamColor(playerName)
                    : waypointColor(waypoint);
        };
    }

    private int outlineColor(TrackedWaypoint waypoint, String playerName, PlayerOverride override) {
        if (override != null && override.color != Color.Override.INHERIT) {
            return baseColor(waypoint, playerName, override);
        }

        General.Styling.PlayerFaces.Outline outline = config.general.styling.playerFaces.outline;

        return switch (outline.color) {
            case CUSTOM -> opaque(outline.customColor);
            case WAYPOINT -> waypointColor(waypoint);
            case TEAM -> teamColor(playerName);
        };
    }

    private int labelColor(TrackedWaypoint waypoint, String playerName, PlayerOverride override, boolean followsBorder) {
        Peek.Labels labels = config.peek.labels;

        return switch (labels.color) {
            case CUSTOM -> opaque(labels.customColor);
            case WAYPOINT -> waypointColor(waypoint);
            case TEAM -> teamColor(playerName);
            case INHERIT -> followsBorder
                    ? outlineColor(waypoint, playerName, override)
                    : baseColor(waypoint, playerName, override);
        };
    }

    private static int darken(int color, float factor) {
        int a = (color >> 24) & 0xFF;
        int r = (int) (((color >> 16) & 0xFF) * factor);
        int g = (int) (((color >> 8) & 0xFF) * factor);
        int b = (int) ((color & 0xFF) * factor);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void renderLabels(GuiGraphicsExtractor graphics, String name, String distanceText, int iconSize, ScreenBounds.RenderState state, int color) {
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
            graphics.text(minecraft.font, name, x, anchorY + yOffset, state.setAlpha(color, alpha));
            yOffset += lineHeight + lineSpacing;
        }

        if (distanceText != null) {
            int x = anchorX + (maxWidth - distanceWidth) / 2;
            graphics.text(minecraft.font, distanceText, x, anchorY + yOffset, state.setAlpha(CommonColors.GRAY, alpha));
        }
    }
}