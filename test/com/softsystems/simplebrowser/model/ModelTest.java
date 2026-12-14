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
        categories();
        rows();
        sideTree();
        search();
        completeListing();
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

    static List<String> names(List<IndexHit> hits) {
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
