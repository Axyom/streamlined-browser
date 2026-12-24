package com.softsystems.simplebrowser.model;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import bml.browser.IndexHit;

/** Tests of the Bitwig-free model. Run by tools/test-mod.sh; prints TESTS_OK or throws. */
public final class ModelTest {
    private static int checks;

    public static void main(String[] args) {
        grouping();
        formats();
        categories();
        rows();
        sideTree();
        search();
        completeListing();
        json();
        collections();
        sideTreeRebuild();
        listOptions();
        history();
        names();
        folders();
        appearance();
        System.out.println("TESTS_OK checks=" + checks);
    }

    static IndexHit plugin(String name, String vendor, String type, String format) {
        return new IndexHit(new File("/p/" + name + "." + format), name, "plugins", "/p/" + name + "#" + format, vendor, "", format, type);
    }

    static IndexHit device(String name, String category, String type) {
        return new IndexHit(null, name, "devices", "device:" + name, "", category, "", type);
    }

    static IndexHit sample(String path) {
        return new IndexHit(new File(path), new File(path).getName(), "samples", path, "", "", "", "");
    }

    static void grouping() {
        List<IndexHit> hits = List.of(plugin("Pro-Q 3", "FabFilter", "audio", "vst3"), plugin("Diva", "u-he", "instrument", "clap"),
                plugin("Pro-C 2", "fabfilter", "audio", "vst3"), plugin("Mystery", "", "audio", "vst2"), plugin("Zebra", "u-he", "instrument", "vst3"));
        List<Group> g = Grouping.group(hits, Grouping::byVendor);
        eq(List.of("FabFilter", "u-he", "Other"), titles(g), "vendors sort ignoring case, merge case variants, unknown last");
        eq(List.of("Pro-C 2", "Pro-Q 3"), names(g.get(0)), "items sort by name");
        eq(List.of("Diva", "Zebra"), names(g.get(1)), "u-he items");
        eq("Audio FX", Grouping.byDeviceType(hits.get(0)), "device type audio");
        eq("Note FX", Grouping.byDeviceType(device("Arp", "Note", "note_detector")), "note detector is Note FX");
        eq("Kicks", Grouping.byFolder(sample("/lib/Drums/Kicks/k1.wav")), "folder grouping");
        eq("", Grouping.byFolder(device("Polymer", "Synth", "instrument")), "no file: no folder");
        eq(List.of(), Grouping.single("x", List.of()), "single of nothing is no group");
        eq(1, Grouping.single("u-he", hits).size(), "single makes one group");
    }

    static IndexHit copy(String name, String vendor, String format, String path, String id) {
        return new IndexHit(null, name, "plugins", path + "\n" + id, vendor, "", format, "audio");
    }

    static void formats() {
        IndexHit clap = copy("Crisp", "Acme", "clap", "a.clap", "1"), vst3 = copy("Crisp", "ACME", "vst3", "a.vst3", "2"), vst2 = copy("Crisp", "Acme", "vst2", "a.dll", "3");
        eq(List.of(clap), Formats.best(List.of(vst2, vst3, clap)), "CLAP first");
        eq(List.of(vst3), Formats.best(List.of(vst2, vst3)), "then VST3");
        eq(List.of(vst2), Formats.best(List.of(vst2)), "a VST2 alone stays");
        IndexHit other = copy("Crisp", "Other", "vst2", "o.dll", "4");
        eq(List.of(clap, other), Formats.best(List.of(clap, other)), "another vendor's plug-in of the same name stays");
        IndexHit x86 = copy("Pan", "S", "vst2", "C:\\Program Files (x86)\\V\\x86\\Pan.dll", "9"), x64 = copy("Pan", "S", "vst2", "C:\\Program Files (x86)\\V\\x64\\Pan.dll", "9");
        eq(List.of(x64), Formats.best(List.of(x86, x64)), "the 64-bit copy");
        IndexHit named = copy("pp-x64", "A", "vst2", "pp-x64.dll", "7"), plain = copy("pp", "A", "vst2", "pp.dll", "7");
        eq(List.of(named), Formats.best(List.of(plain, named)), "a build in the name is the same plug-in");
        IndexHit mono = copy("Comp", "W", "vst3", "w.vst3", "m"), stereo = copy("Comp", "W", "vst3", "w.vst3", "s");
        eq(List.of(mono, stereo), Formats.best(List.of(mono, stereo)), "one format, different IDs: both stay");
        IndexHit unknown = copy("Crisp", "Acme", "xyz", "a.xyz", "5");
        eq(List.of(vst2), Formats.best(List.of(unknown, vst2)), "an unknown format comes last");
    }

