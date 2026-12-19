package dev.liqw.locatorborder.config;

import com.mojang.blaze3d.platform.InputConstants;
import dev.liqw.locatorborder.LocatorBorder;
import dev.liqw.locatorborder.config.LocatorBorderConfig.*;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.api.Requirement;
import me.shedaniel.clothconfig2.gui.entries.*;
import me.shedaniel.clothconfig2.impl.builders.BooleanToggleBuilder;
import me.shedaniel.clothconfig2.impl.builders.ColorFieldBuilder;
import me.shedaniel.clothconfig2.impl.builders.EnumSelectorBuilder;
import me.shedaniel.clothconfig2.impl.builders.FloatFieldBuilder;
import me.shedaniel.clothconfig2.impl.builders.IntFieldBuilder;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

public final class ScreenFactory {
    private static final String TRANSLATION_PREFIX = LocatorBorder.MOD_ID + ".config.";
    private static final PlayerOverride DEFAULT_OVERRIDE = new PlayerOverride();

    private ScreenFactory() {}

    public static Screen create(Screen parent) {
        LocatorBorderConfig config = LocatorBorder.getConfig();
        LocatorBorderConfig defaults = LocatorBorderConfig.DEFAULTS;

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(text("title"))
                .setTransparentBackground(true)
                .setSavingRunnable(ConfigManager::save);
        ConfigEntryBuilder entries = builder.entryBuilder();

        Category.general(builder.getOrCreateCategory(text("category.general")), entries, config.general, defaults.general);
        Category.peek(builder.getOrCreateCategory(text("category.peek")), entries, config.peek, defaults.peek);
        Category.overrides(builder.getOrCreateCategory(text("category.overrides")), entries, config);
        Category.miscellaneous(builder.getOrCreateCategory(text("category.miscellaneous")), entries, config.miscellaneous, defaults.miscellaneous);

        return builder.build();
    }

    private static final class Category {
        private Category() {}

        static void general(ConfigCategory category, ConfigEntryBuilder entries, General general, General defaults) {
            BooleanListEntry facesEnabled = booleanToggle(entries, "styling.playerFaces.enabled", general.styling.playerFaces.enabled, defaults.styling.playerFaces.enabled, value -> general.styling.playerFaces.enabled = value)
                    .setTooltip(text("styling.playerFaces.enabled.tooltip"))
                    .build();

            EnumListEntry<Style.Outline> outlineStyle = enumSelector(entries, "styling.playerFaces.outline.style", Style.Outline.class, general.styling.playerFaces.outline.style, defaults.styling.playerFaces.outline.style, value -> general.styling.playerFaces.outline.style = value)
                    .setRequirement(Requirement.isTrue(facesEnabled))
                    .build();
            Requirement whenStyleIsBorder = Requirement.isValue(outlineStyle, Style.Outline.BORDER);

            EnumListEntry<Color.Outline> outlineColor = enumSelector(entries, "styling.playerFaces.outline.color", Color.Outline.class, general.styling.playerFaces.outline.color, defaults.styling.playerFaces.outline.color, value -> general.styling.playerFaces.outline.color = value)
                    .setRequirement(Requirement.isTrue(facesEnabled))
                    .setDisplayRequirement(whenStyleIsBorder)
                    .build();

            category.addEntry(booleanToggle(entries, "enabled", general.enabled, defaults.enabled, value -> general.enabled = value)
                    .setYesNoTextSupplier(enabled -> text(enabled ? "enabled.state.enabled" : "enabled.state.disabled"))
                    .setTooltip(text("enabled.tooltip"))
                    .build());

            category.addEntry(subCategory(entries, "styling", true,
                    intField(entries, "styling.inset", general.styling.inset, defaults.styling.inset, value -> general.styling.inset = value)
                            .setMin(0)
                            .setMax(LocatorBorderConfig.MAX_INSET)
                            .setTooltip(text("styling.inset.tooltip"))
                            .build(),
                    enumSelector(entries, "styling.color", Color.Waypoint.class, general.styling.color, defaults.styling.color, value -> general.styling.color = value)
                            .setRequirement(Requirement.isFalse(facesEnabled))
                            .build(),
                    subCategory(entries, "styling.playerFaces", true,
                            facesEnabled,
                            booleanToggle(entries, "styling.playerFaces.distanceScale", general.styling.playerFaces.distanceScale, defaults.styling.playerFaces.distanceScale, value -> general.styling.playerFaces.distanceScale = value)
                                    .setTooltip(text("styling.playerFaces.distanceScale.tooltip"))
                                    .setRequirement(Requirement.isTrue(facesEnabled))
                                    .build(),
                            subCategory(entries, "styling.playerFaces.outline", true,
                                    outlineStyle,
                                    outlineColor,
                                    colorPicker(entries, "styling.playerFaces.outline.color.custom", general.styling.playerFaces.outline.customColor, defaults.styling.playerFaces.outline.customColor, value -> general.styling.playerFaces.outline.customColor = value)
                                            .setRequirement(Requirement.isTrue(facesEnabled))
                                            .setDisplayRequirement(Requirement.all(whenStyleIsBorder, Requirement.isValue(outlineColor, Color.Outline.CUSTOM)))
                                            .build()
                            ).build()
                    ).build()
            ).build());
        }

