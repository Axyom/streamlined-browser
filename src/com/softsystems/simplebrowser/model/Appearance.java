package com.softsystems.simplebrowser.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How the sidebar's rows look: an icon of the user's choice per row, and a colour per collection.
 * Rows are named by their sidebar node id. Icons are paths of Bitwig's own icons (under its
 * resources/icons folder, e.g. "browser/device_instrument.svg"); colours are names of Bitwig's
 * theme colours (e.g. "Panel Red"), so a theme that changes them changes the sidebar too.
 * Plain Java: AppearanceStore keeps it as JSON in the mod's data folder.
 */
public final class Appearance {
    public static final int VERSION = 1;

    /** One of Bitwig's icons, with the name the icon menu shows and the sub-menu it is in. */
    public record Icon(String path, String label, String group) {
    }

    /** The Icon menu's sub-menus, in order. */
    public static final List<String> ICON_GROUPS = List.of("Devices", "Sounds", "Clips and music", "Organise", "Places");

    /** One of Bitwig's theme colours, with the name the colour menu shows. */
    public record Colour(String theme, String label) {
    }

    /** The icons the Icon menu offers, all from Bitwig's browser set (same size and style). */
    public static final List<Icon> ICONS = List.of(
            new Icon("browser/device_instrument.svg", "Instrument", "Devices"),
            new Icon("browser/device_audio.svg", "Audio effect", "Devices"),
            new Icon("browser/device_note.svg", "Note effect", "Devices"),
            new Icon("browser/device_plugin.svg", "Plug-in", "Devices"),
            new Icon("browser/device_drum_machine.svg", "Drum machine", "Devices"),
            new Icon("browser/device_container.svg", "Container", "Devices"),
            new Icon("browser/device_spectral.svg", "Spectral", "Devices"),
            new Icon("browser/the_grid.svg", "The Grid", "Devices"),
            new Icon("browser/modulator_lfo.svg", "LFO", "Devices"),
            new Icon("browser/modulator_envelope.svg", "Envelope", "Devices"),
            new Icon("browser/kind_preset.svg", "Preset", "Sounds"),
            new Icon("browser/device_preset.svg", "Device preset", "Sounds"),
            new Icon("browser/multisample.svg", "Multisample", "Sounds"),
            new Icon("browser/wavetable.svg", "Wavetable", "Sounds"),
            new Icon("browser/audio_file.svg", "Sample", "Sounds"),
            new Icon("browser/audio_loop.svg", "Loop", "Sounds"),
            new Icon("browser/audio_one_shot.svg", "One-shot", "Sounds"),
            new Icon("browser/audio_sound_fx.svg", "Sound effect", "Sounds"),
            new Icon("browser/impulse.svg", "Impulse", "Sounds"),
            new Icon("browser/kind_clip.svg", "Clip", "Clips and music"),
            new Icon("browser/note_clip.svg", "Note clip", "Clips and music"),
            new Icon("browser/audio_clip.svg", "Audio clip", "Clips and music"),
            new Icon("browser/MIDI_file.svg", "MIDI file", "Clips and music"),
            new Icon("browser/music.svg", "Music", "Clips and music"),
            new Icon("browser/scale.svg", "Scale", "Clips and music"),
            new Icon("browser/curve.svg", "Curve", "Clips and music"),
            new Icon("browser/favorite.svg", "Favourite", "Organise"),
            new Icon("browser/tag.svg", "Tag", "Organise"),
            new Icon("browser/genre.svg", "Genre", "Organise"),
            new Icon("browser/user_collection.svg", "Collection", "Organise"),
            new Icon("browser/smart_collection.svg", "Smart collection", "Organise"),
            new Icon("browser/folder_closed.svg", "Folder", "Places"),
            new Icon("browser/location.svg", "Location", "Places"),
            new Icon("browser/hard_disk.svg", "Disk", "Places"),
            new Icon("browser/computer.svg", "Computer", "Places"),
            new Icon("browser/home.svg", "Home", "Places"),
            new Icon("browser/user_library.svg", "User library", "Places"),
            new Icon("browser/factory_library.svg", "Factory library", "Places"),
            new Icon("browser/package.svg", "Package", "Organise"),
            new Icon("browser/vendor.svg", "Vendor", "Organise"),
            new Icon("browser/creator.svg", "Creator", "Organise"),
            new Icon("browser/document.svg", "Document", "Places"),
            new Icon("browser/template.svg", "Template", "Places"));