    static void categories() {
        IndexHit polymer = device("Polymer", "Synth", "instrument"), comp = device("Compressor", "Dynamics", "audio"),
                arp = device("Arpeggiator", "Note", "note");
        truth(Category.INSTRUMENTS.shows.test(polymer) && !Category.INSTRUMENTS.shows.test(comp), "instruments filter");
        truth(Category.AUDIO_FX.shows.test(comp) && !Category.AUDIO_FX.shows.test(arp), "audio fx filter");
        truth(Category.NOTE_FX.shows.test(arp), "note fx filter");
        truth(!Category.INSTRUMENTS.shows.test(plugin("Diva", "u-he", "instrument", "clap")), "a plug-in is not one of Bitwig's instruments");
        truth(!Category.AUDIO_FX.shows.test(plugin("Pro-Q 3", "FabFilter", "audio", "vst3")), "a plug-in is not one of Bitwig's audio fx");
        eq("cat:PLUGINS", Category.PLUGINS.nodeId(), "node id");
        eq(Category.PLUGINS, Category.ofNode("cat:PLUGINS/u-he"), "category of a child node");
        eq("u-he", Category.groupOfNode("cat:PLUGINS/u-he"), "group of a child node");
        eq("Some/Folder", Category.groupOfNode("cat:SAMPLES/Some/Folder"), "a title with a slash survives");
        eq(null, Category.groupOfNode("cat:PLUGINS"), "the category's own node has no group");
        eq(null, Category.ofNode("coll:1"), "not a category");
        List<IndexHit> plugins = List.of(plugin("Diva", "u-he", "instrument", "clap"), plugin("Pro-Q 3", "FabFilter", "audio", "vst3"));
        eq(List.of("Audio FX", "Instruments"), titles(Grouping.group(plugins, Category.PLUGINS.groupOf(false))), "plug-ins by type by default");
        eq(List.of("FabFilter", "u-he"), titles(Grouping.group(plugins, Category.PLUGINS.groupOf(true))), "plug-ins by company when asked");
        truth(Category.PLUGINS.subgroupOf(false) == null && Category.PLUGINS.subgroupOf(true) != null, "only companies split again");
        truth(!Category.available("cat:PLUGINS/u-he", false) && Category.available("cat:PLUGINS/u-he", true), "a company needs the setting");
        truth(Category.available("cat:PLUGINS/Audio FX", false) && !Category.available("cat:PLUGINS/Audio FX", true), "a type needs it off");
        truth(Category.available("cat:PLUGINS", false) && Category.available("cat:SAMPLES/u-he", false), "other nodes always exist");
    }

    static void rows() {
        List<Group> groups = Grouping.group(List.of(plugin("A1", "A", "audio", "vst3"), plugin("A2", "A", "audio", "vst3"),
                plugin("B1", "B", "audio", "vst3")), Grouping::byVendor);
        ResultRows r = new ResultRows();
        Set<String> folded = new HashSet<>();
        r.set(groups, folded);
        eq(5, r.rows().size(), "2 headers + 3 items");
        truth(r.rows().get(0) instanceof ResultRows.Header h && h.title().equals("A") && h.count() == 2, "first row is A's header");
        eq(3, r.headerRow(1), "B's header row");
        eq(-1, r.selected(), "nothing selected");
        eq(1, r.move(1), "down selects the first item, skipping the header");
        eq(2, r.move(1), "down");
        eq(4, r.move(1), "down skips B's header");
        eq(4, r.move(1), "stops at the last item");
        eq(1, r.move(-10), "stops at the first item");
        r.select(0);
        eq(-1, r.selected(), "selecting a header clears the selection");
        r.select(2);
        eq("A2", r.selectedHit().name(), "selected item");
        r.toggle(0);
        eq(3, r.rows().size(), "A folded: its items are hidden");
        truth(folded.contains("A"), "fold state kept in the caller's set");
        eq(-1, r.selected(), "the selected item is hidden while folded");
        eq(2, r.move(1), "down from a hidden selection starts at the first visible item");
        r.toggle(0);
        eq(5, r.rows().size(), "A unfolded");
        r.set(groups, folded);
        eq("B1", r.selectedHit().name(), "selection survives a reload");
        r.toggle(1);
        eq(5, r.rows().size(), "toggling an item row does nothing");
        eq(3, r.itemCount(), "item count");
    }

