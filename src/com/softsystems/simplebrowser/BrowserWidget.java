package com.softsystems.simplebrowser;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import bitwig.obf.FD; // runs code on Bitwig's UI thread (6.1.4: Fq)
import bitwig.obf.dKW; // a mouse press (6.1.4: dJH)
import bitwig.obf.dKX; // a mouse release (6.1.4: dJI)
import bitwig.obf.dKM; // a drag entering a drop target (6.1.4: dJx)
import bitwig.obf.dKN; // a drag leaving a drop target (6.1.4: dJy)
import bitwig.obf.dKO; // a drag moving over a drop target (6.1.4: dJz)
import bitwig.obf.dKQ; // a drop (6.1.4: dJB)
import bitwig.obf.dKe; // a press that can become a drag (6.1.4: dIR)
import bitwig.obf.dKj; // a drop target (6.1.4: dIW)
import bitwig.obf.dLw; // a menu row with a tick (6.1.4: dKj)
import bitwig.obf.dLb; // a mouse move while pressed (6.1.4: dJM)
import bitwig.obf.dLc; // a wheel or trackpad scroll (6.1.4: dJN)
import bitwig.obf.dMg; // a right-click menu (6.1.4: dKW)
import bitwig.obf.dXW; // a box: a row or a column (6.1.4: dWb)
import bitwig.obf.doD; // a widget, as Bitwig types it (6.1.4: dns)
import bitwig.obf.dsF; // told when the UI scale around a widget changes (6.1.4: drv)
import bitwig.obf.dtg; // a mouse gesture: press, moves, release (6.1.4: drX)
import bitwig.obf.dtm; // a scroll handler (6.1.4: dsc)
import bitwig.obf.dvT; // a window (6.1.4: duG)
import bitwig.obf.dvk; // a small dialog with OK and Cancel (6.1.4: dtX)
import bitwig.obf.dws; // a widget (6.1.4: dve)
import bitwig.obf.dzS; // what can take the keyboard focus (6.1.4: dyC)
import bitwig.obf.eeP; // a one-line text editor (6.1.4: ecV)
import bitwig.obf.eea; // a text editor's buffer (6.1.4: ecg)
import bitwig.obf.egT; // a theme colour (6.1.4: eeY)
import bitwig.obf.ekq; // a list's style: its colours (6.1.4: eiy)
import bitwig.obf.epR; // what a drag carries, as a drop target sees it (6.1.4: eob)
import bitwig.obf.epY; // what a drag carries (6.1.4: eoh)
import bitwig.obf.eqD; // a key (6.1.4: eoO)
import bitwig.obf.eqG; // a key press (6.1.4: eoR)
import bitwig.obf.eqI; // the keys, by name (6.1.4: eoU)
import bitwig.obf.eqJ; // held modifier keys (6.1.4: eoV)
import bitwig.obf.eqK; // a mouse button (6.1.4: eoW)
import bitwig.obf.iK; // a colour (6.1.4: iok)
import bml.browser.ContentLocation;
import bml.browser.IndexHit;
import bml.browser.Panel;
import com.bitwig.base.geom.Gvk; // a widget size (6.1.4: tfK)
import com.bitwig.windowing_system.HCJ; // a drop's result: sxw NOT_ALLOWED, oUy COPY (6.1.4: Wkj)
import com.bitwig.base.geom.hGj; // an axis (6.1.4: IBe)
import com.bitwig.flt.widget.theme.s2o; // the window's theme, with the browser's list style (6.1.4: Hpk)
import com.bitwig.graphics.OMF; // a font (6.1.4: Hpk)
import com.bitwig.graphics.aiY; // an icon or image, drawn in the surface's colour (6.1.4: BrJ)
import com.bitwig.graphics.mew; // Bitwig's drawing surface (6.1.4: SYo)
import com.softsystems.simplebrowser.model.Appearance;
import com.softsystems.simplebrowser.model.Category;
import com.softsystems.simplebrowser.model.Collections;
import com.softsystems.simplebrowser.model.Folders;
import com.softsystems.simplebrowser.model.CompleteListing;
import com.softsystems.simplebrowser.model.Group;
import com.softsystems.simplebrowser.model.Grouping;
import com.softsystems.simplebrowser.model.History;
import com.softsystems.simplebrowser.model.ListOptions;
import com.softsystems.simplebrowser.model.Names;
import com.softsystems.simplebrowser.model.ResultRows;
import com.softsystems.simplebrowser.model.Search;
import com.softsystems.simplebrowser.model.SideTree;

/**
 * Simple Browser's widget: the sidebar on the left, the grouped list on the right, a divider
 * between them that drags. It paints the model (SideTree, ResultRows) and turns clicks into model
 * changes; the logic lives in the model, which is tested without Bitwig.
 *
 * Sidebar: a section header folds its section; a node's arrow expands it; clicking a node shows
 * it (clicking the shown node again reads the library afresh). List: a group header folds the
 * group; clicking an item selects it, double-clicking inserts it as Bitwig's browser would, and
 * dragging it drags it into Bitwig. The wheel scrolls the pane under the pointer.
 *
 * Search (BrowserView's field) narrows what the shown node lists, as you type. Keys, while the
 * list or the search field has the focus: ↑↓ move the selection, Enter inserts it, Escape clears
 * the search; while the list has it, Space plays or stops the preview. Selecting a sample or clip
 * previews it.
 *
 * Collections (CollectionStore): the COLLECTIONS section lists them, nested; showing one lists
 * its items, then each collection inside it as an open group. The keys 1–9 add the selected item to
 * the first nine top-level collections, or take it out (the list marks items with those numbers).
 * Right-click an item to add it to any collection or remove it from the shown one; right-click a
 * collection to make one inside it, rename it or delete it.
 *
 * List options (right-click the title bar or empty space): items in groups or one flat list,
 * groups always open, sorted by name or by use (what was inserted or dragged from here). The ‹ ›
 * buttons, Cmd+[ / Cmd+] (Alt+← / Alt+→ in the list) and the Back / Forward keys go back and
 * forward through the nodes shown.
 *
 * Every Bitwig name is macOS 6.1.10's; each import names its 6.1.4 class. Everything Bitwig
 * calls is guarded: a failure is logged and never reaches Bitwig (Framework: Browser would drop
 * the view if a callback threw).
 */
final class BrowserWidget extends dws implements dsF {
    // Sizes in layout units; px() makes pixels at the current UI scale.
    private static final double ROW = 20;
    private static final double TITLE = 28;
    private static final double PAD = 8;
    private static final double INDENT = 12;
    private static final double ARROW = 14;
    private static final double SIDE_MIN = 120;
    private static final double SIDE_DEFAULT = 190;
    private static final double LIST_MIN = 200;
    private static final double DIVIDER_GRAB = 4;
    private static final double RADIUS = 3;
    private static final double NAV = 18;  // each of the ‹ › buttons in the title bar
    private static final double ICON = 14; // a sidebar row's icon
    private static final double ICON_GAP = 5;
    private static final double SWATCH = 9; // a collection's colour square