        static void peek(ConfigCategory category, ConfigEntryBuilder entries, Peek peek, Peek defaults) {
            BooleanListEntry hover = booleanToggle(entries, "peek.hover", peek.hover, defaults.hover, value -> peek.hover = value).build();
            BooleanListEntry focal = booleanToggle(entries, "peek.focal", peek.focal, defaults.focal, value -> peek.focal = value).build();
            BooleanListEntry keybind = booleanToggle(entries, "peek.keybind", peek.keybind, defaults.keybind, value -> peek.keybind = value).build();
            EnumListEntry<Color.Label> labelColor = enumSelector(entries, "peek.labels.color", Color.Label.class, peek.labels.color, defaults.labels.color, value -> peek.labels.color = value)
                    .build();

            category.addEntry(hover);

            category.addEntry(focal);
            category.addEntry(entries.startIntSlider(text("peek.focal.angle"), peek.focalAngle, 0, 360)
                    .setDefaultValue(defaults.focalAngle)
                    .setTextGetter(degrees -> Component.literal(degrees + "\u00B0"))
                    .setSaveConsumer(value -> peek.focalAngle = value)
                    .setDisplayRequirement(Requirement.isTrue(focal))
                    .build());

            category.addEntry(keybind);
            category.addEntry(entries.startKeyCodeField(text("peek.keybind.key"), parseKey(peek.key))
                    .setDefaultValue(InputConstants.UNKNOWN)
                    .setKeySaveConsumer(key -> peek.key = key.getName())
                    .setDisplayRequirement(Requirement.isTrue(keybind))
                    .build());

            category.addEntry(subCategory(entries, "peek.styling", true,
                    intField(entries, "peek.styling.inset", peek.styling.inset, defaults.styling.inset, value -> peek.styling.inset = value)
                            .setTooltip(text("peek.styling.inset.tooltip"))
                            .build(),
                    floatField(entries, "peek.styling.scale", peek.styling.scale, defaults.styling.scale, value -> peek.styling.scale = value)
                            .setTooltip(text("peek.styling.scale.tooltip"))
                            .build()
                )
                    .setDisplayRequirement(Requirement.any(Requirement.isTrue(hover), Requirement.isTrue(focal), Requirement.isTrue(keybind))).build());

            category.addEntry(subCategory(entries, "peek.labels", true,
                    booleanToggle(entries, "peek.labels.names", peek.labels.playerNames, defaults.labels.playerNames, value -> peek.labels.playerNames = value)
                            .build(),
                    labelColor,
                    colorPicker(entries, "peek.labels.color.custom", peek.labels.customColor, defaults.labels.customColor, value -> peek.labels.customColor = value)
                            .setDisplayRequirement(Requirement.isValue(labelColor, Color.Label.CUSTOM))
                            .build(),
                    booleanToggle(entries, "peek.labels.distance", peek.labels.distance, defaults.labels.distance, value -> peek.labels.distance = value)
                            .setTooltip(text("peek.labels.distance.tooltip"))
                            .build()
            ).build());
        }

