# Browser: Streamlined Browser

An Ableton-style browser for Bitwig Studio: a sidebar of collections, categories and places beside a grouped list, built on Patchbay's Framework: Browser.

![Streamlined Browser in Bitwig: collections, categories and places on the left, Bitwig's instruments grouped by type on the right](docs/browser.png)

**Based on [Simple Browser](https://github.com/drowld/simple-browser) by drowld (0.1.0-dev.10), who made most of it.** This version (0.1.0-dev.1) runs on Windows with Bitwig 6.1.7, groups plug-ins by type instead of by company, and lists each plug-in once. Please report problems with it here, not to drowld. Choose **Settings > Mods > Browser > Browser view: Streamlined Browser**. **Standard** brings Bitwig's browser back.

- **Sidebar:** CATEGORIES: Instruments, Audio FX, Note FX, Plug-ins, Presets, Samples, Clips.
  - Click a category to see everything in it as open groups: devices by category, plug-ins by Instruments, Audio FX and Note FX, presets, samples and clips by folder.
  - Its arrow lists those groups under it. Click one to see just that group.
  - To group plug-ins by company instead, tick **Settings > Mods > Browser > Streamlined Browser: group plug-ins by company** (off by default). A company's plug-ins are then split into Instruments, Audio FX and Note FX.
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
- **Drop onto a collection:** drag an item from the list onto a collection in the sidebar; the collection lights up, and the drop adds the item. While a collection is shown, you can also drop into its list: onto the group of a collection inside it to add to that one, anywhere else to add to the shown collection. Files dragged from Explorer work too, if Bitwig can use them. Items dragged from Bitwig's own browser don't, yet.
- **Look:** the colours are those of Bitwig's own browser list, taken from Bitwig's theme, so the view matches the browser and follows a theme.
- **Icons:** categories, places and folders show Bitwig's own browser icons. Right-click one › **Icon** to choose another from Bitwig's set, or **Default**.
- **Collection colours:** each collection shows a square in its colour. Right-click it › **Colour** to choose one of Bitwig's panel colours, or **None**. A collection can have an icon instead (**Icon**), drawn in its colour. Icons and colours are saved in `appearance.json` in the mod's data folder.
- **Places:** the PLACES section lists Bitwig's content locations (add or remove them in Bitwig's Settings › Locations) and the current project's folder. Click a folder to list its files: its own, then a group for each subfolder's. Click the arrow to see its subfolders. Only files Bitwig can use are listed: audio, clips and MIDI, presets, multisamples, devices and modulators. At most 5000 files per folder; "+" after the count means some were left out. Files insert, drag, preview and go into collections like library items. Right-click a file or a folder: **Show in Explorer**.
- **List options:** right-click the list's title bar or an empty spot (or any item › List options):
  - **Group items:** on, or one flat list.
  - **Keep groups open:** groups can't fold.
  - **Sort by name** or **Sort by most used:** most used counts what you insert, or drag into your project, from Streamlined Browser (Bitwig keeps no counts a mod can read). New uses re-sort the list the next time it is shown. **Forget how often items were used…** clears the counts.
- **Back and forward:** the ‹ › buttons in the title bar, Ctrl+[ and Ctrl+], Alt+← and Alt+→ while the list has focus, or a mouse's Back and Forward buttons if Bitwig passes them as keys.
- **Search:** the field at the top narrows the shown list as you type. Every word must match the name, group, vendor, category or format. While you search, the first match is selected.
  - Bitwig's own **Focus Browser Search Field** shortcut (Settings › Shortcuts) now focuses this field while the Streamlined Browser shows. Set it to the key you like there.
  - **Ctrl+F** focuses the field while the list has focus.
- **Keys:** ↑↓ and Page Up/Down move the selection, Enter inserts it, and Escape clears the search. These work from the search field and from the list. Space plays or stops the preview while the list has focus (click it first).
- **Preview:** selecting a sample or clip plays it.
- **Instruments, Audio FX, Note FX** now list only Bitwig's own devices. Plug-ins are under Plug-ins.
- **Complete lists:** Bitwig's library returns at most 1001 devices or plug-ins per query, so Streamlined Browser fills in the rest with searches. A count shown as "1001+" means some items may still be missing; the log names the searches that hit the cap.
- The wheel or trackpad scrolls the pane under the pointer.
- Drag the divider to resize the sidebar. Its width and the last category are remembered.

Coming next: adding folders of your own to Places.

- Built against Bitwig 6.1.7 (Windows, x64).
- Needs Framework: Browser 0.4.0-dev.1 or later (which brings Framework: Settings).

**Not tested on Windows yet:** drag and drop, right-click menus and creating collections.

## Install

In Patchbay, open **Mods › Add Mod…** and pick the ZIP. Restart Bitwig from Patchbay, then choose **Settings › Mods › Browser › Browser view: Streamlined Browser**.

## Changes from the original

- Bitwig's internal names translated from 6.1.10 (macOS) to 6.1.7 (Windows).
- Browser icons draw in Bitwig's own colours; tinted, they came out as plain squares.
- Plug-ins, Presets, Samples and Clips leave out the devices and plug-ins the library adds to every listing.
- A plug-in installed in several formats is listed once: CLAP, else VST3, else VST2 (and 64-bit before 32-bit). Bitwig's own browser still lists every format.
- Plug-ins are grouped by type; grouping by company is a setting, off by default.
- Hidden Windows folders are left out of Places. "Finder" is "Explorer", Cmd is Ctrl.

## Licence

MIT: see [LICENSE](LICENSE). Streamlined Browser is an unofficial mod; it is not made or supported by Bitwig.
