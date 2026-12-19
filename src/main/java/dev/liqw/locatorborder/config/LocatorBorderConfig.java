package dev.liqw.locatorborder.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class LocatorBorderConfig {
    public static final int MAX_INSET = 128;
    public static final String NO_KEY = "key.keyboard.unknown";

    public static final LocatorBorderConfig DEFAULTS = new LocatorBorderConfig();

    private static final int RGB_MASK = 0xFFFFFF;

    public General general = new General();
    public Peek peek = new Peek();
    public List<PlayerOverride> overrides = new ArrayList<>();
    public Miscellaneous miscellaneous = new Miscellaneous();

    private transient Map<String, PlayerOverride> overrideCache = new HashMap<>();

    public static final class Color {
        public enum Waypoint { WAYPOINT, TEAM }
        public enum Outline { CUSTOM, WAYPOINT, TEAM }
        public enum Label { CUSTOM, INHERIT, WAYPOINT, TEAM }
        public enum Override { INHERIT, CUSTOM, WAYPOINT, TEAM }
    }

    public static final class Style {
        public enum Outline { BORDER, SHADOW, NONE }
    }

    public static class General {
        public boolean enabled = true;
        public Styling styling = new Styling();

        public static class Styling {
            public int inset = 4;
            public Color.Waypoint color = Color.Waypoint.WAYPOINT;
            public PlayerFaces playerFaces = new PlayerFaces();

            public static class PlayerFaces {
                public boolean enabled = false;
                public boolean distanceScale = true;
                public Outline outline = new Outline();

                public static class Outline {
                    public Style.Outline style = Style.Outline.BORDER;
                    public Color.Outline color = Color.Outline.CUSTOM;
                    public int customColor = 0x000000;
                }
            }
        }
    }

    public static class Peek {
        public boolean hover = true;
        public boolean focal = false;
        public int focalAngle = 30;
        public boolean keybind = false;
        public String key = NO_KEY;
        public PeekStyling styling = new PeekStyling();
        public Labels labels = new Labels();

        public static class PeekStyling {
            public int inset = 2;
            public float scale = 1.2f;
        }

        public static class Labels {
            public boolean playerNames = true;
            public Color.Label color = Color.Label.CUSTOM;
            public int customColor = 0xFFFFFF;
            public boolean distance = false;
        }
    }

    public static class PlayerOverride {
        public String name = "";
        public boolean hide = false;
        public boolean peek = false;
        public Color.Override color = Color.Override.INHERIT;
        public int customColor = 0xFFFFFF;
    }

    public static class Miscellaneous {
        public Compass compass = new Compass();
        public boolean forceWaypoints = false;
        public boolean hideOffline = false;
        public boolean animations = true;

        public static class Compass {
            public boolean enabled = false;
            public boolean highlightNorth = true;
            public boolean ordinal = false;
        }
    }

    public void sanitize() {
        if (general == null) general = new General();
        if (general.styling == null) general.styling = new General.Styling();
        if (general.styling.playerFaces == null) general.styling.playerFaces = new General.Styling.PlayerFaces();
        if (general.styling.playerFaces.outline == null) general.styling.playerFaces.outline = new General.Styling.PlayerFaces.Outline();
        if (peek == null) peek = new Peek();
        if (peek.labels == null) peek.labels = new Peek.Labels();
        if (miscellaneous == null) miscellaneous = new Miscellaneous();
        if (miscellaneous.compass == null) miscellaneous.compass = new Miscellaneous.Compass();
        if (overrides == null) overrides = new ArrayList<>();

        General.Styling s = general.styling;
        s.inset = clamp(s.inset, 0, MAX_INSET);
        if (s.color == null) s.color = Color.Waypoint.WAYPOINT;

        General.Styling.PlayerFaces.Outline o = s.playerFaces.outline;
        if (o.style == null) o.style = Style.Outline.BORDER;
        if (o.color == null) o.color = Color.Outline.WAYPOINT;
        o.customColor &= RGB_MASK;

        peek.focalAngle = clamp(peek.focalAngle, 0, 360);
        if (peek.key == null || peek.key.isBlank()) peek.key = NO_KEY;

        Peek.Labels l = peek.labels;
        if (l.color == null) l.color = Color.Label.INHERIT;
        l.customColor &= RGB_MASK;

        Set<String> seen = new HashSet<>();
        overrides.removeIf(e -> e == null || e.name == null || e.name.isBlank()
                || !seen.add(normalize(e.name)));

        overrideCache = new HashMap<>();
        for (PlayerOverride e : overrides) {
            e.name = e.name.trim();
            if (e.color == null) e.color = Color.Override.INHERIT;
            e.customColor &= RGB_MASK;
            overrideCache.put(normalize(e.name), e);
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String normalize(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    public PlayerOverride overrideFor(String player) {
        return player == null ? null : overrideCache.get(normalize(player));
    }
}