    static void sideTree() {
        SideTree t = new SideTree();
        t.section("sec:cat", "CATEGORIES");
        t.node("sec:cat", "cat:PLUGINS", "Plug-ins", true);
        t.node("sec:cat", "cat:SAMPLES", "Samples", true);
        eq(List.of("sec:cat", "cat:PLUGINS", "cat:SAMPLES"), ids(t), "section then its nodes");
        truth(t.rows().get(1).expandable() && !t.rows().get(1).expanded(), "may have children: an arrow, collapsed");
        t.children("cat:PLUGINS", List.of(new SideTree.Child("cat:PLUGINS/u-he", "u-he", 2),
                new SideTree.Child("cat:PLUGINS/FabFilter", "FabFilter", 5)));
        eq(3, t.rows().size(), "children hidden while collapsed");
        t.toggle("cat:PLUGINS");
        eq(List.of("sec:cat", "cat:PLUGINS", "cat:PLUGINS/u-he", "cat:PLUGINS/FabFilter", "cat:SAMPLES"), ids(t), "expanded");
        eq(1, t.rows().get(2).depth(), "child depth");
        eq(2, t.rows().get(2).count(), "child count");
        t.select("cat:PLUGINS/u-he");
        eq("cat:PLUGINS/u-he", t.selected(), "select a child");
        t.children("cat:PLUGINS", List.of(new SideTree.Child("cat:PLUGINS/FabFilter", "FabFilter", 5)));
        eq(null, t.selected(), "a removed node's selection is cleared");
        t.select("sec:cat");
        eq(null, t.selected(), "sections can't be selected");
        t.toggle("sec:cat");
        eq(List.of("sec:cat"), ids(t), "section folded");
        eq(-1, t.rowOf("cat:SAMPLES"), "hidden node has no row");
        t.toggle("sec:cat");
        t.count("cat:SAMPLES", 42);
        eq(42, t.rows().get(t.rowOf("cat:SAMPLES")).count(), "count shown");
    }

    static void search() {
        eq(List.of("kick", "808"), Search.words("  Kick   808 "), "words: lower case, split on spaces");
        eq(List.of(), Search.words("   "), "a blank query has no words");
        List<Group> groups = Grouping.group(List.of(plugin("Pro-Q 3", "FabFilter", "audio", "vst3"), plugin("Pro-C 2", "FabFilter", "audio", "vst3"),
                plugin("Diva", "u-he", "instrument", "clap")), Grouping::byVendor);
        eq(groups, Search.filter(groups, " "), "blank query: the groups as they are");
        eq(List.of("Pro-Q 3"), names(Search.filter(groups, "q").get(0)), "a word in the name");
        eq(List.of("FabFilter"), titles(Search.filter(groups, "fabfilter pro")), "every word must match, the group title counts");
        eq(List.of("u-he"), titles(Search.filter(groups, "CLAP")), "format matches, ignoring case");
        eq(List.of(), Search.filter(groups, "zebra"), "no match: no groups");
        truth(Search.matches(sample("/lib/Kicks/BD 01.wav"), "Kicks", Search.words("kick bd")), "a sample matches by name and folder");
    }

    /** A library like Bitwig's index: a search matches word starts in the name, and every answer stops at the cap. */
    static CompleteListing.Library fakeIndex(List<IndexHit> all, int cap, List<String> log) {
        return (text, done) -> {
            log.add(text);
            List<IndexHit> out = new ArrayList<>();
            for (IndexHit h : all) {
                for (String word : h.name().toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
                    if (word.startsWith(text)) {
                        out.add(h);
                        break;
                    }
                }
                if (out.size() == cap) break;
            }
            done.accept(out);
        };
    }

