# Browser: Simple Browser

An Ableton-style browser for Bitwig Studio: a sidebar of collections, categories and places beside a grouped list, built on Patchbay's Framework: Browser.

**Status: stage 1, step 2 (0.1.0-dev.4).** Choose **Settings > Mods > Browser > Browser view: Simple Browser**. **Standard** brings Bitwig's browser back.

- **Sidebar:** CATEGORIES: Instruments, Audio FX, Note FX, Plug-ins, Presets, Samples, Clips.
  - Click a category to see everything in it as open groups: devices by category, plug-ins by vendor, presets, samples and clips by folder.
  - Its arrow lists those groups under it. Click one to see just that group; a vendor's plug-ins are split into Instruments, Audio FX and Note FX.
  - Click the shown category again to re-read the library.
  - Click a section header to fold it.
- **List:**
  - Click a group header to fold it. The header of the group you're scrolling through stays pinned at the top.
  - Click an item to select it. Double-click it to insert it, as Bitwig's browser does.
  - Drag an item into Bitwig.
- **Search:** the field at the top narrows the shown list as you type. Every word must match the name, group, vendor, category or format. While you search, the first match is selected.
- **Keys:** ↑↓ and Page Up/Down move the selection, Enter inserts it, and Escape clears the search. These work from the search field and from the list. Space plays or stops the preview while the list has focus (click it first).
- **Preview:** selecting a sample or clip plays it.
- **Instruments, Audio FX, Note FX** now list only Bitwig's own devices. Plug-ins are under Plug-ins.
- **Complete lists:** Bitwig's library returns at most 1001 devices or plug-ins per query, so Simple Browser fills in the rest with searches. A count shown as "1001+" means some items may still be missing; the log names the searches that hit the cap.
- The wheel or trackpad scrolls the pane under the pointer.
- Drag the divider to resize the sidebar. Its width and the last category are remembered.

Coming next: collections, places, history (step 3), then list options: grouping on/off, always open, sort by name or use.

- Built against Bitwig 6.1.10 (macOS). It runs on that version only, for now.
- Needs Framework: Browser 0.4.0-dev.1 or later (which brings Framework: Settings).

## Install and update

Builds are published as releases of the private repo `drowld/simple-browser`, and Patchbay Launcher installs them from there.

1. In Patchbay Launcher, add a GitHub token that can read this repo (Settings › GitHub tokens).
2. Add the source `drowld/simple-browser`.
3. Install **Browser: Simple Browser** from it.

Each later build shows up as **Update** on My gear after a **Refresh**.

To release a build, bump `version` in `mod.json`, commit, then run `tools/release-mod.sh simple-browser "what changed"` from the workspace.
