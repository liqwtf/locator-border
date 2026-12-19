package dev.liqw.locatorborder.util;

import com.mojang.blaze3d.platform.InputConstants;
import dev.liqw.locatorborder.config.LocatorBorderConfig;
import dev.liqw.locatorborder.config.LocatorBorderConfig.Peek;
import dev.liqw.locatorborder.config.LocatorBorderConfig.PlayerOverride;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.waypoints.TrackedWaypoint;

import java.util.HashMap;
import java.util.Map;

public class ScreenBounds {
    private static final float HOTBAR_WIDTH = 182f + 24f;
    private static final float HOTBAR_FADE_BUFFER = 48f;
    private static final float ANIMATION_DURATION_MS = 250f;

    private static final Map<String, Float> animationStates = new HashMap<>();

    private static String cachedKeyName = null;
    private static InputConstants.Key cachedKey = InputConstants.UNKNOWN;

    private final Minecraft minecraft;
    private final GuiGraphicsExtractor graphics;
    private final LocatorBorderConfig config;
    private TrackedWaypoint waypoint;

    public ScreenBounds(Minecraft minecraft, GuiGraphicsExtractor graphics, LocatorBorderConfig config, TrackedWaypoint waypoint) {
        this.minecraft = minecraft;
        this.graphics = graphics;
        this.config = config;
        this.waypoint = waypoint;
    }

    public ScreenBounds(Minecraft minecraft, GuiGraphicsExtractor graphics, LocatorBorderConfig config) {
        this.minecraft = minecraft;
        this.graphics = graphics;
        this.config = config;
    }

    public static PlayerInfo playerInfo(Minecraft minecraft, TrackedWaypoint waypoint) {
        if (waypoint == null || minecraft.getConnection() == null) return null;
        return waypoint.id().left().map(minecraft.getConnection()::getPlayerInfo).orElse(null);
    }

    public static String playerName(Minecraft minecraft, TrackedWaypoint waypoint) {
        PlayerInfo info = playerInfo(minecraft, waypoint);
        return info == null ? null : info.getProfile().name();
    }

    private float centerX() {
        return graphics.guiWidth() / 2.0f;
    }

    private float centerY() {
        return graphics.guiHeight() / 2.0f;
    }

    private Point project(float directionX, float directionY, int margin) {
        float cx = centerX();
        float cy = centerY();
        float boundsX = cx - margin;
        float boundsY = cy - margin;
        float scaleX = Math.abs(directionX / Math.max(0.0001f, boundsX / cx));
        float scaleY = Math.abs(directionY / Math.max(0.0001f, boundsY / cy));
        float hitScale = Math.max(scaleX, scaleY);

        return new Point(cx + (directionX / hitScale) * boundsX, cy + (directionY / hitScale) * boundsY);
    }

    private boolean isHovering(Point outer, float width, float height) {
        double mouseX = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double mouseY = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());