    static void completeListing() {
        List<IndexHit> all = new ArrayList<>();
        for (String n : List.of("Pro-Q 3", "Pro-C 2", "Pro-L 2", "Pro-R", "Pro-MB", "Pro-DS", "Diva", "Zebra 2", "Ölberg", "Öhm Tube", "1176", "Valhalla Room"))
            all.add(plugin(n, "", "audio", "vst3"));
        List<IndexHit> first = all.subList(0, 3); // what the cut-short listing gave
        List<String> log = new ArrayList<>();
        List<CompleteListing.Result> got = new ArrayList<>();
        CompleteListing.run(first, fakeIndex(all, 3, log), 3, 4, 500, got::add);
        eq(1, got.size(), "done is called once");
        CompleteListing.Result r = got.get(0);
        eq(new TreeSet<>(names(all)), new TreeSet<>(names(r.items())), "every item found, once");
        eq(r.items().size(), new HashSet<>(r.items()).size(), "no item twice");
        truth(r.complete(), "complete when no search stays capped");
        truth(log.contains("p") && log.contains("pr") && log.contains("pro"), "a capped search splits into longer prefixes");
        truth(log.contains("ö"), "a first letter outside a-z, seen in a found name (Öhm Tube, via \"tube\"), is searched too");

        log.clear();
        got.clear();
        List<IndexHit> same = new ArrayList<>();
        for (int i = 0; i < 6; i++) same.add(plugin("Same " + i, "", "audio", "vst3"));
        CompleteListing.run(List.of(), fakeIndex(same, 3, log), 3, 2, 500, got::add);
        eq(List.of("sa"), got.get(0).stillCapped(), "a search capped at the longest prefix is named (\"s\" was split, so it is not)");
        truth(!got.get(0).complete(), "and the listing is not complete");

        got.clear();
        CompleteListing.run(List.of(), fakeIndex(all, 3, new ArrayList<>()), 3, 4, 10, got::add);
        truth(got.get(0).stillCapped().contains("(budget)"), "the search budget is respected and reported");
        eq(10, got.get(0).searches(), "no more searches than the budget");
    }

    static void json() {
        Object v = Json.parse(" {\"a\": [1, 2.5, true, null, \"x\\\"y\\u00e9\\n\"], \"b\": {}} ");
        eq("{a=[1.0, 2.5, true, null, x\"yé\n], b={}}", String.valueOf(v), "parses objects, arrays, numbers, escapes");
        eq(v, Json.parse(Json.write(v)), "what it writes reads back the same");
        boolean threw = false;
        try {
            Json.parse("{\"a\": 1,}");
        } catch (IllegalArgumentException e) {
            threw = e.getMessage().contains("character");
        }
        truth(threw, "bad JSON throws, naming where");
    }

