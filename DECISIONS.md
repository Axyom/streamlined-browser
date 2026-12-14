# Decisions

## 2026-12-14: A custom list, not Bitwig's results list

The view uses Framework: Browser's `View.content`: one widget of our own fills the Browser panel. It does not use `View.results`, which keeps Bitwig's native results list.

**Why:** the native list can't show or filter by our own metadata: tags, key, auto-categories, nested collections shown as open groups. Those are the point of the mod.

**Cost:** we draw the rows ourselves from Bitwig's widget classes, so there is more UI code. Insert, drag and preview still go through the framework's panel helpers (`insert`, `dragLibraryItems`, `preview`).

**Staging:**

1. Sidebar and grouped list, collections, history, keyboard.
2. Tags, auto-categories, smart collections.
3. Key and BPM scan.

## 2026-12-14: Built against Bitwig 6.1.10 (macOS)

`built_against` is `{"bitwig_version": "6.1.10", "platform": "macos", "architecture": "universal"}`, the build installed here. BML uses a mod's names as written when they match the installed build, so nothing gets translated on this Mac.

**Cost:** the installed map packs have no remap from macOS 6.1.10 to any other build, so for now the mod loads on 6.1.10 only. The published mods are written in Windows 6.1.4 names, and BML translates them for every supported build. Publishing later means porting the source to 6.1.4 names with `BML/tools/porter/SourcePorter.java`, which needs Bitwig 6.1.4's jars. They aren't on this Mac, and Bitwig's download server no longer serves 6.1.4.

**How we read the reference code:** `Mods/pre-5-style-side-browser` and the other mods use 6.1.4 names. `tools/bwname.py` translates each name through the map pack's `windows-6.1.4__macos-6.1.10` remap. Every Bitwig name in our source carries a comment with its 6.1.4 name, so a port back is mechanical.

## 2026-12-14: Toolchain: Temurin JDK 25.0.4.1, unpacked in the workspace

Bitwig 6.1.10's classes are Java 25 class files (version 69). The mod kit's compile jar keeps them as they are, and JDK 22's javac refuses to read them. Options:

- **JDK 25 (chosen):** the toolchain the SDK assumes. 25.0.4.1 is the exact version BML's `build_mod.py` checks for, and the version of the Java that Bitwig 6.1.10 bundles.
- Rewrite the compile jar's class-file versions to 66 so JDK 22 accepts them: rejected. It works around the toolchain, and nothing in the SDK supports it.

The JDK is unpacked into `../jdk/` rather than installed in `/Library/Java`, so it doesn't change which `java` other projects get, and it needs no admin password.

## 2026-12-14: Stage 1 ships in three testable steps

1. **Sidebar and grouped list:** CATEGORIES (Instruments, Audio FX, Note FX, Plug-ins, Presets, Samples, Clips). Clicking a category shows its items as open groups, and its groups become its sidebar children. Group headers fold. Click selects, double-click inserts, the wheel scrolls, and the divider drags.
2. **Search, keyboard, preview, drag:** a search field, ↑↓/Enter/Space, sample preview, and dragging items into Bitwig.
3. **Collections, places, history:** unlimited nested collections saved in the mod's data folder (a `preserve` resource), add by 1–9 / menu / dragging rows onto the sidebar, PLACES, and back/forward.

Each step is built, offline-checked and tried in Bitwig before the next.

## 2026-12-14: One custom-drawn widget for sidebar and list

Both panes are painted by one widget of ours (as Mix Map paints its stage and list), not built from Bitwig's tree/list widgets.

**Why:** the mockup's list has things Bitwig's tree widget doesn't do: group headers that fold and stay pinned while scrolling, item details on the right, and dragging rows onto sidebar collections. That last one is simple inside one widget. Mix Map shows that a painted, scrolling list works in this toolkit.

**Cost:** we do our own scrolling, hit-testing and hover, and take colours and fonts from Bitwig's theme so the view follows it. The search field (step 2) will be Bitwig's own text field, for native text editing.

## 2026-12-14: The model is plain Java, tested without Bitwig