        static void overrides(ConfigCategory category, ConfigEntryBuilder entries, LocatorBorderConfig config) {
            category.addEntry(new NestedListListEntry<PlayerOverride, MultiElementListEntry<PlayerOverride>>(
                    text("overrides"),
                    config.overrides,
                    true,
                    Optional::empty,
                    newList -> config.overrides = new ArrayList<>(newList),
                    ArrayList::new,
                    Component.translatable("text.cloth-config.reset_value"),
                    true,
                    false,
                    (existing, parentList) -> {
                        PlayerOverride playerOverride = existing == null ? new PlayerOverride() : existing;

                        EnumListEntry<Color.Override> overrideColor = enumSelector(entries, "overrides.entry.color", Color.Override.class, playerOverride.color, DEFAULT_OVERRIDE.color, value -> playerOverride.color = value)
                                .build();

                        Component title = playerOverride.name == null || playerOverride.name.isBlank()
                                ? text("overrides.entry")
                                : Component.literal(playerOverride.name);

                        return new MultiElementListEntry<>(title, playerOverride, List.<AbstractConfigListEntry<?>>of(
                                entries.startStrField(text("overrides.entry.name"), playerOverride.name == null ? "" : playerOverride.name)
                                        .setDefaultValue("")
                                        .setErrorSupplier(name -> name.isBlank()
                                                ? Optional.of(text("overrides.entry.name.empty"))
                                                : Optional.empty())
                                        .setSaveConsumer(name -> playerOverride.name = name.trim())
                                        .build(),
                                booleanToggle(entries, "overrides.entry.hide", playerOverride.hide, DEFAULT_OVERRIDE.hide, value -> playerOverride.hide = value)
                                        .build(),
                                booleanToggle(entries, "overrides.entry.peek", playerOverride.peek, DEFAULT_OVERRIDE.peek, value -> playerOverride.peek = value)
                                        .build(),
                                overrideColor,
                                colorPicker(entries, "overrides.entry.color.custom", playerOverride.customColor, DEFAULT_OVERRIDE.customColor, value -> playerOverride.customColor = value)
                                        .setDisplayRequirement(Requirement.isValue(overrideColor, Color.Override.CUSTOM))
                                        .build()
                        ), true);
                    }));
        }

        static void miscellaneous(ConfigCategory category, ConfigEntryBuilder entries, Miscellaneous miscellaneous, Miscellaneous defaults) {
            BooleanListEntry compassEnabled = booleanToggle(entries, "miscellaneous.compass.enabled", miscellaneous.compass.enabled, defaults.compass.enabled, value -> miscellaneous.compass.enabled = value)
                    .setTooltip(text("miscellaneous.compass.enabled.tooltip"))
                    .build();
            Requirement whenCompassEnabled = Requirement.isTrue(compassEnabled);

            BooleanListEntry forceWaypoints = booleanToggle(entries, "miscellaneous.forceWaypoints", miscellaneous.forceWaypoints, defaults.forceWaypoints, value -> miscellaneous.forceWaypoints = value)
                    .setTooltip(text("miscellaneous.forceWaypoints.tooltip.0"), text("miscellaneous.forceWaypoints.tooltip.1"))
                    .build();

            category.addEntry(subCategory(entries, "miscellaneous.compass", false,
                    compassEnabled,
                    booleanToggle(entries, "miscellaneous.compass.highlight", miscellaneous.compass.highlightNorth, defaults.compass.highlightNorth, value -> miscellaneous.compass.highlightNorth = value)
                            .setRequirement(whenCompassEnabled)
                            .build(),
                    booleanToggle(entries, "miscellaneous.compass.ordinal", miscellaneous.compass.ordinal, defaults.compass.ordinal, value -> miscellaneous.compass.ordinal = value)
                            .setTooltip(text("miscellaneous.compass.ordinal.tooltip"))
                            .setRequirement(whenCompassEnabled)
                            .build()
            ).build());

            category.addEntry(forceWaypoints);

            category.addEntry(booleanToggle(entries, "miscellaneous.hideOffline", miscellaneous.hideOffline, defaults.hideOffline, value -> miscellaneous.hideOffline = value)
                    .setTooltip(text("miscellaneous.hideOffline.tooltip.0"), text("miscellaneous.hideOffline.tooltip.1"))
                    .setDisplayRequirement(Requirement.isTrue(forceWaypoints))
                    .build());

            category.addEntry(booleanToggle(entries, "miscellaneous.animations", miscellaneous.animations, defaults.animations, value -> miscellaneous.animations = value)
                    .build());
        }
    }

