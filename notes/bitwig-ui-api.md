# Bitwig UI toolkit as published mods use it (6.1.4 names, 6.1.10 translations)

Survey of `Mods/` and `BML/frameworks/` (root `/Volumes/Plexicon/CODING/Bitwig`), checked against the
6.1.10 macOS `bitwig.jar` with javap. Translations come from `tools/bwname.py` and the remap TSV it reads.

## Most important (read this first)

1. Extend `dve` (6.1.10 `dws`). Call `H_()` once after construction. Override `mL_`/`nj_` (min/max size) and the two "typed self" methods `MJ()`/`UZr()` that return `this`. Template: `Mods/mix-map/.../MixMapWidget.java:59-111`.
2. Paint: override `cfM(SYo g)` (6.1.10 `sxw(mew)`). Size: `Sxo()`/`yiX()` in pixels. Repaint: `jbi()`. Re-layout: `oQi()`. Layout units to pixels: `eLY(long)`.
3. Mouse: override `MRY(eoW,double,double,eoV,int)` and return a gesture (`drX`). Bitwig ALSO calls it on plain mouse moves (hover, cursor, status-bar probes), so it must not change state. Act in the gesture's `cfM(dJH)` press callback.
4. Right-click menu: return null for the right button and override `cfM(dKW menu, x, y, mods)`. Bitwig builds and shows the menu (checked in 6.1.10 bytecode).
5. Drag out: return a subclass of `dIR` (6.1.10 `dKe`) from the press handler and fill the payload in its `cfM(eoh)`. That `eoh` is the `dragEvent` that `Panel.dragLibraryItems(hits, dragEvent)` expects.
6. Keys: no mod handles raw keys in a custom widget. The hook exists: override `MRY(eoR)Z` (6.1.10 `PDZ(eqG)Z`). Focus with `ju_()`. The mods only bind Bitwig actions to a widget (`cfM(dmX, Runnable)`).
7. Search field: `ecz.cfM(LJt)` (Bitwig's own search box). Editable buffer: `ecg` with an `ecM` change listener. Commit (Enter or focus loss): `ecH.LzO`. No placeholder or Escape API was found.
8. Scrolling: put content in `dTA.FzB(content)` (scroll view: wheel and scrollbar), or paint your own and use `dSG` for a scrollbar.
9. UI thread: `Fq.cfM(Runnable)`, `dpN.TVZ().asyncExec(Runnable)`, and `dpN.TVZ().cfM(Runnable,long)` (6.1.10 `dqY.sxw(Runnable,J)`, a delayed run). Frames: `drd.cfM(dmO, widget)`. Teardown: override `iy_()` and call super.
10. NAME COLLISIONS: the same short name is often a different class in the other version. 6.1.4 `dKW` (popup menu) is 6.1.10 `dMg`, but 6.1.10 `dKW` is the mouse-press event (6.1.4 `dJH`). 6.1.10 `dKj` is the drop target (6.1.4 `dIW`), but 6.1.4 `dKj` is a menu row. `Dgc` is a cursor in `com.bitwig.windowing_system` and an alignment in `com.bitwig.base.geom`. Always translate with `bwname.py`; never read a 6.1.10 name as a 6.1.4 one.

Status labels: **V-mod** means seen in a mod's code (with its comment). **V-bc** means confirmed in 6.1.10 bytecode. **INF** means inferred (name, shape or a call site, not exercised).
`bitwig.obf.X` imports are default-package classes. Real packages are written with slashes.

---

## 1. Custom widget base

| 6.1.4 | 6.1.10 | Meaning | Example | Status |
|---|---|---|---|---|
| `dve` | `dws` | widget base class to extend | `Mods/mix-map/src/com/bitwig/mods/mixmap/MixMapWidget.java:59` | V-mod |
| `drv` (`cfM(LduG;)V`) | `dsF` (`sxw(LdvT;)V`) | optional interface, called when the window/UI scale changes; MixMap repaints there | MixMapWidget.java:169 | V-mod |
| `dve.H_()V` | `dws.H_()V` | Bitwig init; call once after `new` | MixMapWidget.java:89, `BML/frameworks/plugin-panels-framework/src/bml/pluginpanels/internal/Spacer.java:26` | V-mod |
| `dve.mL_()Lcom/bitwig/base/geom/tfK;` | `dws.mL_()Lcom/bitwig/base/geom/Gvk;` | minimum size; `tfK.cfM()` is zero | MixMapWidget.java:96 | V-mod |
| `dve.nj_()Lcom/bitwig/base/geom/tfK;` | `dws.nj_()...Gvk;` | maximum size; `tfK.MRY()` is unbounded | MixMapWidget.java:101 | V-mod |
| `dve.iH_()Lcom/bitwig/base/geom/tfK;` | `dws.iH_()...Gvk;` | preferred size | Spacer.java:55 | V-mod |
| `dvW.MJ()Ldve;` (abstract) | `dxh.oWP()Ldws;` | typed self; return `this` | MixMapWidget.java:106 | V-mod, V-bc |
| `dnx.UZr()Ldns;` (abstract) | `doI.DDn()LdoD;` | typed self; return `this` | MixMapWidget.java:111 | V-mod, V-bc |
| `dve.Sxo()J` / `dve.yiX()J` | `dws.vN()J` / `dws.COd()J` | width / height in pixels | MixMapWidget.java:176, 192 | V-mod |
| `dve.jbi()V` | `dws.Gcw()V` | request a repaint | MixMapWidget.java:130 | V-mod |
| `dve.oQi()V` | `dws.bd()V` | request a re-layout (asks the parent) | Spacer.java:46 | V-mod, V-bc |
| `dve.a_(Lsvm;)V` / `dve.MRY(Lsvm;)V` | `dws.a_(LanZ;)V` / `dws.PDZ(LanZ;)V` | horizontal / vertical size policy (`svm` -> `anZ`; methods `MRY` min, `cfM` preferred, `Hnt` max, each taking `ruA` -> `WQF`) | `Mods/pre-5-style-side-browser/src/bml/pre5browser/PaneHost.java:161-258` | V-mod |
| `dve.ZTl()Z` | `dws.vGj()Z` | attached to a window | MixMap | V-mod |
| `dve.t_(Z)V` | `dws.t_(Z)V` | show/hide | various | V-mod |
| `dve.RbC()Ldve;` | `dws.alq()Ldws;` | parent | various | V-mod |
| `dve.kI_()Ldnf;` | `dws.kI_()Ldoo;` | the window's display (fonts, icons, popups) | MixMapWidget.java:222 | V-mod |
| `dve.cfM(Ldnf;)V` | `dws.sxw(Ldoo;)V` | attach hook | frameworks | INF |

Gotcha: MixMap keeps its constructor private and calls `H_()` in a factory. The plugin-panels framework says it puts the widget into Bitwig's panel itself.

## 2. Painting

Paint override: `dve.cfM(Lcom/bitwig/graphics/SYo;)V` -> `dws.sxw(Lcom/bitwig/graphics/mew;)V` (MixMapWidget.java:211, V-mod). The default draws nothing. For `dND` fields, call super (for the border and focus ring).
Surface `com/bitwig/graphics/SYo` -> `com/bitwig/graphics/mew` (an interface). The Cairo implementation is `com/bitwig/graphics/cairo/CairoGraphicsOutput`; its native names below confirm the meanings (V-bc).

| 6.1.4 `SYo.` | 6.1.10 `mew.` | Cairo / meaning | Example | Status |
|---|---|---|---|---|
| `qoU()V` / `ucQ()V` | `Dmn()V` / `Jib()V` | save / restore | MixMap | V-mod, V-bc |
| `nVd()V` | `Ac()V` | newPath | MixMap | V-mod, V-bc |
| `MRY(DD)V` / `cfM(DD)V` | `PDZ(DD)V` / `sxw(DD)V` | moveTo / lineTo | `Mods/add-automation-points/src/AutomationPointsDialog.java` | V-mod, V-bc |
| `cfM(DDDDDD)V` | `sxw(DDDDDD)V` | curveTo | AutomationPointsDialog | V-mod, V-bc |
| `E3()V` | `byo()V` | closePath | none | V-bc |
| `MRY(DDDD)V` | `PDZ(DDDD)V` | rectangle path (x,y,w,h) | MixMap | V-mod, V-bc |
| `MRY(DDD)V` | `PDZ(DDD)V` | circle path (cx,cy,r) | MixMapWidget.java:269 | V-mod |
| `cfM(DDDDD)V` / `MRY(DDDDD)V` | `sxw(DDDDD)V` / `PDZ(DDDDD)V` | arc / arcNegative | none | V-bc |
| `Hnt(DDDDD)V` | `oUy(DDDDD)V` | **rounded-rect path** (x,y,w,h,radius), all corners; radius clamped to min(w,h)/2 | none | V-bc |
| `cfM(DDDDDLjava/util/EnumSet;)V` | `sxw(DDDDDLjava/util/EnumSet;)V` | rounded-rect path, chosen corners (`com/bitwig/base/geom/A1A` enum) | none | V-bc |
| `FzB(DDDDD)V` / `MRY(DDDDDLjava/util/EnumSet;)V` | `upb(DDDDD)V` / `PDZ(DDDDDLjava/util/EnumSet;)V` | **fill** rounded rect with the current colour | none | V-bc |
| `cfM(DDDDLiok;)V` | `sxw(DDDDLiK;)V` | fill a rect directly with a colour | AutomationPointsDialog.java:389 | V-mod |
| `Hnt(Liok;)V` | `oUy(LiK;)V` | set the colour (MixMap sets it before both fill and stroke) | MixMap | V-mod |
| `MRY(Liok;)V` | `PDZ(LiK;)V` | colour, which a mod comment calls "stroke colour" | AutomationPointsDialog | V-mod (meaning INF) |
| `wGc()V` / `eLY()V` | `Nr()V` / `Cwy()V` | fill / fillPreserve | MixMap | V-mod, V-bc |
| `hbP()V` / `Grk()V` | `dKC()V` / `beK()V` | stroke / strokePreserve | MixMap | V-mod, V-bc |
| `IwV(D)V` | `FUU(D)V` | setLineWidth | MixMapWidget.java:289 | V-mod, V-bc |
| `lYc()V` | `KvU()V` | **clip** to the current path (pair with save/restore) | none | V-bc |
| `TtY()Lcom/bitwig/base/geom/DoubleRectangle;` | `hHo()...DoubleRectangle;` | clip bounds (paint only the visible rows) | none | V-bc |
| `cfM(Lcom/bitwig/graphics/Hpk;)V` | `sxw(Lcom/bitwig/graphics/OMF;)V` | set font (setScaledFont) | MixMap | V-mod, V-bc |
| `cfM(DDLjava/lang/String;Liok;)V` | `sxw(DDLjava/lang/String;LiK;)V` | draw text at x and **baseline** y | MixMapWidget.java:325, 387 | V-mod |
| `cfM(Ljava/lang/String;)Lcom/bitwig/graphics/TextExtents;` | `sxw(Ljava/lang/String;)...TextExtents;` | getTextExtents with the current font | none | V-bc |

Fonts and text (V-mod):
- Font: `Hpk font = kI_().cfM(MrC(), this)` (MixMapWidget.java:222).
  - `dnf.cfM(Lefu;Ldve;)Lcom/bitwig/graphics/Hpk;` -> `doo.sxw(Leho;Ldws;)Lcom/bitwig/graphics/OMF;`.
  - `dve.MrC()Lefu;` -> `dws.LCC()Leho;` is the widget's theme font.
- Ascent, descent, height: `font.cfM()` gives `com/bitwig/graphics/FontExtents` (same name in 6.1.10); then `.cfM()` ascent, `.MRY()` descent, `.Hnt()` height (`BML/frameworks/plugin-panels-framework/src/bml/pluginpanels/internal/CopyTheme.java:153`).
- Text width: `font.cfM(String).IwV()` is the advance (MixMapWidget.java:342).
- Bitwig's UI font is Lato (e.g. "Lato-Semibold.ttf"); its size is the theme's (`efu.ODA()`), see CopyTheme.java:141-151.
  - Theme font table: `jl_().Ai().nr_()`.
  - Bold font: `jl_().Ai().wGc()` (`Mods/notification-history/src/com/bitwig/mods/notificationhistory/Looks.java:13`).

Colours (`iok` -> `iK`):
- RGB: `iok.cfM(r,g,b)`. Alpha: `cfM(float)`. Blend: `cfM(iok, float)`.
- Components: `hbP` r, `Grk` g, `tp2` b, `Ucl` a.

Theme colours:
- Widget text colour: `dve.e3y()LeeY;` -> `dws.gLb()LegT;`, then `.cfM(this)` gives an `iok` (MixMapWidget.java:223).
- By name: `jl_().BAa().cfM("Grey 1").cfM(this)` (MixMapWidget.java:227).
  - `dve.jl_()LeiH;` -> `dws.jl_()Lekz;`
  - `eeY` -> `egT`
- Widget palette: `dve.PEn()Leff;` -> `dws.iEL()LegZ;`.
  - `cfM(String)` gets a colour by name.
  - `d3()` (-> `Mnm`) is secondary text.
  - `QOl()` (-> `voz`) is the separator.
- Fixed named colour: `eeY.MRY(String, iok)` (AutomationPointsDialog.java:242).
- Theme from anywhere: `dpN.TVZ().Pus()` (`Mods/shortcut-aliases/.../CommanderAliases.java:677`).

Colour names that exist in 6.1.10 class `egZ` (V-bc, strings) and suit a list:
- Background, panel and text: "Grey 0".."Grey 6", "Window background", "Display Background", "Default text", "Light Text", "Lighter Text", "Medium Light Text", "Subtle Light Text", "Subtler Light Text", "Dark Text".
- Selection and focus: "Selected Tree Item Background", "Selected Tree Item Background (standby)", "Frame color of selection cursor in the tree.", "White Selection", "Accent (default)", "Panel Stroke (focused)".
- Rows: "Tree Item Background", "Tree Separator", "List Item Background", "List Separator", "Dark tree hover background change", "Drop Indicator".
- Scrollbars: "Scrollbar", "Scrollbar background", "Modern Scrollbar Handle (active)".
- Mods only used Grey, Display Background, Accent, Light Text, Drop Indicator and Notification colours. The list colours above are INF: names confirmed, look unverified.

UI scale:
- `dve.eLY(J)J` -> `dws.Cwy(J)J`: layout units to pixels.
- `dve.TtY(J)J` -> `dws.hHo(J)J`: pixels to layout units.
- `dve.mvz()D` -> `dws.OD1()D`: the scale factor.
- All painting is in pixels; MixMap wraps every constant in `eLY`. `dtu` (-> `duE`) is the scaled container. (V-mod)

## 3. Mouse

| 6.1.4 | 6.1.10 | Meaning | Example | Status |
|---|---|---|---|---|
| `dve.MRY(LeoW;DDLeoV;I)LdrX;` | `dws.PDZ(LeqK;DDLeqJ;I)Ldtg;` | press handler: return a gesture or null. **Also called on mouse moves (probes)**, so it must not change state. The int is the prior click count: 0 single, 1 second click of a double | MixMapWidget.java:495-521 | V-mod |
| `drX` | `dtg` | gesture (pointer action) | MixMapWidget.java:550 | V-mod |
| `drX.cfM(LdJH;)V` | `dtg.sxw(LdKW;)V` | real press: act here | MixMapWidget.java:581 | V-mod |
| `drX.cfM(LdJM;)V` | `dtg.sxw(LdLb;)V` | drag/move while pressed | MixMapWidget.java:621 | V-mod |
| `drX.cfM(LdJI;)V` | `dtg.sxw(LdKX;)V` | release (call super) | MixMapWidget.java:657 | V-mod |
| `drX.FzB()V` | `dtg.upb()V` | cancelled (call super) | MixMapWidget.java:668 | V-mod |
| `drX.jC_()Z` | `dtg.jC_()Z` | return true to receive moves | MixMap | V-mod |
| `drX.jQ_()Ldve;` | `dtg.jQ_()Ldws;` | the pressed widget | | V-mod |
| `drX.cfM(DDLeoV;)Ljava/lang/String;` | `dtg.sxw(DDLeqJ;)Ljava/lang/String;` | tooltip / hint text for the hover | `Mods/notification-history/.../DotClick.java:33` | V-mod |
| `drX.MRY(DDLeoV;)Lcom/bitwig/windowing_system/gJi;` | `dtg.PDZ(DDLeqJ;)Lcom/bitwig/windowing_system/Ygq;` | **mouse cursor** for this gesture; default null. On a plain mouse move the dispatcher probes the press handler, asks this, and sets the window cursor | none (Bitwig's `aus` returns resize_horizontal) | V-bc |
| `dJH` / `dJI` / `dJM` / `dJF` | `dKW` / `dKX` / `dLb` / `dKU` | press / release / move / base event | | V-mod |
| `dJF.hbP()` `Grk()` `E3()` | `dKC()` `beK()` `byo()` | x / y / modifiers | | V-mod |
| `dJG.cfM()` / `dJG.MRY()` | `dKV` | button / click count on button events | | INF |
| `eoW.cfM` / `eoW.Hnt` | `eqK.sxw` / `eqK.oUy` | main (left) / right button | MixMap:509, `.../notificationhistory/DotHooks.java:41` | V-mod |
| `eoV.cfM()Z` | `eqJ.sxw()Z` | Shift held | MixMapWidget.java:512 | V-mod |
| `eoV.lYc` / `eoV.hUR` (fields) | `eqJ` | Cmd (Ctrl elsewhere) alone / Alt alone; compare with `equals` | MixMapWidget.java:520-521 | V-mod |
| `dve.cfM(DDLeoV;LeoJ;)LdoW;` | `dws.sxw(DDLeqJ;Leqx;)Ldqh;` | double-click hook; return `new doW(text, consumer)` | AutomationPointsDialog.java:375 | V-mod |
| `dve.cfM(LdJM;)V` (protected) | `dws.sxw(LdLb;)V` | the dispatcher sends a move to the widget under the pointer (a **hover** hook) | none | V-bc that it is called; INF as a hover API |

Cursors: static fields on `dpN` (type `com/bitwig/windowing_system/Dgc` -> `u3l`), named by their strings (V-bc). Return one from your gesture's cursor method.

| Cursor | 6.1.4 | 6.1.10 |
|---|---|---|
| pointer | `dpN.Scv` | `dqY.oFb` |
| hand | `dpN.xL` | `dqY.EKh` |
| text | `dpN.eej` | `dqY.xat` |
| move | `dpN.LEd` | `dqY.QQm` |
| draggable | `dpN.TgI` | `dqY.kl` |
| drag_copy | `dpN.hDc` | `dqY.gCT` |
| drop_disallowed | `dpN.H2K` | `dqY.UL3` |

Wheel and trackpad:
- Override `dve.cfM(DDLcom/bitwig/base/geom/IBe;LeoV;)Ldsc;` or `dve.MRY(...)Ldsc;` (6.1.10 `dws.sxw/PDZ(DDLcom/bitwig/base/geom/hGj;LeqJ;)Ldtm;`, default null; V-bc).
- Return a `dsc` (-> `dtm`): constructor `(Ldve;)`, abstract `cfM(LdJN;)V` -> `sxw(LdLc;)V`.
- `dJN` (-> `dLc`): `kFU()` axis, `vpw()`/`ERO()` exact x/y deltas, `E3()` modifiers.
- No mod builds one. `Mods/look-and-feel/.../LookAndFeel.java:20` and `SmoothScroll.java` hook Bitwig's scroll-view handler `dTE`. The easy path is the `dTA` scroll view (section 6).
- MixMap's list scrolls by dragging, not the wheel.

Leaving the widget: no hook found. Gestures get `jT_()`/`jU_()` (enter/leave of the pressed widget during a drag; V-bc call sites only).

## 4. Keyboard

No mod handles raw keys in a custom widget. This is the closest that exists:
- Hook (V-bc): `dve.MRY(LeoR;)Z` -> `dws.PDZ(LeqG;)Z`, protected, default false. Return true to consume the key.
  - `dve.MRY(LeoT;)Z` -> `dws.PDZ(LeqH;)Z` is probably key release.
- Dispatch order (INF from 6.1.10 dispatcher bytecode):
  1. The window's key handler `dIU` (-> `dKh`).
  2. The focused widget (`dsg.QSH()Ldve;` -> `dtq.ele()`), through `PDZ(eqG)`.
  3. Bitwig action shortcuts.
  - So a focused widget sees keys before global shortcuts. Not tested live.
- Focus: `dve.ju_()V` (same name in 6.1.10) is "Bitwig's focus request" (`BML/frameworks/browser-framework/src/bml/browser/internal/PanelImpl.java:180,192`). No "has focus" query or focus-lost hook was found.
- Key event `eoR` -> `eqG` (extends `eoQ` -> `eqF`):
  - `FUU()` the key (`eoO` -> `eqD`)
  - `cyM()` key plus modifiers (`eoP` -> `eqE`)
  - `hHo()` modifiers (`eoV` -> `eqJ`)
  - `upb()` int code
  - These are the 6.1.10 names; INF.
- Key constants are static fields of `eoU` -> `eqI` (V-bc):

| Key | 6.1.4 | 6.1.10 | Key | 6.1.4 | 6.1.10 |
|---|---|---|---|---|---|
| Enter | `zxZ` | `rWO` | Up | `MLK` | `bli` |
| Space | `kIh` | `zYy` | Down | `urM` | `CKY` |
| Escape | `ZCF` | `vK` | Left | `NMA` | `MsL` |
| Tab | `jHi` | `VzQ` | Right | `gCt` | `XUJ` |
| Backspace | `BAa` | `Qm2` | Page Up / Down | `evx` / `ycx` | `Kha` / `ibR` |
| Delete | `Ai` | `zId` | Home / End | `zqN` / `ai3` | `buN` / `eHR` |
| 0 / 1 / 9 | `vpw` / `ERO` / `MJ` | `TYk` / `idn` / `oWP` | F | `UNj` | `cyM` |

Use the modifiers from the event for Alt+Left/Right and Cmd+F.

What mods actually do: bind a Bitwig action to a widget. It fires while the widget has focus.
- `dve.cfM(LdmX;Ljava/lang/Runnable;)LdmQ;` -> `dws.sxw(Ldof;Ljava/lang/Runnable;)LdnY;`
- `Mods/side-browser-enter-selected-device/src/com/bitwig/hacks/SideBrowserEnterSelected.java:95` binds Activate (`dub.ucQ`) and Launch (`aBW.gG`) on the results list.
- `Mods/selected-tracks-view/.../TracksView.java:149`: `cfM(THR.Hnt, this::Hnt)`.
- This is how Enter (Activate) can reach a list without key handling.

## 5. Text field for search

| 6.1.4 | 6.1.10 | Meaning | Example | Status |
|---|---|---|---|---|
| `ecz.cfM(LLJt;)Lecz;` | `eet.sxw(Ls1R;)Leet;` | Bitwig's search field, made from a text value (`LJt` -> `s1R`). The stock browser search wrapper `cFt` (-> `cGF`) builds it this way | `cGF.PDZ(xl)` in 6.1.10 | V-bc |
| `ecz.cfM(Lely;)V` | `eet.sxw(Lenm;)V` | its style; stock code passes `jl_().LKb().wGc()` (-> `ekz.arK().Nr()`) | cGF | V-bc |
| `ecz.cfM(LdKB;)V` | `eet.sxw(LdLN;)V` | context-menu filler for the field | cGF | V-bc |
| `ecz.xlY()LecH;` | `eet.UxG()LeeB;` (inherited from `eeP`) | inner editor | SideBrowserEnterSelected.java:115 | V-mod |
| `ecH.LzO` | `eeB.MdY` | commit (Enter or losing focus); a mod hooks it | SideBrowserEnterSelected.java:137 | V-mod |
| `ecV.hUR(Lecg;)LecV;` + `new ecg(int)` | `eeP` / `eea` | one-line editor on a buffer | `Mods/shortcut-aliases/src/com/bitwig/mods/commanderaliases/CommanderAliases.java:146-147` | V-mod |
| `ecg.cfM(LecM;)` / `ecM` | `eea` / `eeH` | buffer change listener: `cfM(off,len)` insert, `MRY` remove, `Hnt` replace | CommanderAliases.java:199-223 | V-mod |
| `ecg.UNj()Ljava/lang/String;` | `eea.cyM()Ljava/lang/String;` | buffer text | CommanderAliases.java:242 | V-mod |
| `ecV.iF_()LLJt;` then `.get()` | `eeP.iF_()Ls1R;` | editor text as a value | CommanderAliases.java:242 | V-mod |
| `ecz.ju_()` | `eet.ju_()` | focus it (browser framework `Panel.focusSearch()`) | PanelImpl.java:180 | V-mod |

Not found:
- Placeholder text. `ecV.E3(String)` (-> `eeP.byo`) is called with a fixed string by Bitwig's `eev`, so it is the best candidate (INF).
- Escape handling. For Escape and arrows inside the field, hook the editor's key handler, or bind actions.

## 6. Layout

- Boxes, `dWb` -> `dXW` (V-mod; AutomationPointsDialog.java:249-284; PaneHost):
  - Column: `UNj(I)` -> `cyM(I)`; `MRY(I[Ldve;)` -> `PDZ`; `qFI()` -> `vKZ()`.
  - Row: `IwV(I)` -> `FUU(I)`; `cfM(Lcom/bitwig/base/geom/IBe;I[Ldve;)` -> `sxw(...hGj;I[Ldws;)`.
  - Cell: `ELS()` -> `xIQ()`.
- Children: `HL(dve)` add (-> `gs`); `MJ(dve)` remove (-> `oWP`); `cfM(Ldve;F)V` add with stretch factor, 0 = fixed (-> `sxw(Ldws;F)V`).
- Spacing: `Hnt(J)LdXA;` fixed gap (-> `oUy`); `JJY()LdXA;` stretching space (-> `dmb`); `UNj(F)V` cross-axis alignment, 0.5 = centre (-> `cyM(F)V`).
- Subclass a box: `FzB(IBe.cfM); H_();` and override `TtY(IBe)` min / `iHb(IBe)` max (AutomationPointsDialog).
- Axis `com/bitwig/base/geom/IBe` -> `hGj`: `cfM` horizontal, `MRY` vertical.
- Fixed sizes on widgets:
  - `Sxr(n)`: layout units.
  - `BAM(n)`: at least n px.
  - `w3` (-> `JcO`): Bitwig's standard sizes.
  - `kn` (-> `r1w`): fill width.
  - All INF beyond their comments.
- Padding (V-mod):
  - `dnF.cfM(Ldve;IIII)LdnF;` -> `doR.sxw(Ldws;IIII)LdoR;`. Argument order is left, right, top, bottom (browser framework `BrowserHooks.java:331` and plugin-panels `Panels.java:347` both say so).
  - `.UNj(colour)` sets the background (`Mods/notification-history/.../Panel.java:171-172`).
  - `egd.cfM(IIII)Legd;` -> `ehX.sxw(IIII)LehX;` with `browser.cfM(list, egd)` (PaneHost.java:342).
- Splitter, `dVz` -> `dXr` (PaneHost.java:299-302, 766-781; V-mod):
  - `dVz.cfM(IBe.cfM, left, right)`
  - `.cfM(dVx.cfM)`: the first side keeps its size (`dVx` -> `dXp`).
  - `.Hnt(double)` sets the position in layout units; `.SI()` reads it.
  - `.iHb(foz)` listener (`foz` -> `BVh`).
- Overlay, `dXD` -> `dZB`: `dXD.cfM(new dve[]{a, b})`; align children with `com/bitwig/base/geom/Dgc` (-> `u3l`) (`Mods/track-headers-right/.../TrackHeaders.java:156-160`; V-mod).
- Scroll view, `dTA` -> `dVk`:
  - `dTA.FzB(content)` -> `dVk.upb(Ldws;)LdVk;`
  - `.eLY(false)` turns horizontal scrolling off; `.iHb(true)` turns vertical on.
  - Example: `Mods/notification-history/.../Panel.java:162-165` (V-mod).
  - Putting a tall custom widget inside should give wheel and scrollbar for free; still paint only the clip bounds (INF).
- Scrollbar, `dSG` -> `dUm`: `dSG.cfM(IBe.MRY)`, `.lYc(true)`, `.cfM(scrollerModel)`, `.cfM(Dgc.MRY)` (TrackHeaders.java:156-159; V-mod).
- Separator: `dXp.cfM(colour)` (-> `dZm`).
- Labels: `duY.MIO(text)` (-> `dwm`); `ecp.Hnt(text)` wrapping text (-> `eek`).
- Buttons: `dAa.nVd(new sO3("Clear"))` push button (-> `dBm`, `sO3` -> `Adh`; Panel.java:122); `.Hnt(Runnable)` action.
- Toggle: `dAd.cfM(AQw)` (-> `dBp`).
- Model-driven list: `dWo.iAj()` with a `dJV` factory (-> `dYk` / `dLk`).

## 7. Context (right-click) menus

Recipe (V-bc):
1. Return null from the press handler for the right button.
2. Override `dve.cfM(LdKW;DDLeoV;)V` -> `dws.sxw(LdMg;DDLeqJ;)V` and add rows.
3. Ancestors also get `dve.cfM(LdKW;LeoV;)V` -> `dws.sxw(LdMg;LeqJ;)V`.
4. Bitwig shows the menu only if it has rows (`dKW.FFu()I` -> `dMg.NSR()I`).

Path: `dve.nVd(DDLeoV;)LdrO;` (-> `dws.Ac(DDLeqJ;)LdsX;`) -> `ucQ(DDLeoV;)LdKW;` (-> `Jib`).

Menu `dKW` -> `dMg`:

| 6.1.4 | 6.1.10 | Meaning | Example | Status |
|---|---|---|---|---|
| `dKW.FzB(Ldve;)LdKW;` | `dMg.upb(Ldws;)LdMg;` | new menu for a widget | `Mods/notification-history/.../DotMenu.java` | V-mod |
| `cfM(Ljava/lang/String;Ljava/lang/Runnable;)LdKa;` | `sxw(...;Ljava/lang/Runnable;)LdLo;` | action row | `Mods/pencil-modifiers/src/com/bitwig/mods/pencilmodifiers/OverlapMenu.java:162` | V-mod |
| `cfM(Ljava/lang/String;LAQw;)LdKj;` | `sxw(...;Lrp2;)LdLw;` | checkable row bound to a boolean value (`AQw` -> `rp2`) | DotMenu.java:41 | V-mod |
| `cfM(Ljava/lang/String;Ljava/lang/Runnable;LAQw;)LdKj;` | `sxw(...;Ljava/lang/Runnable;Lrp2;)LdLw;` | action plus a checkmark from a value | none | INF |
| `ELS()V` | `xIQ()V` | separator | `BML/frameworks/action-menu-composition-framework/src/bml/actions/internal/Menus.java:75` | V-mod |
| `Hnt(Ljava/lang/String;)LdKW;` | `oUy(Ljava/lang/String;)LdMg;` | sub-menu | Menus.java:120-128 | V-mod |
| `MRY(LdmQ;)LdKG;` with `dmQ.cfM(LdmX;Ljava/lang/Runnable;)LdmQ;` | `PDZ(LdnY;)LdLR;` / `dnY.sxw(Ldof;...)` | row for a Bitwig action | Menus.java | V-mod |
| `cfM(LdPi;Z)` with `new dPi(anchor, dOZ.MRY, dOZ.IwV)` | `dQD` / `dQu` | show next to an anchor (manual menus only) | DotMenu.java:42 | V-mod |
| `dnf.lYc()` then `dnf.cfM(popup, x, y, host.EYR(), true)` | `doo` | close other popups, then show at a point | OverlapMenu.java:166-171 | V-mod |

## 8. Small modal dialog with a text field (rename)

Recipe A (`CommanderAliases.java:145-191`, V-mod; `dtX` -> `dvk`):
1. `dtX m = dtX.ycx(); m.MJ(title); m.IwV(body);`
2. `m.BDm(true)` shows the primary button; `m.jFL(true)` shows Cancel.
3. `m.Hnt((dyC) editor)` sets the focus widget (`dyC` -> `dzS`).
4. `m.ODA` is the primary `dAa`: label `.Vr("add_shortcut.add")`, action `.Hnt(Runnable)`.
5. `m.FzB(anchor)` shows it. `m.ke_()` confirms and closes.

The body is a `dWb` containing the `ecV` editor from section 5.

Recipe B (subclass; `Mods/audio-analysis-runtime/src/com/bitwig/mods/audioanalysis/ConfirmDialog.java`, V-mod):
- Constructor: `zqN(); H_(); MJ(title); BDm(true); jFL(true);`.
- Override `Hnt(dWb root)` for the body and `cfM(dWb root)` for the buttons.
- Override `ke_()` as OK and call `super.ke_()`.
- Show with `.FzB(widget)` on the UI thread.

Message dialog: `dtJ` (-> `duT`), `dtJ.cfM(key, args, ...)` (`Mods/hibernate-tracks/.../Permanent.java:47`).

## 9. Drag and drop

Starting a drag from a custom widget (V-bc in 6.1.10 `dKe`; no mod does this):
1. In the press handler, return `new dIR() {...}` (6.1.4 `dIR`, constructor `()V`; 6.1.10 `dKe`). It is a gesture that turns into a drag.
2. Implement the abstract `cfM(Leoh;)V` -> `sxw(LepY;)V`. Fill the payload, e.g. `panel.dragLibraryItems(hits, payload)`. **That `eoh` (-> `epY`) is the `dragEvent`** the browser framework wants (`BML/frameworks/browser-framework/src/bml/browser/Panel.java:160-164`; `PanelImpl.java:634-641` checks `instanceof eoh`).
3. The base move handler (`cfM(LdJM;)V`) checks `IwV(LdJM;)Z`, the held button and a distance threshold `tp2()F` (-> `o1j`). It then builds the payload (`Ucl()Leoh;` -> `i()LepY;`). If the payload is non-empty, it calls `jQ_().cfM(this, payload, move)`.
   - That call is `dve.cfM(Lcom/bitwig/windowing_system/Jkg;Leoh;LdJF;)V` -> `dws.sxw(Lcom/bitwig/windowing_system/nkx;LepY;LdKU;)V`, public final.
   - You can call it yourself for a custom start.
4. Optional hooks:
   - `cfM(Lcom/bitwig/windowing_system/Wkj;ZLeob;)V` (-> `sxw(LHCJ;ZLepR;)V`): drag finished with an action.
   - `Hnt(DDLeoV;)String` (-> `oUy`): hover hint.
   - `cfM(LdJH;)V` press: call super; click-without-drag logic goes here.
   - `cfM(LdJI;)V` release.
- Payload `eoh` -> `epY` (extends `eob` -> `epR`): `cfM(Object)` (-> `sxw(Ljava/lang/Object;)V`), `cfM(Collection)`, `cfM(String)` text, `cfM(URI)`.
- What a library drag contains: the session state, each browser result `CH`, its `z2y` path, or a `File` (`BML/frameworks/browser-framework/src/bml/browser/internal/Library.java:127-147`). Bitwig's own results list fills it with `cFm.cfM(List, eoh)`.
- `dIL` (-> `dJY`) is another drag-source base (not examined).

Receiving drops (V-bc dispatcher walk; no mod implements a target):
- Override `dve.MRY(DDLeob;)LdIW;` -> `dws.PDZ(DDLepR;)LdKj;`; the default asks global factories `dIX` -> `dKk`. Also `dve.Hnt(DDLeob;)LdIW;` -> `oUy` (second pass).
- Return a `dIW` (-> `dKj`):
  - `Nnn()Ldve;` -> `tUk()` widget.
  - Default `MRY(LdJx;)Z` -> `PDZ(LdKM;)Z`: accept.
  - `cfM(LdJx;)V` enter, `cfM(LdJz;)Wkj` over, `cfM(LdJy;)V` exit, `cfM(LdJB;)Wkj` drop.
  - Event translations: `dJx` -> `dKM`, `dJz` -> `dKO`, `dJy` -> `dKN`, `dJB` -> `dKQ`. Base `dJw` -> `dKL`, `MRY()Leob;` (-> `PDZ()LepR;`) gives the data.
- Data queries:
  - `eob.cfM(Class)Z` (-> `epR.sxw`): has data of that class.
  - `MRY(Class)Object` (-> `PDZ`): get one.
  - `Hnt(Class)List` (-> `oUy`): get a list.
- Result `com/bitwig/windowing_system/Wkj` -> `HCJ`: `cfM` NOT_ALLOWED, `MRY` DEFAULT, `Hnt` COPY, `FzB` MOVE, `IwV` LINK (INF from order and use).
- Library items arrive as `CH` / `z2y` / `File` (INF from the drag side above).

## 10. UI thread, timers, frames, disposal

| 6.1.4 | 6.1.10 | Meaning | Example | Status |
|---|---|---|---|---|
| `Fq.cfM(Ljava/lang/Runnable;)V` | `FD.sxw(Ljava/lang/Runnable;)V` | run on the UI thread (calls the app's `asyncExec`) | PaneHost.java:358 | V-mod, V-bc |
| `dpN.TVZ().asyncExec(Runnable)` | `dqY.asyncExec` | run after the current event or paint | MixMapWidget.java:145; OverlapMenu.java:77 | V-mod |
| `dpN.runAsNextEvent` / `runAtEndOfCurrentEvent` | same names | queue variants | none | INF |
| `dpN.cfM(Ljava/lang/Runnable;J)Ljava/util/TimerTask;` | `dqY.sxw(Ljava/lang/Runnable;J)Ljava/util/TimerTask;` | run on the UI thread after ms (Timer, then the event queue); cancel the TimerTask to stop. `cfM(Runnable,J,J)` repeats | none | V-bc |
| PaneHost `later(ms, task)` | | `java.util.Timer` + `Fq.cfM(task)`; the same idea by hand | PaneHost.java:965 | V-mod |
| `drd.cfM(LdmO;Ldve;)Ldrd;` | `dso.sxw(LdnW;Ldws;)Ldso;` | subscribe to the widget's window frames; `frames.cfM()` unsubscribes | MixMapWidget.java:147 | V-mod |
| `dmO.aboutToPaint(LdpM;)V` | `dnW.aboutToPaint(LdqX;)V` | per-frame callback | MixMap | V-mod |
| `drd.MRY(dmO)` | `dso` | global frame clock | `Mods/look-and-feel/.../SmoothScroll.java:191` | V-mod |
| `dve.iy_()V` | `dws.iy_()V` | disposed: release listeners, then call super | MixMapWidget.java:159 | V-mod |

Browser framework: `Panel.onDispose(Runnable)` and `Panel.live()`.

## 11. Other things a list needs

- Tooltip / status text:
  - `dve.z3I(Ljava/lang/String;)V` -> `dws.VhU(...)` (`Mods/panel-sides/.../Streamlined.java:333`, V-mod).
  - Per position: the gesture's `cfM(DDLeoV;)String` (section 3).
- Icons by name (path relative to Bitwig's `resources/icons`, e.g. "browser/audio_file.svg"; `Mods/pre-5-style-side-browser/src/bml/pre5browser/TypeRows.java:269`):
  - Load: `dnf.cfM(Ljava/lang/String;D)Lcom/bitwig/graphics/BrJ;` -> `doo.sxw(Ljava/lang/String;D)Lcom/bitwig/graphics/aiY;`. This is the cached loader the panel-management framework hooks (`BML/frameworks/panel-management-framework/src/bml/panels/PanelHooks.java:102`, `Icons.java:72-85`). The double is the scale (INF: pass `mvz()`).
  - Draw: `BrJ.cfM(Lcom/bitwig/graphics/SYo;DD)V` -> `aiY.sxw(Lcom/bitwig/graphics/mew;DD)V` (INF).
  - Size: `BrJ.IwV()I` / `UNj()I` -> `FUU()` / `cyM()` (INF which is width).
  - Theme icons: `ekE` (-> `emv`), `theme.O1()`. Button icon: `dAa.cfM(ekE)`.
- Scrollbars: `dSG` or the `dTA` scroll view (section 6). Theme names "Modern Scrollbar Handle (active)" and "Scrollbar background" exist if you draw your own.
- Bitwig's font is Lato; theme size `efu.ODA()` (section 2).

## Not found (searched; neither mods nor quick bytecode checks gave a usable answer)

- A text-field placeholder setter (candidate `ecV.E3(String)` -> `eeP.byo`, unverified), and Escape handling inside the field.
- A mouse-leave / hover-exit hook on widgets. A hover move hook exists (`dws.sxw(LdLb;)V`), but no exit counterpart was found.
- A "has focus" query or focus-lost callback.
- Any mod that handles raw keys, acts as a drop target, or starts a drag from its own widget (the recipes above come from bytecode).
- Any mod that sets a cursor (the mechanism is V-bc only).
- Which `BrJ` getter is the icon width, and the right scale argument for icon loading.