    static void collections() {
        Collections c = new Collections();
        Collections.Collection drums = c.create(null, "  Drums ");
        eq("Drums", drums.name(), "names are trimmed");
        eq(null, c.create(null, "   "), "a blank name makes nothing");
        Collections.Collection kicks = c.create(drums.id(), "Kicks");
        Collections.Collection hard = c.create(kicks.id(), "Hard");
        Collections.Collection fx = c.create(null, "FX");
        IndexHit bd = sample("/lib/Kicks/BD 01.wav"), sn = sample("/lib/Snares/SN 01.wav"), q = plugin("Pro-Q 3", "FabFilter", "audio", "vst3");
        truth(c.add(drums.id(), sn) && c.add(kicks.id(), bd) && c.add(hard.id(), bd) && c.add(fx.id(), q), "items are added");
        truth(!c.add(drums.id(), sn), "an item is in a collection once");
        eq("Drums  ›  Kicks  ›  Hard", c.path(hard.id()), "a path goes from the top level down");
        eq(3, c.count(drums.id()), "a count includes the collections inside");
        eq(List.of("Drums", "Kicks", "Kicks  ›  Hard"), titles(c.groups(drums.id())), "a collection lists its own items, then each one inside");
        eq(List.of("Hard"), titles(c.groups(hard.id())), "a nested collection shown alone");
        eq(List.of(drums.id(), kicks.id(), hard.id()), List.copyOf(c.groupOwners(drums.id()).values()), "each group's own collection, in order");
        eq(1, c.slotOf(drums.id()), "the first top-level collection is slot 1");
        eq(0, c.slotOf(kicks.id()), "nested collections have no slot");
        eq(List.of("Drums", "Kicks", "Hard", "FX"), names(c.all()), "all: parents before children");
        truth(!c.toggle(drums.id(), sn) && !c.contains(drums.id(), sn), "toggle removes what is there");
        truth(c.toggle(drums.id(), sn), "toggle adds what isn't");

        Collections back = Collections.fromJson(c.toJson());
        eq(c.toJson(), back.toJson(), "the JSON reads back to the same collections");
        eq(List.of("Drums", "Kicks", "Hard", "FX"), names(back.all()), "nesting survives saving");
        IndexHit saved = back.get(hard.id()).items().get(0);
        eq(bd.file(), saved.file(), "an item keeps its file");
        eq(bd.key(), saved.key(), "and its key");
        truth(back.create(null, "New").id().equals("c5"), "new ids continue after the saved ones");

        truth(c.rename(kicks.id(), "Kick drums") && c.path(hard.id()).startsWith("Drums  ›  Kick drums"), "rename");
        truth(c.delete(kicks.id()) && c.get(hard.id()) == null && c.count(drums.id()) == 1, "delete takes the collections inside with it");

        Collections partly = Collections.fromJson("{\"collections\": [{\"id\": \"c1\", \"name\": \"Ok\", \"items\": [{\"name\": \"x\", \"key\": \"k\", \"future\": 1}]}, {\"name\": \"no id\"}, 7]}");
        eq(List.of("Ok"), names(partly.all()), "entries that can't be read are skipped, unknown fields ignored");
        eq(1, partly.get("c1").items().size(), "an item with unknown fields is kept");
    }

    static void sideTreeRebuild() {
        SideTree t = new SideTree();
        t.section("sec:c", "COLLECTIONS");
        SideTree.Branch hard = new SideTree.Branch("col:c3", "Hard", 1, List.of());
        SideTree.Branch kicks = new SideTree.Branch("col:c2", "Kicks", 2, List.of(hard));
        t.tree("sec:c", List.of(new SideTree.Branch("col:c1", "Drums", 3, List.of(kicks))));
        t.expand("col:c1", true);
        t.select("col:c2");
        t.tree("sec:c", List.of(new SideTree.Branch("col:c1", "Drums", 4, List.of(kicks)), new SideTree.Branch("col:c4", "FX", 0, List.of())));
        eq(List.of("sec:c", "col:c1", "col:c2", "col:c4"), ids(t), "a rebuilt tree keeps what was expanded");
        eq("col:c2", t.selected(), "and the selection, if it is still there");
        t.tree("sec:c", List.of());
        eq(null, t.selected(), "a node that went is no longer selected");
    }

    static void listOptions() {
        IndexHit q = plugin("Pro-Q 3", "FabFilter", "audio", "vst3"), c = plugin("Pro-C 2", "FabFilter", "audio", "vst3"),
                diva = plugin("Diva", "u-he", "instrument", "clap");
        List<Group> groups = List.of(new Group("FabFilter", List.of(q, c)), new Group("u-he", List.of(diva)), new Group("Again", List.of(q)));
        Usage u = new Usage();
        u.record(diva, 10);
        u.record(diva, 20);
        u.record(q, 30);
        eq(2, u.count(diva), "uses are counted");
        eq(30L, u.last(q), "and the last use kept");
        List<Group> byName = ListOptions.DEFAULT.arrange(groups, u, "All");
        eq(List.of("Pro-C 2", "Pro-Q 3"), names(byName.get(0)), "by name within a group");
        List<Group> flat = ListOptions.DEFAULT.withGrouped(false).arrange(groups, u, "All");
        eq(List.of("All"), titles(flat), "not grouped: one group");
        eq(List.of("Diva", "Pro-C 2", "Pro-Q 3"), names(flat.get(0)), "every item once, by name");
        List<Group> used = ListOptions.DEFAULT.withGrouped(false).withSort(ListOptions.Sort.MOST_USED).arrange(groups, u, "All");
        eq(List.of("Diva", "Pro-Q 3", "Pro-C 2"), names(used.get(0)), "most used first, unused by name");
        Usage back = Usage.fromJson(u.toJson());
        truth(back.count(diva) == 2 && back.last(q) == 30, "use counts read back");

        ResultRows rows = new ResultRows();
        rows.set(groups, new HashSet<>(), false);
        eq(4, rows.rows().size(), "without headers: only items");
        eq(-1, rows.headerRow(0), "and no header rows");
        truth(rows.move(1) == 0 && rows.move(1) == 1, "moving still steps through items");
    }