    private static final String SIDE_WIDTH = "sideWidth";
    private static final String LAST_NODE = "lastNode";
    private static ListOptions options = loadOptions(); // shared by every Simple Browser
    private static final String CATEGORIES = "sec:categories";
    private static final String COLLECTIONS = "sec:collections";
    private static final String COLLECTION = "col:"; // + a collection's id: its sidebar node
    private static final String NEW_COLLECTION = "act:new-collection";
    private static final String PLACES = "sec:places";
    private static final String PLACE = "place:"; // + a folder's path: its sidebar node
    /** Reads folders off Bitwig's UI thread, one at a time. */
    private static final ExecutorService DISK = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Simple Browser folders");
        t.setDaemon(true);
        return t;
    });

    private Panel panel;
    private final SideTree side = new SideTree();
    private final ResultRows list = new ResultRows();
    private Map<String, Set<String>> folds; // folded group titles per sidebar node, kept in the panel's state
    private double sideWidth;   // layout units
    private double sideScroll;  // pixels
    private double listScroll;  // pixels
    private String title = "";
    private String status = "";
    private String shownNode;
    private List<Group> unfiltered = List.of(); // the shown node's groups before the search
    private boolean loading;
    private String query = "";
    private final Set<String> searchFolds = new HashSet<>(); // folds while searching, forgotten when the search changes
    private Runnable clearSearch = () -> { };
    private int showing;        // counts show() calls, so a late answer for an earlier click is dropped
    private Map<String, String> slotMarks = Map.of();      // item key -> "1 3": the numbered collections it is in
    private Map<String, String> groupOwners = Map.of();    // the shown collection's group titles -> collection ids
    private String notice = "";                            // said in place of the count, until the next move
    private final List<ContentLocation> places = new ArrayList<>(); // the PLACES section's folders
    private boolean folderCapped;                          // the shown folder had more files than are listed
    private IndexHit draggedHit;                           // the item the list's drag in progress carries
    private epY dragContents;                              // and what that drag carries
    private boolean droppedHere;                           // that drag ended on a collection
    private String dropCollection;                         // the collection a drag is over, or null
    private epR dropData;                                  // what that drag carries
    private boolean dropInList;                            // that drag is over the shown collection's list
    private int dropGroup = -1;                            // and over this group of it (-1: the list as a whole)
    private final dKj drop = new CollectionDrop();
    private final Map<String, Double> iconWidths = new HashMap<>(); // each icon's width at scale 1; -1: Bitwig has none
    private ContentLocation projectPlace;                  // the PLACES row for the project's folder
    private History history;                               // this panel's back and forward, kept in its state
    private List<Group> arranged;                          // unfiltered as the options show it, kept while typing
    private List<Group> arrangedFrom;
    private ListOptions arrangedWith;
    private final Runnable collectionsListener = () -> safely("showing the changed collections", this::collectionsChanged);
    private final Runnable appearanceListener = () -> safely("showing the changed icons", () -> {
        if (panel.live()) Gcw();
    });
    private long lastPaintFailure;

    private BrowserWidget() {
    }

    /** The browser widget for one Browser panel (BrowserView puts it under the search field). */
    static BrowserWidget create(Panel panel) {
        BrowserWidget widget = new BrowserWidget();
        widget.panel = panel;
        widget.H_(); // Bitwig's own initialisation
        widget.setUp();
        return widget;
    }

    @SuppressWarnings("unchecked")
    private void setUp() {
        folds = (Map<String, Set<String>>) panel.state().computeIfAbsent("folds", k -> new HashMap<String, Set<String>>());
        history = (History) panel.state().computeIfAbsent("history", k -> new History());
        sideWidth = Math.max(SIDE_MIN, SimpleBrowser.SETTINGS.getInt(SIDE_WIDTH, (int) SIDE_DEFAULT));
        side.section(COLLECTIONS, "COLLECTIONS");
        side.section(CATEGORIES, "CATEGORIES");
        for (Category c : Category.values()) side.node(CATEGORIES, c.nodeId(), c.label, true);
        side.section(PLACES, "PLACES");
        addPlaces();
        refreshCollections();
        CollectionStore.listen(collectionsListener);
        panel.onDispose(() -> CollectionStore.unlisten(collectionsListener));
        AppearanceStore.listen(appearanceListener);
        panel.onDispose(() -> AppearanceStore.unlisten(appearanceListener));
        String last = SimpleBrowser.SETTINGS.get(LAST_NODE, Category.INSTRUMENTS.nodeId());
        go(exists(last) ? last : Category.INSTRUMENTS.nodeId());
    }

    // ---------- Sizes and Bitwig's typed self ----------

    @Override
    public Gvk mL_() {
        return Gvk.sxw(); // no minimum
    }

    @Override
    public Gvk nj_() {
        return Gvk.PDZ(); // no maximum: fills the panel
    }

    @Override
    public dws oWP() {
        return this;
    }

    @Override
    public doD DDn() {
        return this;
    }

    /** The UI scale changed: repaint at the new scale. */
    @Override
    public void sxw(dvT window) {
        Gcw();
    }

    // ---------- What is shown ----------

    /** Shows a sidebar node in the list; {@code refresh} reads the library afresh. */
    private void show(String nodeId, boolean refresh) {
        notice = "";
        if (nodeId.startsWith(COLLECTION)) {
            showCollection(nodeId);
            return;
        }
        if (nodeId.startsWith(PLACE)) {
            showFolder(nodeId);
            return;
        }
        Category category = Category.ofNode(nodeId);
        if (category == null) return;
        String group = Category.groupOfNode(nodeId);
        side.select(nodeId);
        SimpleBrowser.SETTINGS.put(LAST_NODE, nodeId);
        int token = ++showing;
        if (refresh || LibraryCache.known(category) == null) {
            title = label(category, group);
            unfiltered = List.of();
            loading = true;
            applyFilter();
        }
        LibraryCache.load(panel, category, refresh, items -> {
            if (token != showing || !panel.live()) return;
            safely("showing " + nodeId, () -> fill(category, group, nodeId, items));
        });
    }

    /** Fills the list (and the category's sidebar children) from the category's items. */
    private void fill(Category category, String group, String nodeId, List<IndexHit> items) {
        long started = System.nanoTime();
        List<Group> groups = Grouping.group(items, category.groupOf);
        setChildren(category, groups, items.size());
        List<Group> shown = groups;
        if (group != null) {
            Group match = null;
            for (Group g : groups) if (g.title().equalsIgnoreCase(group)) match = g;
            List<IndexHit> inGroup = match == null ? List.of() : match.items();
            String groupTitle = match == null ? group : match.title();
            shown = category.subgroupOf == null ? Grouping.single(groupTitle, inGroup) : Grouping.group(inGroup, category.subgroupOf);
            side.expand(category.nodeId(), true);
        }
        side.select(nodeId); // a child node exists only once its category's groups are known
        if (!nodeId.equals(shownNode)) {
            listScroll = 0;
            shownNode = nodeId;
        }
        unfiltered = shown;
        loading = false;
        title = label(category, group);
        applyFilter();
        long ms = (System.nanoTime() - started) / 1_000_000;
        if (ms > 50) SimpleBrowser.MOD.log("grouping " + nodeId + " (" + items.size() + " items) took " + ms + " ms");
    }

    private void setChildren(Category category, List<Group> groups, int total) {
        List<SideTree.Child> children = new ArrayList<>(groups.size());
        for (Group g : groups) children.add(new SideTree.Child(category.childId(g.title()), g.title(), g.items().size()));
        side.children(category.nodeId(), children);
        side.count(category.nodeId(), total);
    }

    /** Expands a category's node, reading its items first if its groups aren't known yet. */
    private void expand(String nodeId) {
        if (nodeId.startsWith(PLACE)) {
            expandFolder(nodeId);
            return;
        }
        Category category = Category.ofNode(nodeId);
        if (category == null || Category.groupOfNode(nodeId) != null || side.expanded(nodeId)) {
            side.toggle(nodeId);
            return;
        }
        side.expand(nodeId, true);
        LibraryCache.load(panel, category, false, items -> {
            if (!panel.live()) return;
            safely("listing " + category.label, () -> {
                setChildren(category, Grouping.group(items, category.groupOf), items.size());
                clampScroll();
                Gcw();
            });
        });
    }

    private Set<String> foldsOf(String nodeId) {
        return folds.computeIfAbsent(nodeId, k -> new HashSet<>());
    }

    private static String label(Category category, String group) {
        return group == null ? category.label : category.label + "  ›  " + group;
    }

    // ---------- Geometry (pixels) ----------

    private double px(double units) {
        return units * OD1(); // OD1(): the UI scale
    }

    /** The divider's x: the sidebar's width, kept so the list keeps at least LIST_MIN. */
    private double split() {
        return Math.max(px(SIDE_MIN), Math.min(px(sideWidth), vN() - px(LIST_MIN))); // vN(): width
    }

    private double sideTop() {
        return px(PAD / 2);
    }

    private double listTop() {
        return px(TITLE);
    }

    private int sideRowAt(double y) {
        int row = (int) Math.floor((y + sideScroll - sideTop()) / px(ROW));
        return row >= 0 && row < side.rows().size() ? row : -1;
    }

    /** The list row at y: the pinned group header where it is drawn, else the row under y; -1 for none. */
    private int listRowAt(double y) {
        if (y < listTop()) return -1;
        double[] pin = pinnedHeader();
        if (pin != null && y >= pin[1] && y < pin[1] + px(ROW)) return (int) pin[0];
        int row = (int) Math.floor((y - listTop() + listScroll) / px(ROW));
        return row >= 0 && row < list.rows().size() ? row : -1;
    }

    /**
     * The header pinned at the top of the list while its group scrolls under it: {row, y}, or null
     * when the top row's own header is in view. The next group's header pushes it up.
     */
    private double[] pinnedHeader() {
        List<ResultRows.Row> rows = list.rows();
        double row = px(ROW), top = listTop();
        int first = (int) Math.floor(listScroll / row);
        if (first < 0 || first >= rows.size()) return null;
        int group = rows.get(first).group();
        int headerRow = list.headerRow(group);
        if (headerRow < 0 || top + headerRow * row - listScroll >= top) return null; // no headers, or the header is in view
        double y = top;
        int next = list.headerRow(group + 1);
        if (next >= 0) y = Math.min(top, top + next * row - listScroll - row);
        return new double[] {headerRow, y};
    }

    private void clampScroll() {
        double h = COd(); // COd(): height
        double sideMax = Math.max(0, sideTop() + side.rows().size() * px(ROW) + px(PAD) - h);
        double listMax = Math.max(0, list.rows().size() * px(ROW) + px(PAD) - (h - listTop()));
        sideScroll = Math.max(0, Math.min(sideScroll, sideMax));
        listScroll = Math.max(0, Math.min(listScroll, listMax));
    }

    // ---------- Painting ----------

    /**
     * Colours and font for one paint. The colours are those of Bitwig's own browser list (the list
     * style its theme gives the browser), so the view looks like Bitwig's browser and follows a
     * theme. Each falls back to Bitwig's theme colour of that name, then to one made from the text
     * colour.
     */
    private final class Look {
        final OMF font = kI_().sxw(LCC(), BrowserWidget.this); // the widget's theme font, as a label's
        final double ascent = font.sxw().sxw();
        final double descent = font.sxw().PDZ();
        private final ekq style = browserStyle();
        final iK text = resolve(style == null ? null : style.gou(), "Dark tree text", gLb().sxw(BrowserWidget.this));
        final iK selectedText = resolve(style == null ? null : style.Skw(), "Dark tree text (selected)", text);
        final iK background = opaque(resolve(style == null ? null : style.Nr(), "Grey 0", null),
                themeColour("Grey 0", iK.sxw(15, 15, 15)));
        final iK selection = resolve(style == null ? null : style.cAX(), "Dark tree background (selected)", text.sxw(0.2F));
        final iK standby = resolve(style == null ? null : style.o1j(), "Dark tree background (standby selected)", text.sxw(0.12F));
        final iK dim = text.sxw(0.55F);
        final iK faint = text.sxw(0.35F);
        final iK separator = text.sxw(0.1F);
        final iK groupBar = text.sxw(0.06F);
        final iK dropTarget = selection.sxw(0.7F);  // a collection a drag is over, in the sidebar
        final iK dropArea = selection.sxw(0.22F);   // the list, or the group of it, a drag is over

        /** The style's colour, else the theme's colour of that name, else the fallback. */
        private iK resolve(egT styled, String name, iK fallback) {
            try {
                iK c = styled == null ? null : styled.sxw(BrowserWidget.this);
                if (c != null) return c;
            } catch (Throwable t) {
                // the theme's own colour below
            }
            return themeColour(name, fallback);
        }

        /** A background must hide what is under it (the pinned header covers rows). */
        private iK opaque(iK c, iK fallback) {
            return c != null && c.o1j() >= 250 ? c : fallback; // o1j(): alpha, 0-255
        }

        double baseline(double top, double height) {
            return top + (height + ascent - descent) / 2;
        }
    }

    /** The list style Bitwig's theme gives its browser's results, or null. */
    private ekq browserStyle() {
        try {
            return jl_() instanceof s2o theme ? theme.sxy().VWV() : null; // jl_(): the window's theme
        } catch (Throwable t) {
            return null;
        }
    }

    /** Bitwig's theme colour of that name ("Panel Red"), or the fallback. */
    private iK themeColour(String name, iK fallback) {
        try {
            egT c = jl_().Qm2().sxw(name); // the theme's colour of that name
            iK resolved = c == null ? null : c.sxw(this);
            return resolved == null ? fallback : resolved;
        } catch (Throwable t) {
            return fallback;
        }
    }

    @Override
    public void sxw(mew g) {
        try {
            paintAll(g);
        } catch (Throwable failure) {
            long now = System.currentTimeMillis();
            if (now - lastPaintFailure > 10_000) { // once in a while, not on every frame
                lastPaintFailure = now;
                SimpleBrowser.MOD.log("drawing the browser failed", failure);
            }
        }
    }

    private void paintAll(mew g) {
        Look k = new Look();
        double w = vN(), h = COd(), split = split();
        g.Dmn(); // save
        g.sxw(k.font);
        g.sxw(0, 0, w, h, k.background);
        g.sxw(split, 0, 1, h, k.separator);
        clip(g, 0, 0, split, h);
        paintSide(g, k, split, h);
        g.Jib();
        clip(g, split + 1, 0, w - split - 1, h);
        paintList(g, k, split + 1, w, h);
        g.Jib();
        g.Jib(); // restore
    }

    /** Saves the state and clips to a rectangle; pair with Jib(). */
    private static void clip(mew g, double x, double y, double w, double h) {
        g.Dmn();
        g.Ac(); // a new path
        g.PDZ(x, y, w, h); // a rectangle
        g.KvU(); // clip
    }

    private void paintSide(mew g, Look k, double right, double h) {
        double row = px(ROW), top = sideTop();
        List<SideTree.Row> rows = side.rows();
        int first = Math.max(0, (int) Math.floor((sideScroll - top) / row));
        for (int i = first; i < rows.size(); i++) {
            double y = top + i * row - sideScroll;
            if (y > h) break;
            SideTree.Row r = rows.get(i);
            if (r.section()) {
                arrow(g, px(PAD), y, row, r.expanded(), k.faint);
                text(g, k, r.label(), px(PAD) + px(ARROW), y, row, right - px(PAD + ARROW + PAD), k.faint);
                continue;
            }
            boolean selected = r.id().equals(side.selected());
            if (selected) roundRect(g, px(4), y + 1, right - px(8), row - 2, k.standby);
            if (dropCollection != null && r.id().equals(COLLECTION + dropCollection)) roundRect(g, px(4), y + 1, right - px(8), row - 2, k.dropTarget);
            double arrowX = px(PAD) + px(INDENT) * r.depth();
            if (r.expandable()) arrow(g, arrowX, y, row, r.expanded(), k.dim);
            double labelX = arrowX + px(ARROW);
            if (hasIcon(r.id())) {
                paintSideIcon(g, k, r, labelX, y, row, selected);
                labelX += px(ICON + ICON_GAP);
            }
            double countRight = right - px(PAD);
            double labelMax = countRight - labelX;
            if (r.count() >= 0) {
                String count = Integer.toString(r.count());
                double cw = k.font.sxw(count).FUU();
                g.sxw(countRight - cw, k.baseline(y, row), count, k.faint);
                labelMax -= cw + px(6);
            }
            text(g, k, r.label(), labelX, y, row, labelMax, selected ? k.selectedText : k.text);
        }
    }

    /** Whether a sidebar row has an icon: a category (not its groups), a place or folder, a collection, New collection. */
    private static boolean hasIcon(String id) {
        if (Category.ofNode(id) != null) return Category.groupOfNode(id) == null;
        return id.startsWith(PLACE) || id.startsWith(COLLECTION) || id.equals(NEW_COLLECTION);
    }

    /**
     * A sidebar row's icon: the one the user chose, else its default. A collection shows a square
     * in its colour (Ableton's way) unless it has an icon, which then takes its colour.
     */
    private void paintSideIcon(mew g, Look k, SideTree.Row r, double x, double y, double row, boolean selected) {
        double size = px(ICON), top = y + (row - size) / 2;
        Appearance a = AppearanceStore.get();
        String colourName = a.colour(r.id());
        iK colour = colourName == null ? null : themeColour(colourName, null);
        String chosen = a.icon(r.id());
        if (r.id().startsWith(COLLECTION) && chosen == null) {
            double s = px(SWATCH);
            g.oUy(colour != null ? colour : k.faint);
            g.upb(x + (size - s) / 2, top + (size - s) / 2, s, s, px(2)); // fill a rounded rectangle
            return;
        }
        String path = chosen != null ? chosen : defaultIcon(r);
        if (path != null) icon(g, path, x, top, size, colour != null ? colour : selected ? k.selectedText : k.dim);
    }

    /** The icon a row shows when the user chose none (see Appearance.defaultIcon); places and folders here. */
    private String defaultIcon(SideTree.Row r) {
        String id = r.id();
        if (id.startsWith(PLACE)) {
            for (ContentLocation place : places) {
                if (id.equals(PLACE + place.folder().getPath())) return place == projectPlace ? "browser/document.svg" : "browser/location.svg";
            }
            return r.expanded() ? "browser/folder_open.svg" : "browser/folder_closed.svg";
        }
        return Appearance.defaultIcon(id);
    }

    /** Draws one of Bitwig's icons (a path under its icons folder) in a square, in a colour. */
    private void icon(mew g, String path, double x, double y, double size, iK colour) {
        aiY image = loadIcon(path, size);
        if (image == null) return;
        g.oUy(colour); // Bitwig's icons draw in the surface's colour
        image.sxw(g, x + (size - image.cyM()) / 2, y + (size - image.FUU()) / 2); // cyM(), FUU(): its width and height
    }

    /** The icon at the scale that makes it {@code size} pixels wide; Bitwig keeps each scale it loads. */
    private aiY loadIcon(String path, double size) {
        try {
            Double natural = iconWidths.get(path);
            if (natural == null) {
                aiY probe = kI_().sxw(path, 1.0); // kI_(): Bitwig's UI resources
                natural = probe == null || probe.cyM() <= 0 ? -1.0 : (double) probe.cyM();
                iconWidths.put(path, natural);
                if (natural < 0) SimpleBrowser.MOD.log("Bitwig has no icon " + path);
            }
            return natural <= 0 ? null : kI_().sxw(path, size / natural);
        } catch (Throwable t) {
            iconWidths.put(path, -1.0);
            SimpleBrowser.MOD.log("loading the icon " + path + " failed", t);
            return null;
        }
    }

    private void paintList(mew g, Look k, double left, double right, double h) {
        double row = px(ROW), top = listTop();
        double navX = left + px(PAD);
        chevron(g, navX, 0, px(NAV), top, true, history.canBack() ? k.dim : k.faint);
        chevron(g, navX + px(NAV), 0, px(NAV), top, false, history.canForward() ? k.dim : k.faint);
        double titleX = navX + px(NAV * 2) + px(4);
        text(g, k, title, titleX, 0, top, right - titleX - px(PAD) - px(80), k.text);
        if (!loading) {
            String count = countText();
            double cw = k.font.sxw(count).FUU();
            g.sxw(right - px(PAD) - cw, k.baseline(0, top), count, k.faint);
        }
        g.sxw(left, top - 1, right - left, 1, k.separator);
        clip(g, left, top, right - left, h - top);
        if (!status.isEmpty()) text(g, k, status, left + px(PAD), top + px(PAD), row, right - left - px(PAD * 2), k.dim);
        List<ResultRows.Row> rows = list.rows();
        int first = Math.max(0, (int) Math.floor(listScroll / row));
        for (int i = first; i < rows.size(); i++) {
            double y = top + i * row - listScroll;
            if (y > h) break;
            paintRow(g, k, rows.get(i), i, left, right, y, row);
        }
        double[] pin = pinnedHeader();
        if (pin != null) paintRow(g, k, rows.get((int) pin[0]), (int) pin[0], left, right, pin[1], row);
        if (dropInList && dropCollection != null) paintDropArea(g, k, left, right, h);
        g.Jib();
    }

    /** Tints what a drop would add to: the group of the collection under the pointer, or the whole list. */
    private void paintDropArea(mew g, Look k, double left, double right, double h) {
        double row = px(ROW), top = listTop();
        if (dropGroup < 0 || list.headerRow(dropGroup) < 0) {
            g.sxw(left, top, right - left, h - top, k.dropArea);
            return;
        }
        int from = list.headerRow(dropGroup), next = list.headerRow(dropGroup + 1);
        int to = next >= 0 ? next : list.rows().size();
        double y0 = Math.max(top, top + from * row - listScroll), y1 = Math.min(h, top + to * row - listScroll);
        if (y1 > y0) g.sxw(left, y0, right - left, y1 - y0, k.dropArea);
    }

    private void paintRow(mew g, Look k, ResultRows.Row r, int index, double left, double right, double y, double row) {
        if (r instanceof ResultRows.Header header) {
            g.sxw(left, y, right - left, row, k.background); // opaque, for the pinned copy
            g.sxw(left, y, right - left, row, k.groupBar);
            arrow(g, left + px(PAD), y, row, !header.folded(), k.dim);
            String count = Integer.toString(header.count());
            double cw = k.font.sxw(count).FUU();
            g.sxw(right - px(PAD) - cw, k.baseline(y, row), count, k.faint);
            text(g, k, header.title(), left + px(PAD) + px(ARROW), y, row, right - left - px(PAD * 3 + ARROW) - cw, k.text);
            return;
        }
        IndexHit hit = ((ResultRows.Entry) r).hit();
        boolean selected = index == list.selected();
        if (selected) roundRect(g, left + px(4), y + 1, right - left - px(8), row - 2, k.selection);
        String marks = slotMarks.getOrDefault(CompleteListing.key(hit), "");
        String detail = marks.isEmpty() ? detail(hit) : detail(hit).isEmpty() ? marks : marks + "    " + detail(hit);
        double detailWidth = detail.isEmpty() ? 0 : k.font.sxw(detail).FUU();
        if (!detail.isEmpty()) g.sxw(right - px(PAD) - detailWidth, k.baseline(y, row), detail, k.faint);
        double nameX = left + px(PAD) + px(ARROW);
        text(g, k, Names.display(hit), nameX, y, row, right - px(PAD) - detailWidth - px(12) - nameX, selected ? k.selectedText : k.text);
    }

    /** The faint text at a row's right: a plug-in's format. */
    private static String detail(IndexHit hit) {
        return hit.format().isEmpty() ? "" : hit.format().toUpperCase(java.util.Locale.ROOT);
    }

    /** Draws text left-aligned in a row, cut with an ellipsis to fit {@code max} pixels. */
    private static void text(mew g, Look k, String s, double x, double top, double height, double max, iK colour) {
        String fitted = fit(k.font, s, max);
        if (!fitted.isEmpty()) g.sxw(x, k.baseline(top, height), fitted, colour);
    }

    private static String fit(OMF font, String s, double max) {
        if (s == null || s.isEmpty() || max <= 0) return "";
        if (font.sxw(s).FUU() <= max) return s; // FUU(): the text's advance
        int lo = 0, hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (font.sxw(s.substring(0, mid) + "…").FUU() <= max) lo = mid;
            else hi = mid - 1;
        }
        return lo == 0 ? "" : s.substring(0, lo) + "…";
    }

    /** A small filled triangle: pointing down when open, right when closed. */
    private void arrow(mew g, double x, double y, double height, boolean open, iK colour) {
        double s = px(3.5), cx = x + px(4), cy = y + height / 2;
        g.Ac();
        if (open) {
            g.PDZ(cx - s, cy - s / 2); // move to
            g.sxw(cx + s, cy - s / 2); // line to
            g.sxw(cx, cy + s * 0.7);
        } else {
            g.PDZ(cx - s / 2, cy - s);
            g.sxw(cx - s / 2, cy + s);
            g.sxw(cx + s * 0.7, cy);
        }
        g.byo(); // close the path
        g.oUy(colour);
        g.Nr(); // fill
    }

    /** A ‹ or › button: a small triangle centred in its box. */
    private void chevron(mew g, double x, double y, double w, double h, boolean left, iK colour) {
        double s = px(3.5), cx = x + w / 2, cy = y + h / 2;
        g.Ac();
        if (left) {
            g.PDZ(cx + s / 2, cy - s);
            g.sxw(cx + s / 2, cy + s);
            g.sxw(cx - s * 0.7, cy);
        } else {
            g.PDZ(cx - s / 2, cy - s);
            g.sxw(cx - s / 2, cy + s);
            g.sxw(cx + s * 0.7, cy);
        }
        g.byo();
        g.oUy(colour);
        g.Nr();
    }

    private void roundRect(mew g, double x, double y, double w, double h, iK colour) {
        g.oUy(colour);
        g.upb(x, y, w, h, px(RADIUS)); // fill a rounded rectangle
    }

    // ---------- Mouse ----------

    /**
     * The gesture a press here would start. Bitwig also asks this on every mouse move (for the
     * cursor and hints), so it only builds the gesture; the gesture acts on the real press.
     */
    @Override
    public dtg PDZ(eqK button, double x, double y, eqJ mods, int clicks) {
        if (button != eqK.sxw) return null; // eqK.sxw: the main button
        try {
            double split = split();
            if (Math.abs(x - split) <= px(DIVIDER_GRAB)) return new DividerDrag();
            if (x < split) {
                int row = sideRowAt(y);
                return row < 0 ? null : new Click(() -> sideClick(row, x));
            }
            if (y < listTop()) { // the title bar: ‹ and ›
                double nx = x - (split + 1) - px(PAD);
                if (nx >= 0 && nx < px(NAV)) return new Click(this::back);
                if (nx >= px(NAV) && nx < px(NAV * 2)) return new Click(this::forward);
                return null;
            }
            int row = listRowAt(y);
            if (row < 0) return null;
            if (list.rows().get(row) instanceof ResultRows.Header) return options.alwaysOpen() ? null : new Click(() -> {
                list.toggle(row);
                clampScroll();
                Gcw();
            });
            return new ItemPress(row, clicks >= 1); // clicks: the clicks before this one (1: a double-click)
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("handling a click failed", t);
            return null;
        }
    }

    private void sideClick(int row, double x) {
        SideTree.Row r = side.rows().get(row);
        if (r.section()) {
            side.toggle(r.id());
        } else if (r.id().equals(NEW_COLLECTION)) {
            newCollection(null, null);
        } else {
            double arrowRight = px(PAD) + px(INDENT) * r.depth() + px(ARROW);
            if (r.expandable() && x < arrowRight) expand(r.id());
            else if (r.id().equals(side.selected())) show(r.id(), true); // the shown node again: read afresh
            else go(r.id());
        }
        clampScroll();
        Gcw();
    }

    /** A press that acts once, on the real press. */
    private final class Click extends dtg {
        private final Runnable action;
        private boolean pressed;

        Click(Runnable action) {
            this.action = action;
        }

        @Override
        public void sxw(dKW press) {
            if (pressed) return;
            pressed = true;
            ju_(); // the list takes the keyboard focus
            safely("a click", action);
        }
    }

    /** A press on an item: selects it, a double-click inserts it, and dragging drags it into Bitwig. */
    private final class ItemPress extends dKe {
        private final int row;
        private final boolean second;
        private boolean pressed;

        ItemPress(int row, boolean second) {
            this.row = row;
            this.second = second;
        }

        @Override
        public void sxw(dKW press) {
            super.sxw(press); // the drag source's own handling of the press
            if (pressed) return;
            pressed = true;
            draggedHit = null; // a drag that never reported its end
            dragContents = null;
            ju_(); // the list takes the keyboard focus
            notice = "";
            safely("selecting", () -> {
                list.select(row);
                Gcw();
                if (second) insertSelected();
                else previewSelected();
            });
        }

        /** The drag starts: it carries the item as Bitwig's browser drags a result. */
        @Override
        public void sxw(epY contents) {
            safely("dragging", () -> {
                IndexHit hit = list.rows().get(row) instanceof ResultRows.Entry e ? e.hit() : null;
                if (hit == null) return;
                if (panel.dragLibraryItems(List.of(hit), contents)) {
                    draggedHit = hit;
                    dragContents = contents;
                    droppedHere = false;
                } else {
                    SimpleBrowser.MOD.log("Bitwig refused to drag " + hit.key());
                }
            });
        }

        /** The drag ended: a use, unless it was cancelled or went into a collection. */
        @Override
        public void sxw(HCJ result, boolean done, epR contents) {
            super.sxw(result, done, contents);
            safely("ending a drag", () -> {
                if (draggedHit != null && result != null && result != HCJ.sxw && !droppedHere) UsageStore.record(draggedHit);
                draggedHit = null;
                dragContents = null;
            });
        }
    }

    private void insertSelected() {
        IndexHit hit = list.selectedHit();
        if (hit == null) return;
        if (panel.insert(hit)) UsageStore.record(hit);
        else SimpleBrowser.MOD.log("Bitwig refused to insert " + hit.key());
    }

    /** Dragging the divider sets the sidebar's width, kept for next time. */
    private final class DividerDrag extends dtg {
        @Override
        public boolean jC_() {
            return true; // asks for the moves while pressed
        }

        @Override
        public void sxw(dKW press) {
        }

        @Override
        public void sxw(dLb move) {
            safely("resizing the sidebar", () -> {
                double units = move.dKC() / OD1(); // dKC(): the pointer's x in the widget
                sideWidth = Math.max(SIDE_MIN, Math.min(units, (vN() - px(LIST_MIN)) / OD1()));
                Gcw();
            });
        }

        @Override
        public void sxw(dKX release) {
            SimpleBrowser.SETTINGS.putInt(SIDE_WIDTH, (int) Math.round(sideWidth));
            super.sxw(release); // Bitwig's own end of the gesture
        }
    }

    // ---------- Wheel and trackpad ----------

    @Override
    public dtm sxw(double x, double y, hGj axis, eqJ mods) {
        return scroller(x);
    }

    @Override
    public dtm PDZ(double x, double y, hGj axis, eqJ mods) {
        return scroller(x);
    }

    /** Scrolls the pane under the pointer by the event's exact distance (as Bitwig's smooth scrolling reads it). */
    private dtm scroller(double x) {
        boolean inSide = x < split();
        return new dtm(this) {
            @Override
            public void sxw(dLc event) {
                safely("scrolling", () -> {
                    if (event.i().sxw()) return; // i(): the axis; sxw(): horizontal. Nothing scrolls sideways.
                    double distance = event.idn() * OD1(); // idn(): the exact vertical distance
                    if (inSide) sideScroll += distance;
                    else listScroll += distance;
                    clampScroll();
                    Gcw();
                });
            }
        };
    }

    // ---------- Search ----------

    /** Narrows the shown node's list to what matches {@code text} (BrowserView's field, as typed). */
    void search(String text) {
        String q = text == null ? "" : text.trim();
        if (q.equals(query)) return;
        query = q;
        searchFolds.clear();
        listScroll = 0;
        applyFilter();
    }

    /** What clears the search field (BrowserView's), for Escape in the list. */
    void onClearSearch(Runnable clear) {
        clearSearch = clear;
    }

    /** Shows the shown node's groups as the search narrows them; while searching, the first match is selected. */
    private void applyFilter() {
        List<Group> groups = Search.filter(arranged(), query);
        Set<String> folded = options.alwaysOpen() ? new HashSet<>() : query.isEmpty() || shownNode == null ? foldsOf(shownNode) : searchFolds;
        list.set(groups, folded, options.grouped());
        if (!query.isEmpty() && list.selected() < 0) list.move(1); // so Enter inserts the best guess
        status = loading ? "Loading…" : list.itemCount() > 0 ? "" : query.isEmpty() ? "Nothing here" : "No matches for “" + query + "”";
        clampScroll();
        Gcw();
    }

    private String countText() {
        if (!notice.isEmpty()) return notice;
        int shown = list.itemCount(), total = 0;
        for (Group g : unfiltered) total += g.items().size();
        Category category = Category.ofNode(shownNode);
        boolean capped = category != null ? LibraryCache.capped(category) : shownNode != null && shownNode.startsWith(PLACE) && folderCapped;
        String all = total + (capped ? "+" : ""); // the library, or the folder listing, stopped there
        if (!query.isEmpty()) return shown + " of " + all;
        return all + (total == 1 ? " item" : " items");
    }

    // ---------- Keys ----------

    /** A key while the list has the focus; what it doesn't use goes up to BrowserView. */
    @Override
    public boolean PDZ(eqG event) {
        try {
            if (key(event, false)) return true;
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("handling a key failed", t);
        }
        return super.PDZ(event);
    }

    /**
     * Handles a key for the list. {@code fromSearch}: it came up from the search field, which keeps
     * Space for typing. Only keys without modifiers: Bitwig keeps Cmd+↑ and the like.
     */
    boolean key(eqG event, boolean fromSearch) {
        eqD k = event.FUU(); // the key
        eqJ mods = event.hHo(); // the held modifiers
        if (k == null) return false;
        if (k.equals(eqI.kyO)) return back();     // the Back key
        if (k.equals(eqI.ANt)) return forward();  // the Forward key
        if (mods != null && mods.equals(eqJ.KvU)) { // Cmd alone
            if (k.equals(eqI.kl)) return back();     // Cmd+[
            if (k.equals(eqI.sxy)) return forward(); // Cmd+]
            if (k.equals(eqI.cyM)) return panel.focusSearch(); // Cmd+F: the search field
            return false;
        }
        if (!fromSearch && mods != null && mods.equals(eqJ.t3)) { // Alt alone (the search field moves by words with it)
            if (k.equals(eqI.MsL)) return back();    // Alt+Left
            if (k.equals(eqI.XUJ)) return forward(); // Alt+Right
            return false;
        }
        if (mods != null && !mods.equals(eqJ.oUy)) return false; // eqJ.oUy: none; Bitwig keeps the rest
        if (k.equals(eqI.CKY)) return move(1);    // Down
        if (k.equals(eqI.bli)) return move(-1);   // Up
        if (k.equals(eqI.ibR)) return move(10);   // Page Down
        if (k.equals(eqI.Kha)) return move(-10);  // Page Up
        if (k.equals(eqI.rWO)) {                  // Enter
            insertSelected();
            return list.selectedHit() != null;
        }
        if (k.equals(eqI.vK)) {                   // Escape
            if (query.isEmpty()) return false;
            clearSearch.run();
            search("");
            return true;
        }
        int slot = fromSearch ? 0 : slotKey(k);  // 1–9 (typed into the search field there)
        if (slot > 0) return toggleSlot(slot);
        if (!fromSearch && k.equals(eqI.zYy)) {   // Space
            togglePreview();
            return true;
        }
        return false;
    }

    private boolean move(int delta) {
        notice = "";
        int row = list.move(delta);
        if (row < 0) return false;
        reveal(row);
        previewSelected();
        Gcw();
        return true;
    }

    /** Scrolls so a row is in view, below the pinned header. */
    private void reveal(int row) {
        double r = px(ROW), view = COd() - listTop();
        double top = row * r;
        if (top - r < listScroll) listScroll = top - r;
        else if (top + r > listScroll + view) listScroll = top + r - view;
        clampScroll();
    }

    // ---------- Preview ----------

    private static final Set<String> PREVIEWABLE = Set.of("samples", "clips", "multisamples");

    private static boolean previewable(IndexHit hit) {
        return hit != null && hit.file() != null && PREVIEWABLE.contains(hit.kind());
    }

    /** Previews the selection if it is a sample or a clip; otherwise stops a preview that plays. */
    private void previewSelected() {
        IndexHit hit = list.selectedHit();
        if (previewable(hit)) {
            if (!panel.preview(hit.file())) SimpleBrowser.MOD.log("Bitwig didn't preview " + hit.file());
        } else if (panel.previewPlaying()) {
            panel.stopPreview();
        }
    }

    private void togglePreview() {
        if (panel.previewPlaying()) panel.stopPreview();
        else previewSelected();
    }

    // ---------- Collections ----------

    private static Collections collections() {
        return CollectionStore.get();
    }

    /** The collection a sidebar node shows, or null. */
    private static Collections.Collection collectionOf(String nodeId) {
        return nodeId != null && nodeId.startsWith(COLLECTION) ? collections().get(nodeId.substring(COLLECTION.length())) : null;
    }

    private void showCollection(String nodeId) {
        Collections.Collection c = collectionOf(nodeId);
        if (c == null) { // deleted meanwhile
            show(Category.INSTRUMENTS.nodeId(), false);
            return;
        }
        ++showing; // drops a library answer still on its way for an earlier click
        side.select(nodeId);
        SimpleBrowser.SETTINGS.put(LAST_NODE, nodeId);
        if (!nodeId.equals(shownNode)) {
            listScroll = 0;
            shownNode = nodeId;
        }
        unfiltered = collections().groups(c.id());
        groupOwners = collections().groupOwners(c.id());
        loading = false;
        title = collections().path(c.id());
        applyFilter();
        if (unfiltered.isEmpty() && query.isEmpty()) status = "Empty. Drop items here, right-click an item › Add to collection, or select one and press "
                + (collections().slotOf(c.id()) > 0 ? collections().slotOf(c.id()) : "1–9") + ".";
    }

    /** Rebuilds the COLLECTIONS section and the 1–9 marks from the store. */
    private void refreshCollections() {
        Collections cs = collections();
        List<SideTree.Branch> branches = new ArrayList<>();
        for (Collections.Collection c : cs.roots()) branches.add(branch(cs, c));
        branches.add(new SideTree.Branch(NEW_COLLECTION, "New collection…", -1, List.of()));
        side.tree(COLLECTIONS, branches);
        Map<String, String> marks = new HashMap<>();
        List<Collections.Collection> slots = cs.slots();
        for (int i = 0; i < slots.size(); i++) {
            String digit = Integer.toString(i + 1);
            for (IndexHit h : slots.get(i).items()) marks.merge(CompleteListing.key(h), digit, (a, b) -> a + " " + b);
        }
        slotMarks = marks;
    }

    private static SideTree.Branch branch(Collections cs, Collections.Collection c) {
        List<SideTree.Branch> children = new ArrayList<>();
        for (Collections.Collection child : c.children()) children.add(branch(cs, child));
        int slot = cs.slotOf(c.id());
        String label = slot > 0 ? slot + "   " + c.name() : c.name();
        return new SideTree.Branch(COLLECTION + c.id(), label, cs.count(c.id()), children);
    }

    /** The store changed (here or in another Simple Browser): redraw the section, and the list if it shows a collection. */
    private void collectionsChanged() {
        if (!panel.live()) return;
        refreshCollections();
        if (shownNode != null && shownNode.startsWith(COLLECTION)) {
            String keep = notice;
            showCollection(shownNode);
            notice = keep;
        }
        clampScroll();
        Gcw();
    }

    /** The slot a number key stands for: 1–9, or 0 for any other key. */
    private static int slotKey(eqD k) {
        eqD[] digits = {eqI.idn, eqI.nQn, eqI.G3A, eqI.KoX, eqI.KBl, eqI.i3E, eqI.QOQ, eqI.gs, eqI.oWP}; // the keys 1–9
        for (int i = 0; i < digits.length; i++) if (k.equals(digits[i])) return i + 1;
        return 0;
    }

    /** Adds the selected item to the numbered collection, or takes it out. */
    private boolean toggleSlot(int slot) {
        IndexHit hit = list.selectedHit();
        if (hit == null) return false;
        List<Collections.Collection> slots = collections().slots();
        if (slot > slots.size()) {
            notice = "No collection " + slot + " yet";
            Gcw();
            return true;
        }
        toggle(slots.get(slot - 1), hit);
        return true;
    }

    private void toggle(Collections.Collection c, IndexHit hit) {
        boolean in = collections().toggle(c.id(), hit);
        notice = (in ? "Added to " : "Removed from ") + c.name();
        CollectionStore.changed();
    }

    /**
     * Right-click goes to the deepest widget under the pointer that says it has a menu (ja_; Bitwig's
     * default is no, which sent the click on to Bitwig's own browser panel and its Snapshots menu).
     */
    @Override
    public boolean ja_() {
        return true;
    }

    /** No rows from the widgets around this one: Bitwig's browser rows are about its own view, not this one. */
    @Override
    public boolean jb_() {
        return false;
    }

    /** Right-click: Bitwig asks for the menu's rows and shows it if there are any. */
    @Override
    public void sxw(dMg menu, double x, double y, eqJ mods) {
        safely("filling the menu", () -> {
            if (x < split()) sideMenu(menu, sideRowAt(y));
            else listMenu(menu, listRowAt(y));
        });
    }

    private void sideMenu(dMg menu, int row) {
        SideTree.Row r = row < 0 ? null : side.rows().get(row);
        Collections.Collection c = r == null ? null : collectionOf(r.id());
        if (c != null) {
            String id = c.id();
            menu.sxw("New collection inside “" + c.name() + "”…", () -> newCollection(id, null));
            menu.sxw("Rename…", () -> rename(id));
            menu.xIQ(); // a separator
            colourMenu(menu.oUy("Colour"), r.id());
            iconMenu(menu.oUy("Icon"), r.id());
            menu.xIQ();
            menu.sxw("Delete “" + c.name() + "”…", () -> delete(id));
        } else if (r == null || r.id().equals(COLLECTIONS) || r.id().equals(NEW_COLLECTION)) {
            menu.sxw("New collection…", () -> newCollection(null, null));
        } else if (r.id().startsWith(PLACE)) {
            File folder = folderOf(r.id());
            menu.sxw("Show in Finder", () -> panel.revealInFileManager(folder));
            menu.xIQ();
            iconMenu(menu.oUy("Icon"), r.id());
        } else if (hasIcon(r.id())) { // a category
            iconMenu(menu.oUy("Icon"), r.id());
        }
    }

    /** The Icon sub-menu: Default, then Bitwig's browser icons in groups, each row showing its icon. */
    private void iconMenu(dMg menu, String nodeId) {
        String chosen = AppearanceStore.get().icon(nodeId);
        menu.sxw("Default", () -> setIcon(nodeId, null), new Tick(chosen == null));
        menu.xIQ();
        for (String group : Appearance.ICON_GROUPS) {
            String first = null;
            for (Appearance.Icon i : Appearance.ICONS) if (first == null && i.group().equals(group)) first = i.path();
            dMg sub = menu.sxw(group, first); // a sub-menu with an icon
            for (Appearance.Icon i : Appearance.ICONS) {
                if (!i.group().equals(group)) continue;
                dLw row = sub.sxw(i.label(), () -> setIcon(nodeId, i.path()), new Tick(i.path().equals(chosen)));
                row.Cwy(i.path()); // the row's icon, a path under Bitwig's icons folder
            }
        }
    }

    /** The Colour sub-menu: None, then Bitwig's panel colours (a theme may change them). */
    private void colourMenu(dMg menu, String nodeId) {
        String chosen = AppearanceStore.get().colour(nodeId);
        menu.sxw("None", () -> setColour(nodeId, null), new Tick(chosen == null));
        menu.xIQ();
        for (Appearance.Colour c : Appearance.COLOURS) {
            menu.sxw(c.label(), () -> setColour(nodeId, c.theme()), new Tick(c.theme().equals(chosen)));
        }
    }

    private void setIcon(String nodeId, String path) {
        safely("choosing an icon", () -> {
            if (AppearanceStore.get().setIcon(nodeId, path)) AppearanceStore.changed();
        });
    }

    private void setColour(String nodeId, String theme) {
        safely("choosing a colour", () -> {
            if (AppearanceStore.get().setColour(nodeId, theme)) AppearanceStore.changed();
        });
    }

    private void listMenu(dMg menu, int row) {
        if (row < 0 || !(list.rows().get(row) instanceof ResultRows.Entry entry)) {
            optionsMenu(menu); // the title bar, a header or empty space
            return;
        }
        list.select(row);
        Gcw();
        IndexHit hit = entry.hit();
        dMg add = menu.oUy("Add to collection"); // a sub-menu
        addRows(add, collections().roots(), hit);
        if (!collections().roots().isEmpty()) add.xIQ();
        add.sxw("New collection…", () -> newCollection(null, hit));
        Collections.Collection shown = collectionOf(shownNode);
        Collections.Collection in = shown == null ? null : options.grouped()
                ? collections().get(groupOwners.get(list.groups().get(entry.group()).title()))
                : ownerOf(shown, hit);
        if (in != null) {
            menu.sxw("Remove from “" + in.name() + "”", () -> safely("removing from a collection", () -> {
                collections().remove(in.id(), hit);
                notice = "Removed from " + in.name();
                CollectionStore.changed();
            }));
        }
        if (hit.file() != null) menu.sxw("Show in Finder", () -> panel.revealInFileManager(hit.file()));
        menu.xIQ();
        optionsMenu(menu.oUy("List options"));
    }

    /** The collection, the shown one or one inside it, that holds the item itself (for a flat list). */
    private Collections.Collection ownerOf(Collections.Collection shown, IndexHit hit) {
        if (collections().contains(shown.id(), hit)) return shown;
        for (Collections.Collection c : collections().all()) if (isInside(c, shown) && collections().contains(c.id(), hit)) return c;
        return null;
    }

    // ---------- List options ----------

    private void optionsMenu(dMg menu) {
        menu.sxw("Group items", () -> setOptions(options.withGrouped(!options.grouped())), new Tick(options.grouped()));
        menu.sxw("Keep groups open", () -> setOptions(options.withAlwaysOpen(!options.alwaysOpen())), new Tick(options.alwaysOpen()));
        menu.xIQ();
        menu.sxw("Sort by name", () -> setOptions(options.withSort(ListOptions.Sort.NAME)), new Tick(options.sort() == ListOptions.Sort.NAME));
        menu.sxw("Sort by most used", () -> setOptions(options.withSort(ListOptions.Sort.MOST_USED)),
                new Tick(options.sort() == ListOptions.Sort.MOST_USED));
        menu.xIQ();
        menu.sxw("Forget how often items were used…", () -> confirm("Forget how often items were used?", () -> {
            UsageStore.clear();
            arranged = null;
            applyFilter();
        }));
    }

    private void setOptions(ListOptions o) {
        safely("changing the list options", () -> {
            options = o;
            SimpleBrowser.SETTINGS.putBoolean("grouped", o.grouped());
            SimpleBrowser.SETTINGS.putBoolean("alwaysOpen", o.alwaysOpen());
            SimpleBrowser.SETTINGS.put("sort", o.sort().name());
            applyFilter();
        });
    }

    private static ListOptions loadOptions() {
        try {
            ListOptions.Sort sort = ListOptions.Sort.valueOf(SimpleBrowser.SETTINGS.get("sort", ListOptions.Sort.NAME.name()));
            return new ListOptions(SimpleBrowser.SETTINGS.getBoolean("grouped", true), SimpleBrowser.SETTINGS.getBoolean("alwaysOpen", false), sort);
        } catch (Throwable t) {
            return ListOptions.DEFAULT;
        }
    }

    /** The shown node's groups as the options show them; worked out again only when they or the options change. */
    private List<Group> arranged() {
        if (arranged == null || arrangedFrom != unfiltered || !options.equals(arrangedWith)) {
            arranged = options.arrange(unfiltered, UsageStore.get(), title);
            arrangedFrom = unfiltered;
            arrangedWith = options;
        }
        return arranged;
    }

    // ---------- Back and forward ----------

    /** Shows a node and records it in the history. */
    private void go(String nodeId) {
        history.visit(nodeId);
        show(nodeId, false);
    }

    private boolean exists(String nodeId) {
        if (nodeId != null && nodeId.startsWith(PLACE)) return folderOf(nodeId).isDirectory();
        return nodeId != null && (Category.ofNode(nodeId) != null || collectionOf(nodeId) != null);
    }

    // ---------- Dropping onto a collection ----------

    /**
     * Bitwig asks, on each move of a drag over this widget, which target takes it (x and y in the
     * widget). With something a collection can hold, it is ours over a collection in the sidebar,
     * and over the list while it shows a collection: then the drop goes to the collection whose
     * group is under the pointer (a collection inside the shown one), else to the shown one.
     */
    @Override
    public dKj PDZ(double x, double y, epR data) {
        String over = null;
        boolean inList = false;
        int group = -1;
        try {
            if (droppable(data)) {
                if (x < split()) {
                    int row = sideRowAt(y);
                    Collections.Collection c = row < 0 ? null : collectionOf(side.rows().get(row).id());
                    if (c != null) over = c.id();
                } else if (y >= listTop() && collectionOf(shownNode) != null) {
                    inList = true;
                    over = collectionOf(shownNode).id();
                    int row = listRowAt(y);
                    if (row >= 0 && options.grouped()) {
                        int g = list.rows().get(row).group();
                        String owner = groupOwners.get(list.groups().get(g).title());
                        if (owner != null && collections().get(owner) != null) {
                            over = owner;
                            group = g;
                        }
                    }
                }
            }
        } catch (Throwable t) {
            SimpleBrowser.MOD.log("checking a drag failed", t);
        }
        if (!java.util.Objects.equals(over, dropCollection) || inList != dropInList || group != dropGroup) {
            dropCollection = over;
            dropInList = over != null && inList;
            dropGroup = over == null ? -1 : group;
            Gcw();
        }
        if (over == null) return super.PDZ(x, y, data);
        dropData = data;
        return drop;
    }

    /** Whether a drag may carry something a collection can hold: the list's own item, or files. */
    private boolean droppable(epR data) {
        return data != null && (draggedHit != null || data.sxw(File.class) || data.sxw(java.net.URI.class));
    }

    /** What a drop gives a collection: the list's own item, else the files Bitwig can use. */
    private List<IndexHit> dropped(epR data) {
        if (data == null) return List.of();
        List<File> files = new ArrayList<>();
        if (data.sxw(File.class)) for (Object o : data.oUy(File.class)) if (o instanceof File f) files.add(f);
        if (data.sxw(java.net.URI.class)) {
            for (Object o : data.oUy(java.net.URI.class)) {
                try {
                    if (o instanceof java.net.URI u && "file".equals(u.getScheme())) files.add(new File(u));
                } catch (IllegalArgumentException notAFile) {
                    // a URI that names no local file
                }
            }
        }
        if (draggedHit != null && (data == dragContents || files.isEmpty())) return List.of(draggedHit);
        List<IndexHit> hits = new ArrayList<>();
        for (File f : files) {
            String kind = Folders.kindOf(f.getName());
            if (kind != null && f.isFile()) hits.add(new IndexHit(f, f.getName(), kind));
        }
        return hits;
    }

    /** The drop target over a collection: it shows as highlighted, and a drop adds what the drag carries. */
    private final class CollectionDrop implements dKj {
        @Override
        public dws tUk() {
            return BrowserWidget.this;
        }

        @Override
        public void sxw(dKM enter) {
            Gcw();
        }

        @Override
        public HCJ sxw(dKO over) {
            return dropCollection != null ? HCJ.oUy : HCJ.sxw; // copy, or not here
        }

        @Override
        public void sxw(dKN exit) {
            dropCollection = null;
            dropInList = false;
            dropGroup = -1;
            Gcw();
        }

        @Override
        public HCJ sxw(dKQ event) {
            String id = dropCollection;
            dropCollection = null;
            dropInList = false;
            dropGroup = -1;
            HCJ[] result = {HCJ.sxw};
            safely("dropping onto a collection", () -> {
                Collections.Collection c = collections().get(id);
                epR data = event.PDZ() != null ? event.PDZ() : dropData;
                List<IndexHit> hits = dropped(data);
                if (c == null) return;
                if (hits.isEmpty()) {
                    notice = "Nothing a collection can hold";
                    return;
                }
                int added = 0;
                for (IndexHit hit : hits) if (collections().add(c.id(), hit)) added++;
                notice = added == 0 ? "Already in " + c.name() : (added == 1 ? "Added to " : "Added " + added + " to ") + c.name();
                if (hits.size() == 1 && hits.get(0) == draggedHit) droppedHere = true;
                if (added > 0) CollectionStore.changed();
                result[0] = HCJ.oUy;
            });
            dropData = null;
            Gcw();
            return result[0];
        }
    }

    // ---------- Places: Bitwig's content locations and the project's folder ----------

    private void addPlaces() {
        places.clear();
        places.addAll(panel.contentLocations());
        File project = panel.projectFolder();
        projectPlace = project == null ? null : new ContentLocation(project, "Current project");
        if (projectPlace != null) places.add(projectPlace);
        for (ContentLocation place : places) {
            String name = place.name() == null || place.name().isBlank() ? place.folder().getName() : place.name();
            side.node(PLACES, PLACE + place.folder().getPath(), name, true);
        }
    }

    private static File folderOf(String nodeId) {
        return new File(nodeId.substring(PLACE.length()));
    }

    /** The folder's place's name, then the folders down to it: "Samples  ›  Drums  ›  Kicks". */
    private String folderTitle(File folder) {
        String path = folder.getPath();
        ContentLocation best = null;
        for (ContentLocation place : places) {
            String root = place.folder().getPath();
            if ((path.equals(root) || path.startsWith(root + File.separator))
                    && (best == null || root.length() > best.folder().getPath().length())) best = place;
        }
        if (best == null) return folder.getName();
        String rest = path.substring(best.folder().getPath().length());
        String name = best.name() == null || best.name().isBlank() ? best.folder().getName() : best.name();
        StringBuilder title = new StringBuilder(name);
        for (String part : rest.split(java.util.regex.Pattern.quote(File.separator))) if (!part.isEmpty()) title.append("  ›  ").append(part);
        return title.toString();
    }

    /** Shows the folder's files: its own, then each subfolder's, read off the UI thread. */
    private void showFolder(String nodeId) {
        File folder = folderOf(nodeId);
        int token = ++showing;
        side.select(nodeId);
        SimpleBrowser.SETTINGS.put(LAST_NODE, nodeId);
        if (!nodeId.equals(shownNode)) {
            listScroll = 0;
            shownNode = nodeId;
        }
        title = folderTitle(folder);
        unfiltered = List.of();
        folderCapped = false;
        loading = true;
        applyFilter();
        DISK.execute(() -> {
            Folders.Contents contents;
            try {
                contents = Folders.contents(folder);
            } catch (Throwable t) {
                SimpleBrowser.MOD.log("reading " + folder + " failed", t);
                contents = new Folders.Contents(List.of(), false);
            }
            Folders.Contents read = contents;
            FD.sxw(() -> {
                if (token != showing || !panel.live()) return;
                safely("showing " + folder, () -> {
                    unfiltered = read.groups();
                    folderCapped = read.capped();
                    loading = false;
                    applyFilter();
                    if (unfiltered.isEmpty() && query.isEmpty()) status = "No files Bitwig can use here";
                });
            });
        });
    }

    /** Expands a folder's node, reading its subfolders first (off the UI thread). */
    private void expandFolder(String nodeId) {
        if (side.expanded(nodeId)) {
            side.toggle(nodeId);
            return;
        }
        side.expand(nodeId, true);
        File folder = folderOf(nodeId);
        DISK.execute(() -> {
            List<File> subfolders;
            try {
                subfolders = Folders.subfolders(folder);
            } catch (Throwable t) {
                SimpleBrowser.MOD.log("reading " + folder + " failed", t);
                subfolders = List.of();
            }
            List<SideTree.Child> children = new ArrayList<>(subfolders.size());
            for (File f : subfolders) children.add(new SideTree.Child(PLACE + f.getPath(), f.getName(), -1));
            FD.sxw(() -> {
                if (!panel.live()) return;
                safely("listing " + folder, () -> {
                    side.children(nodeId, children, true);
                    clampScroll();
                    Gcw();
                });
            });
        });
    }

    private boolean back() {
        String id = history.back(this::exists);
        if (id == null) return false;
        show(id, false);
        Gcw();
        return true;
    }

    private boolean forward() {
        String id = history.forward(this::exists);
        if (id == null) return false;
        show(id, false);
        Gcw();
        return true;
    }

    /** One row per collection, ticked where the item is; a collection with collections inside is a sub-menu. */
    private void addRows(dMg menu, List<Collections.Collection> level, IndexHit hit) {
        for (Collections.Collection c : level) {
            Tick in = new Tick(collections().contains(c.id(), hit));
            Runnable action = () -> safely("adding to a collection", () -> toggle(c, hit));
            if (c.children().isEmpty()) {
                menu.sxw(c.name(), action, in);
            } else {
                dMg sub = menu.oUy(c.name());
                sub.sxw("“" + c.name() + "” itself", action, in);
                sub.xIQ();
                addRows(sub, c.children(), hit);
            }
        }
    }

    /** Asks for a name and makes a collection (inside {@code parentId}, or at the top); adds {@code hit} to it if given. */
    private void newCollection(String parentId, IndexHit hit) {
        Collections.Collection parent = collections().get(parentId);
        String title = parent == null ? "New collection" : "New collection inside “" + parent.name() + "”";
        askName(title, null, name -> {
            Collections.Collection c = collections().create(parentId, name);
            if (c == null) return;
            if (parent != null) side.expand(COLLECTION + parent.id(), true);
            if (hit != null) {
                collections().add(c.id(), hit);
                notice = "Added to " + c.name();
                CollectionStore.changed();
            } else {
                CollectionStore.changed();
                go(COLLECTION + c.id());
            }
        });
    }

    private void rename(String id) {
        Collections.Collection c = collections().get(id);
        if (c == null) return;
        askName("Rename “" + c.name() + "”", c.name(), name -> {
            if (collections().rename(id, name)) CollectionStore.changed();
        });
    }

    private void delete(String id) {
        Collections.Collection c = collections().get(id);
        if (c == null) return;
        int items = collections().count(id), inside = collections().all().stream().filter(o -> isInside(o, c)).toList().size();
        String what = items + (items == 1 ? " item" : " items") + (inside == 0 ? "" : " and " + inside + (inside == 1 ? " collection" : " collections") + " inside");
        confirm("Delete “" + c.name() + "” (" + what + ")?", () -> {
            List<String> gone = new ArrayList<>();
            gone.add(c.id());
            for (Collections.Collection o : collections().all()) if (isInside(o, c)) gone.add(o.id());
            if (!collections().delete(id)) return;
            CollectionStore.changed();
            boolean forgot = false;
            for (String g : gone) forgot |= AppearanceStore.get().forget(COLLECTION + g);
            if (forgot) AppearanceStore.changed();
        });
    }

    private static boolean isInside(Collections.Collection o, Collections.Collection c) {
        for (Collections.Collection p = o.parent(); p != null; p = p.parent()) if (p == c) return true;
        return false;
    }

    /** Bitwig's small dialog with a text field: OK passes the name on (a blank one keeps the dialog open). */
    private void askName(String title, String initial, Consumer<String> done) {
        eea text = initial == null ? new eea(64) : new eea(initial); // the field's text
        eeP field = eeP.t3(text);    // a one-line editor on it (6.1.4: ecV.hUR)
        dXW body = dXW.vKZ();        // a column (6.1.4: dWb.qFI)
        body.gs(field);
        dvk dialog = dvk.ibR();      // 6.1.4: dtX.ycx
        dialog.oWP(title);           // the title (6.1.4: MJ)
        dialog.FUU((dws) body);      // the content, as a widget: FUU(dXW) is another method (6.1.4: IwV((dve) body))
        dialog.GKD(true);            // show OK (6.1.4: BDm)
        dialog.sPF(true);            // show Cancel (6.1.4: jFL)
        dialog.oUy((dzS) field);     // the field has the focus (6.1.4: Hnt)
        dialog.Skw.oUy(() -> safely("naming a collection", () -> { // OK (6.1.4: ODA.Hnt)
            String name = text.cyM();
            if (name == null || name.isBlank()) return;
            dialog.ke_();            // close (6.1.4: ke_)
            done.accept(name);
        }));
        dialog.upb((dws) this);      // show it, next to this widget (6.1.4: FzB)
    }

    /** Bitwig's small dialog asking OK or Cancel. */
    private void confirm(String title, Runnable action) {
        dvk dialog = dvk.ibR();
        dialog.oWP(title);
        dialog.FUU((dws) dXW.vKZ()); // an empty content
        dialog.GKD(true);
        dialog.sPF(true);
        dialog.Skw.oUy(() -> safely("confirming", () -> {
            dialog.ke_();
            action.run();
        }));
        dialog.upb((dws) this);
    }

    // ---------- Failures ----------

    private static void safely(String what, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            SimpleBrowser.MOD.log(what + " failed", t);
        }
    }
}
