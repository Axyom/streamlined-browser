package com.softsystems.simplebrowser.model;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import bml.browser.IndexHit;

/**
 * The user's collections: named, nested without limit, each holding library items. An item is
 * kept with every field Bitwig's library gave for it, so a collection lists, previews and inserts
 * without asking the library again. Items are told apart by their library key.
 *
 * Shown in the list, a collection is its own items, then each collection inside it (at any
 * depth) as a group of its own, titled by its path from the shown one.
 *
 * Plain Java: CollectionStore reads and writes it as JSON in the mod's data folder.
 */
public final class Collections {
    /** The file format this code writes. */
    public static final int VERSION = 1;
    /** The number keys 1–9 add to the first nine top-level collections. */
    public static final int SLOTS = 9;
    /** Between the parts of a collection's path. */
    public static final String PATH = "  ›  ";

    /** One collection; change it only through Collections. */
    public static final class Collection {
        private final String id;
        private String name;
        private Collection parent;
        private final List<Collection> children = new ArrayList<>();
        private final List<IndexHit> items = new ArrayList<>();

        private Collection(String id, String name) {
            this.id = id;
            this.name = name;
        }

        public String id() {
            return id;
        }

        public String name() {
            return name;
        }

        public Collection parent() {
            return parent;
        }

        public List<Collection> children() {
            return java.util.Collections.unmodifiableList(children);
        }

        public List<IndexHit> items() {
            return java.util.Collections.unmodifiableList(items);
        }
    }

    private final List<Collection> roots = new ArrayList<>();
    private final Map<String, Collection> byId = new HashMap<>();
    private int nextId = 1;

    public List<Collection> roots() {
        return java.util.Collections.unmodifiableList(roots);
    }

    /** The collection with this id, or null. */
    public Collection get(String id) {
        return id == null ? null : byId.get(id);
    }

    /** Every collection, parents before their children, in order: for menus. */
    public List<Collection> all() {
        List<Collection> out = new ArrayList<>();
        for (Collection c : roots) walk(c, out);
        return out;
    }

    private static void walk(Collection c, List<Collection> out) {
        out.add(c);
        for (Collection child : c.children) walk(child, out);
    }

    /** How deep a collection is: 0 at the top. */
    public static int depth(Collection c) {
        int d = 0;
        for (Collection p = c.parent; p != null; p = p.parent) d++;
        return d;
    }

    /** The first nine top-level collections, which the keys 1–9 add to. */
    public List<Collection> slots() {
        return roots.subList(0, Math.min(SLOTS, roots.size()));
    }

    /** The slot (1–9) of a collection, or 0 if it has none. */
    public int slotOf(String id) {
        List<Collection> slots = slots();
        for (int i = 0; i < slots.size(); i++) if (slots.get(i).id.equals(id)) return i + 1;
        return 0;
    }

    /**
     * Makes a collection inside {@code parentId} (null: at the top level), last among its
     * siblings. Returns null for a blank name or an unknown parent.
     */
    public Collection create(String parentId, String name) {
        String clean = clean(name);
        if (clean == null) return null;
        Collection parent = parentId == null ? null : byId.get(parentId);
        if (parentId != null && parent == null) return null;
        Collection c = new Collection("c" + nextId++, clean);
        attach(c, parent);
        return c;
    }

    private void attach(Collection c, Collection parent) {
        c.parent = parent;
        (parent == null ? roots : parent.children).add(c);
        byId.put(c.id, c);
    }

    /** Renames a collection; false for a blank name or an unknown id. */
    public boolean rename(String id, String name) {
        Collection c = byId.get(id);
        String clean = clean(name);
        if (c == null || clean == null) return false;
        c.name = clean;
        return true;
    }

    /** Deletes a collection and everything in it. */
    public boolean delete(String id) {
        Collection c = byId.get(id);
        if (c == null) return false;
        (c.parent == null ? roots : c.parent.children).remove(c);
        forget(c);
        return true;
    }

    private void forget(Collection c) {
        byId.remove(c.id);
        for (Collection child : c.children) forget(child);
    }

    public boolean contains(String id, IndexHit hit) {
        Collection c = byId.get(id);
        return c != null && indexOf(c, hit) >= 0;
    }

    /** Adds an item to a collection; false if it is there already (or the id is unknown). */
    public boolean add(String id, IndexHit hit) {
        Collection c = byId.get(id);
        if (c == null || hit == null || indexOf(c, hit) >= 0) return false;
        c.items.add(hit);
        return true;
    }

    public boolean remove(String id, IndexHit hit) {
        Collection c = byId.get(id);
        int at = c == null ? -1 : indexOf(c, hit);
        if (at < 0) return false;
        c.items.remove(at);
        return true;
    }

    /** Adds the item, or removes it if it is there; true if it is in the collection afterwards. */
    public boolean toggle(String id, IndexHit hit) {
        if (contains(id, hit)) {
            remove(id, hit);
            return false;
        }
        return add(id, hit);
    }

    private static int indexOf(Collection c, IndexHit hit) {
        String key = CompleteListing.key(hit);
        for (int i = 0; i < c.items.size(); i++) if (CompleteListing.key(c.items.get(i)).equals(key)) return i;
        return -1;
    }