    /** The colours a collection can have: Bitwig's panel colours. */
    public static final List<Colour> COLOURS = List.of(
            new Colour("Panel Red", "Red"),
            new Colour("Panel Orange", "Orange"),
            new Colour("Panel Yellow", "Yellow"),
            new Colour("Panel Lime", "Lime"),
            new Colour("Panel Green", "Green"),
            new Colour("Panel Mint", "Mint"),
            new Colour("Panel Turquoise", "Turquoise"),
            new Colour("Panel Blue", "Blue"),
            new Colour("Panel Purple", "Purple"));

    private final Map<String, String> icons = new LinkedHashMap<>();
    private final Map<String, String> colours = new LinkedHashMap<>();

    /**
     * The icon a row shows by default, or null for none. Categories by kind, places as locations
     * (the project as a document), folders inside them as folders, the New collection row as add.
     */
    public static String defaultIcon(String nodeId) {
        if (nodeId == null) return null;
        if (nodeId.startsWith("cat:")) {
            if (nodeId.indexOf('/') >= 0) return null; // a category's group
            Category c = Category.ofNode(nodeId);
            if (c == null) return null;
            return switch (c) {
                case INSTRUMENTS -> "browser/device_instrument.svg";
                case AUDIO_FX -> "browser/device_audio.svg";
                case NOTE_FX -> "browser/device_note.svg";
                case PLUGINS -> "browser/device_plugin.svg";
                case PRESETS -> "browser/kind_preset.svg";
                case SAMPLES -> "browser/audio_file.svg";
                case CLIPS -> "browser/kind_clip.svg";
            };
        }
        if (nodeId.equals("act:new-collection")) return "add.svg";
        return null;
    }

    /** The icon the user chose for a row, or null. */
    public String icon(String nodeId) {
        return icons.get(nodeId);
    }

    /** The icon a row shows: the user's, else the default; null for none. */
    public String iconOrDefault(String nodeId) {
        String chosen = icons.get(nodeId);
        return chosen != null ? chosen : defaultIcon(nodeId);
    }

    /** Sets a row's icon; null goes back to the default. True if it changed. */
    public boolean setIcon(String nodeId, String path) {
        if (nodeId == null) return false;
        String before = path == null || path.isBlank() ? icons.remove(nodeId) : icons.put(nodeId, path);
        return !java.util.Objects.equals(before, path == null || path.isBlank() ? null : path);
    }

    /** The theme colour name a row has, or null. */
    public String colour(String nodeId) {
        return colours.get(nodeId);
    }

    /** Sets a row's colour (a theme colour name); null takes it away. True if it changed. */
    public boolean setColour(String nodeId, String theme) {
        if (nodeId == null) return false;
        String before = theme == null || theme.isBlank() ? colours.remove(nodeId) : colours.put(nodeId, theme);
        return !java.util.Objects.equals(before, theme == null || theme.isBlank() ? null : theme);
    }

    /** Forgets everything about a row (a deleted collection). True if there was anything. */
    public boolean forget(String nodeId) {
        boolean had = icons.remove(nodeId) != null;
        return colours.remove(nodeId) != null || had;
    }

    /** The label of an icon path in the menu, or null when it isn't one of {@link #ICONS}. */
    public static String iconLabel(String path) {
        for (Icon i : ICONS) if (i.path().equals(path)) return i.label();
        return null;
    }

    public String toJson() {
        Map<String, Object> top = new LinkedHashMap<>();
        top.put("version", VERSION);
        top.put("icons", new LinkedHashMap<>(icons));
        top.put("colours", new LinkedHashMap<>(colours));
        return Json.write(top);
    }

    /** Reads what toJson wrote; entries that can't be read are skipped. */
    public static Appearance fromJson(String text) {
        Object parsed = Json.parse(text);
        if (!(parsed instanceof Map<?, ?> top)) throw new IllegalArgumentException("not an appearance file");
        Appearance a = new Appearance();
        copy(top.get("icons"), a.icons);
        copy(top.get("colours"), a.colours);
        return a;
    }

    private static void copy(Object from, Map<String, String> to) {
        if (!(from instanceof Map<?, ?> m)) return;
        for (Map.Entry<?, ?> e : m.entrySet()) {
            if (e.getKey() instanceof String k && !k.isEmpty() && e.getValue() instanceof String v && !v.isBlank()) to.put(k, v);
        }
    }
}