    static void names() {
        eq("v1 Clap", Names.display("v1 Clap.bwdevice"), "a device's file ending is left out");
        eq("Warm Pad", Names.display("Warm Pad.BWPRESET"), "whatever its case");
        eq("Kick 01.wav", Names.display("Kick 01.wav"), "audio files keep theirs");
        eq(".bwdevice", Names.display(".bwdevice"), "a name that is only an ending stays");
        eq("", Names.display((String) null), "no name");
        IndexHit dev = new IndexHit(new java.io.File("/x/Zap.bwdevice"), "Zap.bwdevice", "devices", "k1", "Bitwig", "Kick", "", "instrument");
        truth(Search.matches(dev, "Kick", Search.words("zap")), "search matches the shown name");
        truth(!Search.matches(dev, "Kick", Search.words("bwdevice")), "and not the ending");
    }

    static void appearance() {
        eq("browser/device_instrument.svg", Appearance.defaultIcon(Category.INSTRUMENTS.nodeId()), "a category has its kind's icon");
        eq("browser/audio_file.svg", Appearance.defaultIcon(Category.SAMPLES.nodeId()), "samples");
        eq(null, Appearance.defaultIcon(Category.SAMPLES.childId("Drums")), "a category's group has none");
        eq("add.svg", Appearance.defaultIcon("act:new-collection"), "New collection is add");
        eq(null, Appearance.defaultIcon("col:abc"), "a collection has no default icon (its colour square)");
        eq(null, Appearance.defaultIcon(null), "no node");
        Appearance a = new Appearance();
        truth(a.setIcon("cat:SAMPLES", "browser/audio_loop.svg"), "choosing an icon changes it");
        truth(!a.setIcon("cat:SAMPLES", "browser/audio_loop.svg"), "choosing it again doesn't");
        eq("browser/audio_loop.svg", a.iconOrDefault("cat:SAMPLES"), "the chosen icon wins");
        eq("browser/device_audio.svg", a.iconOrDefault("cat:AUDIO_FX"), "else the default");
        truth(a.setColour("col:1", "Panel Red"), "a collection gets a colour");
        truth(a.setColour("col:1", null), "and loses it");
        eq(null, a.colour("col:1"), "no colour");
        truth(!a.setColour("col:1", null), "losing it twice changes nothing");
        a.setColour("col:2", "Panel Blue");
        a.setIcon("place:/Users/x/Samples", "browser/hard_disk.svg");
        Appearance back = Appearance.fromJson(a.toJson());
        eq("Panel Blue", back.colour("col:2"), "colours survive a save");
        eq("browser/hard_disk.svg", back.icon("place:/Users/x/Samples"), "a place's icon survives, path and all");
        eq("browser/audio_loop.svg", back.icon("cat:SAMPLES"), "icons survive");
        truth(back.setIcon("cat:SAMPLES", null), "back to the default");
        eq("browser/audio_file.svg", back.iconOrDefault("cat:SAMPLES"), "the default again");
        truth(back.forget("col:2"), "a deleted collection is forgotten");
        truth(!back.forget("col:2"), "once");
        Appearance odd = Appearance.fromJson("{\"version\":1,\"icons\":{\"x\":3,\"\":\"a.svg\",\"y\":\"b.svg\"},\"colours\":[]}");
        eq(null, odd.icon("x"), "an entry that isn't text is skipped");
        eq("b.svg", odd.icon("y"), "the rest is read");
        java.util.Set<String> paths = new java.util.HashSet<>();
        for (Appearance.Icon i : Appearance.ICONS) {
            truth(paths.add(i.path()), "each icon once: " + i.path());
            truth(Appearance.ICON_GROUPS.contains(i.group()), "each icon in a menu group: " + i.path());
        }
        for (String g : Appearance.ICON_GROUPS) truth(Appearance.ICONS.stream().anyMatch(i -> i.group().equals(g)), "no empty group: " + g);
        eq("Sample", Appearance.iconLabel("browser/audio_file.svg"), "an icon's menu name");
    }