        return mouseX >= (outer.x - width / 2f) && mouseX <= (outer.x + width / 2f) && mouseY >= (outer.y - height / 2f) && mouseY <= (outer.y + height / 2f);
    }

    private float computeAlpha(float posX, float posY) {
        if (posY <= centerY()) return 1f;
        float dist = Math.abs(posX - centerX()) - HOTBAR_WIDTH / 2f;
        if (!config.miscellaneous.animations) return dist > 0f ? 1f : 0f;

        return Math.clamp(dist / HOTBAR_FADE_BUFFER, 0f, 1f);
    }

    private static float smoothstep(float t) {
        t = Math.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private boolean isPeeking(Point outer, float angle, float width, float height) {
        Peek peek = config.peek;

        if (peek.hover && isHovering(outer, width, height)) return true;
        if (peek.focal && Math.abs(angle) < peek.focalAngle / 2f) return true;
        return peek.keybind && isPeekKeyDown();
    }

    private boolean isPeekKeyDown() {
        String name = config.peek.key;
        if (!name.equals(cachedKeyName)) {
            cachedKeyName = name;
            try {
                cachedKey = InputConstants.getKey(name);
            } catch (IllegalArgumentException e) {
                cachedKey = InputConstants.UNKNOWN;
            }
        }

        if (cachedKey.getValue() == InputConstants.UNKNOWN.getValue()) return false;

        return InputConstants.isKeyDown(/*? if <26.3 {*//*minecraft.getWindow(),*//*? }*/ cachedKey.getValue());
    }

    public RenderState compute(float angle, float width, float height, float deltaTick) {
        double radians = Math.toRadians(angle);
        float directionX = (float) Math.sin(radians);
        float directionY = (float) -Math.cos(radians);

        Point outer = project(directionX, directionY, config.general.styling.inset);

        PlayerOverride override = config.overrideFor(playerName(minecraft, this.waypoint));
        boolean hidden = override != null && override.hide;
        boolean alwaysPeek = override != null && override.peek;

        boolean focused = alwaysPeek || isPeeking(outer, angle, width, height);

        String key = this.waypoint != null ? this.waypoint.id().toString() : null;
        float currentProgress = key != null ? animationStates.getOrDefault(key, 0.0f) : 0.0f;
        float targetProgress = focused ? 1.0f : 0.0f;

        if (config.miscellaneous.animations) {
            float step = (deltaTick * 50f) / ANIMATION_DURATION_MS;

            if (focused) {
                currentProgress = Math.min(currentProgress + step, 1.0f);
            } else {
                currentProgress = Math.max(currentProgress - step, 0.0f);
            }
        } else {
            currentProgress = targetProgress;
        }

        if (key != null) animationStates.put(key, currentProgress);

        float easedProgress = smoothstep(currentProgress);
        float animatedInset = config.peek.styling.inset * easedProgress;
        Point position = project(directionX, directionY, config.general.styling.inset + (int) animatedInset);
        float alpha = computeAlpha(position.x, position.y);

        if (hidden) alpha = 0;

        return new RenderState(position.x, position.y, directionX, directionY,
                centerX(), centerY(), alpha, easedProgress, currentProgress, focused);
    }

    public RenderState computeStatic(float angle) {
        double radians = Math.toRadians(angle);
        float directionX = (float) Math.sin(radians);
        float directionY = (float) -Math.cos(radians);
        Point position = project(directionX, directionY, config.general.styling.inset);
        float alpha = computeAlpha(position.x, position.y);

        return new RenderState(position.x, position.y, directionX, directionY,
                centerX(), centerY(), alpha, 0f, 0f, false);
    }

    public void project(float angle, float width, float height, DrawCallback callback) {
        project(angle, width, height, 1.0f, callback);
    }

    public void project(float angle, float width, float height, float deltaTick, DrawCallback callback) {
        RenderState state = compute(angle, width, height, deltaTick);
        if (state.alpha <= 0.0f) return;

        graphics.pose().pushMatrix();
        graphics.pose().translate(state.x(), state.y());
        callback.draw(graphics, state);
        graphics.pose().popMatrix();
    }

    public void project(float angle, DrawCallback callback) {
        RenderState state = computeStatic(angle);
        if (state.alpha <= 0.0f) return;

        graphics.pose().pushMatrix();
        graphics.pose().translate(state.x(), state.y());
        callback.draw(graphics, state);
        graphics.pose().popMatrix();
    }

    @FunctionalInterface
    public interface DrawCallback {
        void draw(GuiGraphicsExtractor graphics, RenderState state);
    }

    private record Point(float x, float y) {}

    public record RenderState(float x, float y, float directionX, float directionY, float centerX, float centerY,
                              float alpha, float animationProgress, float rawAnimationProgress, boolean focused) {
        public int setAlpha(int color) {
            return (color & 0x00FFFFFF) | ((int) (((color >> 24) & 0xFF) * alpha) << 24);
        }

        public int setAlpha(int color, float extraAlpha) {
            float combined = alpha * Math.clamp(extraAlpha, 0f, 1f);
            return (color & 0x00FFFFFF) | ((int) (((color >> 24) & 0xFF) * combined) << 24);
        }
    }
}