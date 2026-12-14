# Browser: Simple Browser

An Ableton-style browser for Bitwig Studio: a sidebar of collections, categories and places beside a grouped list, built on Patchbay's Framework: Browser.

**Status: stage 1, step 3a (0.1.0-dev.5).** Choose **Settings > Mods > Browser > Browser view: Simple Browser**. **Standard** brings Bitwig's browser back.

- **Sidebar:** CATEGORIES: Instruments, Audio FX, Note FX, Plug-ins, Presets, Samples, Clips.
  - Click a category to see everything in it as open groups: devices by category, plug-ins by vendor, presets, samples and clips by folder.
  - Its arrow lists those groups under it. Click one to see just that group; a vendor's plug-ins are split into Instruments, Audio FX and Note FX.
  - Click the shown category again to re-read the library.
  - Click a section header to fold it.
- **List:**
  - Click a group header to fold it. The header of the group you're scrolling through stays pinned at the top.
  - Click an item to select it. Double-click it to insert it, as Bitwig's browser does.
  - Drag an item into Bitwig.
- **Collections:** your own lists, nested as deep as you like, under COLLECTIONS in the sidebar.
  - Click **New collection…**, or right-click a collection for a new one inside it, Rename or Delete.
  - Showing a collection lists its items, then each collection inside it as an open group.
  - Add items by right-clicking one › **Add to collection**, or select an item and press **1–9**. The digits stand for the first nine top-level collections (shown before their names); pressing one again takes the item out. The list shows those digits beside the items in them.
  - In a collection, right-click an item › **Remove from …**.
  - They are saved in `collections.json` in the mod's data folder, which updates keep.
- **Search:** the field at the top narrows the shown list as you type. Every word must match the name, group, vendor, category or format. While you search, the first match is selected.
- **Keys:** ↑↓ and Page Up/Down move the selection, Enter inserts it, and Escape clears the search. These work from the search field and from the list. Space plays or stops the preview while the list has focus (click it first).
- **Preview:** selecting a sample or clip plays it.
- **Instruments, Audio FX, Note FX** now list only Bitwig's own devices. Plug-ins are under Plug-ins.
- **Complete lists:** Bitwig's library returns at most 1001 devices or plug-ins per query, so Simple Browser fills in the rest with searches. A count shown as "1001+" means some items may still be missing; the log names the searches that hit the cap.
- The wheel or trackpad scrolls the pane under the pointer.
- Drag the divider to resize the sidebar. Its width and the last category are remembered.

Coming next (step 3b): dragging items onto a collection, places (your folders), back/forward, and list options (grouping on/off, always open, sort by name or use).

- Built against Bitwig 6.1.10 (macOS). It runs on that version only, for now.
- Needs Framework: Browser 0.4.0-dev.1 or later (which brings Framework: Settings).

## Install and update

Builds are published as releases of `drowld/simple-browser`, and Patchbay Launcher installs them from there.

1. In Patchbay Launcher, add the source `drowld/simple-browser` (group Mods, release ZIPs).
2. Install **Browser: Simple Browser** from it.

Each later build shows up as **Update** on My gear after a **Refresh**.

To release a build, bump `version` in `mod.json`, commit, then run `tools/release-mod.sh simple-browser "what changed"` from the workspace.

## Licence

MIT: see [LICENSE](LICENSE). Simple Browser is an unofficial mod; it is not made or supported by Bitwig.