    static void folders() {
        try {
            java.nio.file.Path root = java.nio.file.Files.createTempDirectory("sb-folders");
            java.nio.file.Path drums = java.nio.file.Files.createDirectories(root.resolve("Drums"));
            java.nio.file.Files.createDirectories(root.resolve(".hidden"));
            java.nio.file.Files.createDirectories(root.resolve("Empty"));
            java.nio.file.Files.createDirectories(drums.resolve("Deeper"));
            for (String f : List.of("readme.txt", "Pad.bwpreset", ".DS_Store")) java.nio.file.Files.writeString(root.resolve(f), "");
            for (String f : List.of("snare.WAV", "Kick.wav", "notes.pdf")) java.nio.file.Files.writeString(drums.resolve(f), "");
            java.nio.file.Files.writeString(drums.resolve("Deeper").resolve("deep.wav"), "");
            eq("samples", Folders.kindOf("x.AIFF"), "kinds by ending, whatever the case");
            eq(null, Folders.kindOf("notes.pdf"), "files Bitwig can't use have none");
            eq(List.of("Drums", "Empty"), names(Folders.subfolders(root.toFile())), "subfolders by name, hidden ones left out");
            Folders.Contents c = Folders.contents(root.toFile());
            eq(List.of(root.toFile().getName(), "Drums"), titles(c.groups()), "own files, then each subfolder's; empty groups left out");
            eq(List.of("Pad.bwpreset"), names(c.groups().get(0)), "only usable files");
            eq(List.of("Kick.wav", "snare.WAV"), names(c.groups().get(1)), "by name, ignoring case; deeper folders not read");
            IndexHit kick = c.groups().get(1).items().get(0);
            truth("samples".equals(kick.kind()) && kick.key().equals(kick.file().getPath()), "a file's item: its kind, and its path as the key");
            truth(!c.capped(), "nothing left out");
            truth(Folders.contents(root.resolve("missing").toFile()).groups().isEmpty(), "a folder that can't be read shows nothing");
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    static void history() {
        History h = new History();
        truth(!h.canBack() && h.back(id -> true) == null, "nothing to go back to at first");
        h.visit("a");
        h.visit("b");
        h.visit("b");
        h.visit("c");
        eq("b", h.back(id -> true), "back");
        eq("a", h.back(id -> true), "back again");
        eq("b", h.forward(id -> true), "forward");
        h.visit("d");
        truth(!h.canForward(), "a new visit drops the forward entries");
        eq("a", h.back(id -> !id.equals("b")), "back skips entries that are gone");
    }

    static List<String> names(Iterable<?> things) {
        List<String> n = new ArrayList<>();
        for (Object o : things) n.add(o instanceof IndexHit h ? h.name() : o instanceof java.io.File f ? f.getName() : ((Collections.Collection) o).name());
        return n;
    }

    static List<String> namesOfHits(List<IndexHit> hits) {
        List<String> n = new ArrayList<>();
        for (IndexHit h : hits) n.add(h.name());
        return n;
    }

    static List<String> titles(List<Group> g) {
        return g.stream().map(Group::title).toList();
    }

    static List<String> names(Group g) {
        return g.items().stream().map(IndexHit::name).toList();
    }

    static List<String> ids(SideTree t) {
        return t.rows().stream().map(SideTree.Row::id).toList();
    }

    static void eq(Object want, Object got, String what) {
        checks++;
        if (want == null ? got != null : !want.equals(got)) throw new AssertionError(what + ": want " + want + ", got " + got);
    }

    static void truth(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }
}