    /** The items in a collection and in every collection inside it. */
    public int count(String id) {
        Collection c = byId.get(id);
        if (c == null) return 0;
        int n = c.items.size();
        for (Collection child : c.children) n += count(child.id);
        return n;
    }

    /** "Drums  ›  Kicks": the names from the top level down. */
    public String path(String id) {
        Collection c = byId.get(id);
        if (c == null) return "";
        return c.parent == null ? c.name : path(c.parent.id) + PATH + c.name;
    }

    /**
     * What the list shows for a collection: its own items, titled by its name, then the items of
     * each collection inside it, at any depth, titled by the path from the shown one. Collections
     * without items of their own are left out.
     */
    public List<Group> groups(String id) {
        Collection c = byId.get(id);
        List<Group> out = new ArrayList<>();
        if (c == null) return out;
        if (!c.items.isEmpty()) out.add(new Group(c.name, new ArrayList<>(c.items)));
        for (Collection child : c.children) groupsBelow(child, child.name, out);
        return out;
    }

    /** For each group of {@link #groups}, by title: the id of the collection it lists. */
    public Map<String, String> groupOwners(String id) {
        Map<String, String> out = new LinkedHashMap<>();
        Collection c = byId.get(id);
        if (c == null) return out;
        if (!c.items.isEmpty()) out.put(c.name, c.id);
        for (Collection child : c.children) ownersBelow(child, child.name, out);
        return out;
    }

    private static void ownersBelow(Collection c, String title, Map<String, String> out) {
        if (!c.items.isEmpty()) out.putIfAbsent(title, c.id);
        for (Collection child : c.children) ownersBelow(child, title + PATH + child.name, out);
    }

    private static void groupsBelow(Collection c, String title, List<Group> out) {
        if (!c.items.isEmpty()) out.add(new Group(title, new ArrayList<>(c.items)));
        for (Collection child : c.children) groupsBelow(child, title + PATH + child.name, out);
    }

    private static String clean(String name) {
        if (name == null) return null;
        String s = name.strip().replaceAll("\\s+", " ");
        return s.isEmpty() ? null : s;
    }

    // ---------- JSON ----------

    /** The collections as the JSON the store writes. */
    public String toJson() {
        Map<String, Object> top = new LinkedHashMap<>();
        top.put("version", VERSION);
        top.put("next", nextId);
        List<Object> list = new ArrayList<>();
        for (Collection c : roots) list.add(toMap(c));
        top.put("collections", list);
        return Json.write(top);
    }

    private static Map<String, Object> toMap(Collection c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.id);
        m.put("name", c.name);
        List<Object> items = new ArrayList<>();
        for (IndexHit h : c.items) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", h.name());
            item.put("kind", h.kind());
            item.put("key", h.key());
            item.put("file", h.file() == null ? null : h.file().getPath());
            item.put("vendor", h.vendor());
            item.put("category", h.category());
            item.put("format", h.format());
            item.put("deviceType", h.deviceType());
            items.add(item);
        }
        m.put("items", items);
        List<Object> children = new ArrayList<>();
        for (Collection child : c.children) children.add(toMap(child));
        m.put("children", children);
        return m;
    }

    /**
     * Reads collections from the store's JSON. Unknown fields are ignored; a collection or item
     * that can't be read is skipped, so one bad entry doesn't lose the rest. Throws
     * IllegalArgumentException if the text isn't JSON of this shape at all.
     */
    public static Collections fromJson(String text) {
        Object parsed = Json.parse(text);
        if (!(parsed instanceof Map<?, ?> top) || !(top.get("collections") instanceof List<?> list)) {
            throw new IllegalArgumentException("not a collections file");
        }
        Collections out = new Collections();
        for (Object o : list) out.read(o, null);
        int highest = 0;
        for (String id : out.byId.keySet()) highest = Math.max(highest, number(id));
        out.nextId = Math.max(highest + 1, top.get("next") instanceof Number n ? n.intValue() : 1);
        return out;
    }

    private void read(Object o, Collection parent) {
        if (!(o instanceof Map<?, ?> m)) return;
        String id = text(m.get("id"));
        String name = clean(text(m.get("name")));
        if (id.isEmpty() || name == null || byId.containsKey(id)) return;
        Collection c = new Collection(id, name);
        attach(c, parent);
        if (m.get("items") instanceof List<?> items) {
            for (Object i : items) {
                if (!(i instanceof Map<?, ?> item)) continue;
                String itemName = text(item.get("name"));
                String key = text(item.get("key"));
                String file = text(item.get("file"));
                if (itemName.isEmpty() && key.isEmpty()) continue;
                IndexHit hit = new IndexHit(file.isEmpty() ? null : new File(file), itemName, text(item.get("kind")), key,
                        text(item.get("vendor")), text(item.get("category")), text(item.get("format")), text(item.get("deviceType")));
                if (indexOf(c, hit) < 0) c.items.add(hit);
            }
        }
        if (m.get("children") instanceof List<?> children) for (Object child : children) read(child, c);
    }

    private static String text(Object o) {
        return o instanceof String s ? s : "";
    }

    private static int number(String id) {
        try {
            return id.startsWith("c") ? Integer.parseInt(id.substring(1)) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