    private static SubCategoryBuilder subCategory(ConfigEntryBuilder entries, String key, boolean expanded, AbstractConfigListEntry<?>... children) {
        SubCategoryBuilder subCategory = entries.startSubCategory(text(key));
        for (AbstractConfigListEntry<?> child : children) {
            subCategory.add(child);
        }
        subCategory.setExpanded(expanded);
        return subCategory;
    }

    private static BooleanToggleBuilder booleanToggle(ConfigEntryBuilder entries, String key, boolean currentValue, boolean defaultValue, Consumer<Boolean> onSave) {
        return entries.startBooleanToggle(text(key), currentValue)
                .setDefaultValue(defaultValue)
                .setSaveConsumer(onSave);
    }

    private static IntFieldBuilder intField(ConfigEntryBuilder entries, String key, int currentValue, int defaultValue, Consumer<Integer> onSave) {
        return entries.startIntField(text(key), currentValue)
                .setDefaultValue(defaultValue)
                .setSaveConsumer(onSave);
    }

    private static FloatFieldBuilder floatField(ConfigEntryBuilder entries, String key, float currentValue, float defaultValue, Consumer<Float> onSave) {
        return entries.startFloatField(text(key), currentValue)
                .setDefaultValue(defaultValue)
                .setSaveConsumer(onSave);
    }

    private static <E extends Enum<E>> EnumSelectorBuilder<E> enumSelector(ConfigEntryBuilder entries, String key, Class<E> enumType, E currentValue, E defaultValue, Consumer<E> onSave) {
        return entries.startEnumSelector(text(key), enumType, currentValue)
                .setDefaultValue(defaultValue)
                .setSaveConsumer(onSave)
                .setEnumNameProvider(ScreenFactory::enumLabel);
    }

    private static ColorFieldBuilder colorPicker(ConfigEntryBuilder entries, String key, int currentValue, int defaultValue, Consumer<Integer> onSave) {
        return entries.startColorField(text(key), currentValue)
                .setAlphaMode(false)
                .setDefaultValue(defaultValue)
                .setSaveConsumer(onSave);
    }

    private static Component text(String key) {
        return Component.translatable(TRANSLATION_PREFIX + key);
    }

    private static Component enumLabel(Enum<?> constant) {
        Class<?> enumType = constant.getDeclaringClass();

        return Component.translatable(TRANSLATION_PREFIX + "enum."
                + enumType.getEnclosingClass().getSimpleName().toLowerCase(Locale.ROOT) + "."
                + enumType.getSimpleName().toLowerCase(Locale.ROOT) + "."
                + constant.name().toLowerCase(Locale.ROOT));
    }

    private static InputConstants.Key parseKey(String name) {
        try {
            return InputConstants.getKey(name);
        } catch (IllegalArgumentException e) {
            return InputConstants.UNKNOWN;
        }
    }
}