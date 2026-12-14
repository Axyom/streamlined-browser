package com.softsystems.simplebrowser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The mod's own files in its data folder (the "data" resource, which BML preserves across
 * updates). Writing goes through a temporary file and an atomic move. A file that can't be read
 * is never written over: the first save moves it aside as <name>.unreadable-<time>.json, and the
 * log says so. UI thread only.
 */
final class DataFiles {
    private static final Set<String> UNREADABLE = new HashSet<>();

    private DataFiles() {
    }

    private static Path file(String name) {
        return SimpleBrowser.MOD.resource("data").resolve(name);
    }

    /** Reads a file with {@code parse}; {@code empty} when it doesn't exist or can't be read. */
    static <T> T read(String name, Function<String, T> parse, Supplier<T> empty) {
        Path f = null;
        try {
            f = file(name);
            if (!Files.exists(f)) return empty.get();
            T value = parse.apply(Files.readString(f));
            SimpleBrowser.MOD.log("read " + f);
            return value;
        } catch (Throwable t) {
            UNREADABLE.add(name);
            SimpleBrowser.MOD.log("couldn't read " + f + "; it is kept, and moved aside on the first save", t);
            return empty.get();
        }
    }

    static void write(String name, String text) {
        try {
            Path f = file(name);
            Files.createDirectories(f.getParent());
            if (UNREADABLE.remove(name) && Files.exists(f)) {
                String base = name.endsWith(".json") ? name.substring(0, name.length() - 5) : name;
                Path aside = f.resolveSibling(base + ".unreadable-" + System.currentTimeMillis() + ".json");
                Files.move(f, aside);
                SimpleBrowser.MOD.log("the unreadable " + name + " was moved to " + aside);
            }
            Path tmp = f.resolveSibling(name + ".tmp");
            Files.writeString(tmp, text);
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("saving " + name + " failed", t);
        }
    }
}