`model/` (categories, grouping, the list's rows with folding and selection, the sidebar tree) imports no Bitwig class. `tools/test-mod.sh simple-browser` compiles it with no Bitwig jar on the classpath and runs `test/`. The widget is a thin layer that paints the model and forwards clicks to it. This keeps most logic testable and leaves less code tied to obfuscated names when Bitwig updates.

## 2026-12-14: Groupings (first cut)

| Category | Library kinds | Groups | A group clicked in the sidebar |
|---|---|---|---|
| Instruments, Audio FX, Note FX | `devices` (Bitwig's), by device type | Bitwig's device category | one group |
| Plug-ins | `plugins` (VST2, VST3, CLAP) | vendor | split by Instruments / Audio FX / Note FX |
| Presets | `presets`, `plugin_presets` | folder name (in packages, the device's name) | one group |
| Samples, Clips | `samples`, `clips` | folder name (stage 2 adds auto-categories) | one group |

A plug-in installed as VST2, VST3 and CLAP is listed once per format, with the format shown. Merging the formats can come later, if it's wanted.

## 2026-12-14: Planned: list options (user request)

The user wants to choose how the list shows things, through a proper options UI:

- **Grouping on or off:** grouped by vendor or category, or one flat list.
- **Always open:** every group stays expanded, and folding is ignored.
- **Sort order:** by name, or by how often an item is used.

Usage counts can cover only what is inserted through this browser. Bitwig keeps no usage statistics that a mod can read. The counts would be saved in the mod's data folder.

These are model changes (`Grouping`, `ResultRows`) plus a small options menu, probably on the list's title bar. They are scheduled after stage 1 step 2, alongside step 3's collections.

## 2026-12-14: Completing listings that Bitwig's library cuts short

Measured on 6.1.10 with dev.3's one-time check:
- Listings served by Bitwig's search index (devices, plug-ins, and `searchIndex`) return at most **1001** items, whatever limit is asked.
- Presets (4,815) and samples (100,000) aren't capped.
- Searches by text are capped too, but they narrow: plug-ins gave 857 for "a" and 208 for "pro".

A capped listing (exactly 1001 items for a larger limit) is therefore completed by searches. `model/CompleteListing` searches every first character a–z and 0–9, plus any other first letter seen in a found name. It splits each search that still hits the cap into longer prefixes, up to 3 characters and 400 searches, and merges the results by key.

What it may miss, and how that shows:
- items reachable only through a prefix that is still capped at 3 characters;
- names starting with a letter outside a–z that no found name starts with.

In either case the count shows "+" and the log names the prefixes still capped.

Rejected alternative: searching live only while typing. That fixes search, but browsing a category would still miss items.

## 2026-12-14: Step 3 split; how collections are kept

Step 3 is split into two testable parts:
- **3a, collections:** the model, saving, the sidebar section, right-click menus, name dialogs, and keys 1–9.
- **3b:** dragging rows onto a collection, places, back/forward, and the list options.

Dragging onto our own sidebar needs Bitwig's drop-target API. No published mod uses it, so it comes after the parts with known recipes.

**Collections are kept** in `collections.json`, in the mod's `data` resource (`persistence: preserve`), written after every change through a temp file and an atomic move.
- **Items:** each item keeps every field the library gave (key, kind, name, file, vendor, category, format, device type), so a collection shows without asking the library. Items are told apart by the library key.
- **Unreadable file:** it is never written over; it is moved aside as `collections.unreadable-<time>.json` on the first change.
- **Format:** the file has a version (1), and unknown fields are ignored.
- **JSON:** the mod has its own small JSON reader and writer (`model/Json`), because Java has none and the mod takes no dependencies beyond Bitwig and Patchbay.

**Keys 1–9** toggle the selected item in the first nine top-level collections, which the sidebar numbers. This is Ableton's quick-assign idea with numbered collections in place of colours. In the search field the digits are typed, as everywhere else.

**Not verified until tested in Bitwig:**
- whether `panel.insert` and `dragLibraryItems` accept an item read back from the file rather than one fresh from the library;
- whether Enter in the name dialog presses OK.

## 2026-12-14: List options, use counts, history (step 3b)

- **Global options:** grouping, always-open and sort apply to every node and every open Simple Browser, and are saved in the mod's settings. Per-node options would add UI for little gain.
- **Use counts** live in `usage.json` in the data folder, counting inserts and drag starts from Simple Browser. A cancelled drag still counts: the mod can't see whether a drop happened. A new use doesn't re-sort the open list at once, so the list doesn't jump under the pointer; it applies the next time the list is shown.
- **The flat list** has no header rows, shows each item once, and is sorted by the chosen order.
- **History** is per panel, kept in the panel's state, up to 100 nodes. Entries for deleted collections are skipped.
- **Keys:** Cmd+[ / Cmd+] (Cmd is Bitwig's platform shortcut modifier, `eqJ.KvU`). Alt+← / Alt+→ only while the list has focus, because the search field uses Alt+arrows to move by word. Also the Back and Forward keys. Brackets are awkward on AZERTY keyboards, hence the Alt pair.
- **Refactor:** `DataFiles` now holds the safe read and write (atomic write, unreadable file moved aside) for both `collections.json` and `usage.json`.

## 2026-12-14: Right-click menus and shown names (0.1.0-dev.7)

- **Bug in dev.5 and dev.6:** right-clicking the browser showed Bitwig's own browser menu (Snapshots, Sort Order, Browser Settings), never ours. Bitwig gives the menu to the deepest widget under the pointer whose `ja_()` says it has a menu, and the default is no. Now `ja_()` returns true and `jb_()` returns false, so the widgets around ours add no rows. Bitwig's browser rows are about its own view. Read from 6.1.10's `dws.Ac`, `epF.FUU` and `dws.Jib`; not yet tried in Bitwig.
- **Shown names** leave out Bitwig's own file endings (`.bwdevice`, `.bwpreset`, `.bwclip`, `.bwmodulator` and other `.bw…`, `.multisample`); audio files keep theirs. Search and sorting use the shown name. Stored collections keep Bitwig's name unchanged, so inserting works as before.

## 2026-12-14: Places and tick rows (0.1.0-dev.8)

- **Places** are Bitwig's content locations (`Panel.contentLocations()`) plus the current project's folder. Folders of one's own outside Bitwig's locations would need a folder chooser; Bitwig's isn't known yet, so that waits. Adding them in Bitwig's Settings › Locations also lets Bitwig index them.
- **A folder's list:** its own files, then one group per subfolder with that subfolder's own files. A location that holds only folders isn't empty. Deeper folders show when chosen; reading the whole tree could be slow and huge. At most 5000 files.
- **Usable files** by ending: audio (wav, aif/aiff, flac, mp3, ogg, wv), clips (bwclip, mid/midi), presets (bwpreset, vstpreset, fxp/fxb), multisamples (multisample, sfz, sf2), bwdevice, bwmodulator. Projects (`.bwproject`) are left out: what inserting one would do is unknown.
- Files are items made with `new IndexHit(file, name, kind)`, whose key is the path. The framework's insert inserts by key, and its library drag falls back to the file for keys its library doesn't know, so insert, drag, preview, collections and use counts work unchanged.
- **Disk reads** run on one background thread; results come back through `FD.sxw(Runnable)` (Bitwig's asyncExec). A stale answer is dropped by the `showing` token.
- **Menu ticks:** Bitwig's own tick rows (`dMg.sxw(String, Runnable, rp2)`) instead of a text ✓, so labels line up. `Tick` is a fixed, non-observable `rp2`: menus are built afresh on each right-click. Whether clicking a tick row closes the menu is not checked.
- **Known limit:** after a restart, dragging a collection's plug-ins or devices (items without a file) needs Bitwig's library to have listed them in this session (the framework drags them by their library result). Inserting them works.

## 2026-12-14: Dropping onto collections (0.1.0-dev.9)

- **Drop target:** the widget overrides `dws.PDZ(double, double, epR)`. Bitwig's window asks on every drag move, deepest widget first (`dqv`, through `dqA`). Over a collection row, with something a collection can hold, it returns one `dKj` (the same object each time) and highlights the row; elsewhere it returns Bitwig's default. The collection is taken from the x and y that `PDZ` gets (local to the widget: Bitwig asserts `hHo(x, y)` there), not from the drop events' own coordinates, which weren't checked. The over and drop handlers answer `HCJ.oUy` (COPY), or `HCJ.sxw` (NOT_ALLOWED).
- **What a drop adds:** the list's own drag adds its item, with its plug-in details (the drag's data is the same object, or the drag carries no files). Otherwise every `File` (or file: `URI`) Bitwig can use, as a file item. Bitwig's own browser drags carry its library results (`CH`), which this mod can't turn into items: not accepted.
- **Use counts now come at the drag's end** (`nkx.sxw(HCJ, boolean, epR)`, which macOS's `CocoaDisplay` calls on the drag source), not its start. A cancelled drag (NOT_ALLOWED) and a drop onto a collection no longer count; a drag into the project does. If a drag never reports its end, the next press forgets it.
- Not tried in Bitwig: the whole drop path, what Finder drags carry (File or URI), and which result a cancelled drag reports.

## 2026-12-14: Theme colours, icons, collection colours, search shortcut (0.1.0-dev.10)

- **Colours from Bitwig's browser list.** The theme (`jl_()`, a `s2o`) gives the browser's results list a style (`sxy().VWV()`, an `ekq`); its getters give the background (`Nr`), selection (`cAX`), unfocused selection (`o1j`), text (`gou`) and selected text (`Skw`). Bitwig's result list reads the same object (`cGo.nk_()`). Each colour falls back to Bitwig's colour of the same role by name ("Dark tree …", "Grey 0", which the side browser panel uses), then to one made from the text colour. Dim and faint text and the group bars are the text colour with less alpha, so they follow a theme too. A background that isn't opaque is replaced, because the pinned header must hide the rows under it. The list's selected row uses the selection colour; the sidebar's shown node uses the unfocused selection, so the two can be told apart. Getter roles were read from `ekr`'s field order and the "Dark" style's setters (`ekt`); not yet seen in Bitwig.
- **Icons are Bitwig's own**, from its `resources/icons` folder, by path (`browser/device_instrument.svg`). They are loaded with `kI_().sxw(path, scale)` (`doo`) and drawn in the surface's colour (`aiY.sxw(mew, x, y)` after `oUy(colour)`), as Bitwig's `dse` draws its icons. Nothing of Bitwig's is shipped: the mod names paths only. The picker offers 43 icons of Bitwig's browser set, all of one size and style, in five sub-menus. Menu rows show their icons via `dLT.Cwy(String)`, the icon name Bitwig's menu rows use. Defaults: one per category, location for a place, a document for the project, folders for subfolders, add for New collection. Category groups have none, so the list of groups stays light.
- **Collection colours** are Bitwig's nine panel colours, stored by theme name ("Panel Red"), so a theme recolours them. A collection with no colour shows a faint square, as Ableton does. A collection may also have an icon, drawn in its colour. Icons and colours are kept per sidebar node in `appearance.json` (`Appearance`, `AppearanceStore`), not in `collections.json`, because categories and places have them too. Deleting a collection forgets its own and its inner collections' entries.
- **Search shortcut:** Bitwig's own action, Focus Browser Search Field, runs `cDu.cGX()`, which focuses Bitwig's search field. That field is hidden under the view, so two hooks (`SearchHooks`) note the browser on entry and replace the field's focus call (`cGF.ji_`). When the view shows they focus the view's field instead, through Framework: Browser's `ViewSearch.focus`; otherwise Bitwig's field is focused as before. The pop-up browser is unchanged. This reuses the user's own shortcut rather than adding another action. Read from 6.1.10's keymap (`ZCd.sxw(dSS)`), the default keys look like S, and Cmd+Home; not confirmed. Cmd+F inside the view also focuses the field.
- **Dropping into a shown collection's list:** over the list, the target is the collection whose group is under the pointer (a collection inside the shown one, from `groupOwners`), else the shown collection; in a flat list, the shown collection. The target group is tinted, or the whole list.
