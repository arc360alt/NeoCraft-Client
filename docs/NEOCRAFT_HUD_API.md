# Adding a mod's HUD to the NeoCraft HUD editor

Instructions for a coding agent. The goal: make another mod's on-screen HUD element show up in the NeoCraft UI
**HUD editor**, so the player can drag it, scale it, select it together with other elements, and switch it
on/off from the NeoCraft Client menu.

## Facts you need first

| | |
|---|---|
| NeoCraft mod id | `neocraft_ui` (Fabric, client side) |
| Minecraft versions | 26.1–26.1.2, 26.2, 26.3 (unobfuscated, Mojang names; `Identifier`, not `ResourceLocation`) |
| GUI drawing class | `net.minecraft.client.gui.GuiGraphicsExtractor` (the 26.x replacement for `GuiGraphics`) |
| API package | `net.alan.gui.api` |
| Entrypoint key | `neocraft_ui:hud` → class implementing `net.alan.gui.api.NeoCraftHudEntrypoint` |
| Saved to | `config/sirius_ui/client_modules.json`, keyed by your element id |

API classes (all in `net.alan.gui.api`):

- `NeoCraftHudApi.register(HudElement)`: NeoCraft draws the element. You supply size and a render method.
- `NeoCraftHudApi.wrap(String id, String name, DefaultBounds)`: the element's own code keeps drawing it. You
  get a `WrappedHudElement` handle and surround that drawing with `handle.push(g)` / `handle.pop(g)`.
- `HudElement`: `id()`, `name()`, `width()`, `height()`, `render(g, delta, preview)`, and optional
  `defaultX()`/`defaultY()` (0..1 fraction of the free screen space), `enabledByDefault()` and `tick()`.
- `WrappedHudElement`: `push(g)` returns false when the player turned the element off. In that case skip
  drawing, but **always** call `pop(g)` afterwards. Also has `isEnabled()`.
- `NeoCraftHudApi.DefaultBounds`: `(screenWidth, screenHeight) -> new int[]{x, y, width, height}`. This is
  where the element is drawn when it hasn't been moved, in GUI pixels. It must match where the mod actually
  draws, or the editor box won't line up with the element.

Rules for every element:

- **Ids are namespaced and permanent**, e.g. `"xaerominimap:minimap"`. The id is the save key, so renaming it
  loses the player's layout.
- **`name` is a translation key or plain text.** Plain text works because a missing key displays as-is.
- **Register once**, on the client, from the entrypoint or later on the render thread. Registering an id twice
  is ignored with a warning.
- **Saved layouts survive uninstalls.** Data of elements whose mod isn't installed is kept in the config file.

## Step 1: pick the approach

1. **You can edit the mod's source** (it's your mod, or you're writing a PR for it):
   - If the element is simple and drawn from one method, use `register`: NeoCraft draws it and handles position
     and scale itself.
   - If the element's drawing is tied into the mod's own systems, use `wrap`.
2. **You can't edit the mod, but it draws through Fabric API's `HudElementRegistry`:** wrap it with
   `HudElementRegistry.replaceElement` (section C). No mixin needed. This is the preferred way to add a
   third-party mod.
3. **You can't edit the mod, and it draws from its own code** (a mixin into `Gui`/`Hud`, a render event, etc.):
   write an optional mixin into its render method and wrap it with push/pop (section D).

To find out which case applies, search the target mod's jar or source:

```bash
unzip -l the-mod.jar | grep -i hud
# Uses HudElementRegistry? Look for calls to addLast/attachElementAfter and note the Identifier it registers.
javap -c -p -cp the-mod.jar com.example.TheirHudClass | grep -n "HudElementRegistry\|extractRenderState\|render"
```

## Step 2: build setup

NeoCraft is an **optional** dependency. Compile against its jar and never require it at runtime:

```kotlin
// build.gradle.kts of the mod being integrated (Loom; unobfuscated, so plain compileOnly works)
dependencies {
    compileOnly(files("libs/neocraft_ui-0.6.0+26.3.jar"))   // pick the jar for your Minecraft version
}
```

```json
// fabric.mod.json
"entrypoints": {
  "neocraft_ui:hud": [ "com.example.mymod.client.compat.NeoCraftHudCompat" ]
},
"suggests": { "neocraft_ui": "*" }
```

Only reference `net.alan.gui.*` classes from the entrypoint class and classes it calls. Fabric only loads that
class when NeoCraft is installed, so the mod still runs without NeoCraft.

## A. `register`: NeoCraft draws it

```java
package com.example.mymod.client.compat;

import net.alan.gui.api.HudElement;
import net.alan.gui.api.NeoCraftHudApi;
import net.alan.gui.api.NeoCraftHudEntrypoint;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class NeoCraftHudCompat implements NeoCraftHudEntrypoint {
    @Override
    public void registerHudElements() {
        NeoCraftHudApi.register(new HudElement() {
            public String id() { return "mymod:mana_bar"; }
            public String name() { return "mymod.hud.mana_bar"; }  // or plain "Mana Bar"
            public int width() { return 82; }
            public int height() { return 9; }
            public float defaultX() { return 0.5F; }   // centred
            public float defaultY() { return 0.85F; }  // near the bottom

            public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
                // Draw at (0, 0). NeoCraft has already translated and scaled the pose.
                float mana = preview ? 0.7F : ManaClient.fraction();  // sample value in the editor
                g.fill(0, 0, 82, 9, 0xAA000000);
                g.fill(1, 1, 1 + Math.round(80 * mana), 8, 0xFF3A7BFF);
            }
        });
    }
}
```

Then **stop drawing the element in the mod's own HUD code when NeoCraft is loaded**, or it shows twice:

```java
if (!FabricLoader.getInstance().isModLoaded("neocraft_ui")) drawManaBar(g);
```

`width()`/`height()` may change every frame; the editor box follows them. `preview` is true inside the HUD
editor. There may be no world there (title screen), so draw sample data instead of reading game state that
could be null.

## B. `wrap`: the mod keeps drawing it

```java
public class NeoCraftHudCompat implements NeoCraftHudEntrypoint {
    public static WrappedHudElement MINIMAP;  // null when NeoCraft isn't installed

    @Override
    public void registerHudElements() {
        MINIMAP = NeoCraftHudApi.wrap("mymod:minimap", "Minimap",
                (w, h) -> new int[]{w - 74, 4, 70, 70});  // where the minimap is drawn by default
    }
}
```

In the mod's render code:

```java
WrappedHudElement h = NeoCraftHudCompat.MINIMAP;
boolean draw = h == null || h.push(g);
if (draw) drawMinimap(g);
if (h != null) h.pop(g);
```

Keep the `NeoCraftHudCompat` class (which references `net.alan.gui.api`) out of code paths that run without
NeoCraft. Holding the handle as a field of that class and checking for null, as above, is safe, because
`WrappedHudElement` is only resolved when the field is non-null. For extra safety, guard with
`FabricLoader.getInstance().isModLoaded("neocraft_ui")`.

`push` moves and scales around the centre of the default bounds. When the player switches the element off,
`push` returns false, so skip the drawing.

## C. Third-party mod that uses Fabric's `HudElementRegistry` (no mixin)

Make the change inside **NeoCraft** (this repo), or in a small addon mod that depends on both. Run it after all
mods have registered their HUD elements, i.e. on `ClientLifecycleEvents.CLIENT_STARTED`, not in the
`neocraft_ui:hud` entrypoint, which can run before the other mod's initializer.

```java
// e.g. in NeoCraft: src/main/java/net/alan/gui/compat/OtherModHudCompat.java, called from MainClient
public static void init() {
    if (!FabricLoader.getInstance().isModLoaded("othermod")) return;
    ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
        Identifier target = Identifier.fromNamespaceAndPath("othermod", "status_panel"); // id the mod registered
        WrappedHudElement handle = NeoCraftHudApi.wrap("othermod:status_panel", "Other Mod Status",
                (w, h) -> new int[]{4, h / 2 - 30, 100, 60});
        HudElementRegistry.replaceElement(target, original -> (g, deltaTracker) -> {
            if (handle.push(g)) original.extractRenderState(g, deltaTracker);
            handle.pop(g);
        });
    });
}
```

Fabric's `HudElement` method is `extractRenderState(GuiGraphicsExtractor, DeltaTracker)` on 26.x. Find the
exact `Identifier` by reading the target mod's call to `addLast`/`attachElementAfter`/etc.

## D. Third-party mod that draws from its own code (mixin)

Add an **optional** mixin in NeoCraft or in an addon. Use a separate mixin config so a missing or changed target
can never crash the game:

```json
// src/main/resources/neocraft_compat_othermod.mixins.json  (add to "mixins" in fabric.mod.json)
{
  "required": false,
  "package": "net.alan.gui.compat.mixin",
  "compatibilityLevel": "JAVA_21",
  "client": [ "OtherModHudMixin" ],
  "injectors": { "defaultRequire": 0 }
}
```

```java
@Pseudo
@Mixin(targets = "com.othermod.client.OtherModHudRenderer", remap = false)
public abstract class OtherModHudMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void neocraft$push(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (!OtherModHudCompat.HANDLE.push(g)) {
            OtherModHudCompat.HANDLE.pop(g);
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void neocraft$pop(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        OtherModHudCompat.HANDLE.pop(g);
    }
}
```

- **Signature:** copy the target method's real parameters from `javap -p` output, and make sure
  `OtherModHudCompat.HANDLE` is created via `wrap(...)` before the first frame.
- **Exits:** RETURN injection covers normal exits. If the method can throw mid-draw, prefer `@WrapMethod`
  (MixinExtras, bundled with Fabric Loader) to wrap the whole call in push/try/finally-pop.
- **Version differences:** if the method differs between 26.1/26.2/26.3, gate with Stonecutter comments, the
  way the rest of NeoCraft does (`//? if >=26.2 { ... //?}`).

## Step 3: verify

1. **Build:** NeoCraft builds every version with `JAVA_HOME=<jdk25> ./gradlew chiseledBuild`. Build the other
   mod as usual.
2. **Load both mods:** put both jars in a test instance, or in NeoCraft's dev `run/mods`, then
   `./gradlew :26.3:runClient`.
3. **Menu card:** in game, press Right Shift → the element should appear as a card in the HUD tab, switched on.
4. **Editor:** open **Edit HUD Layout**. The element's outline must sit exactly on top of what is drawn, so
   check `DefaultBounds` / `width()` / `height()` if it doesn't. Drag it, scroll to resize it, and Ctrl-click
   it together with another element and drag both.
5. **Persistence:** leave the editor, restart the game, and confirm the position was kept
   (`config/sirius_ui/client_modules.json` has an entry under your id).
6. **Optional dependency:** remove NeoCraft and confirm the other mod still loads and draws normally.

## Editor controls (for reference)

| Action | Result |
|---|---|
| Drag | Move an element; it snaps to edges, centre lines and other elements |
| Ctrl-click | Add or remove an element from the selection |
| Drag on empty space | Box-select (hold Ctrl to add to the selection) |
| Ctrl+A | Select everything |
| Drag a selected element | Move the whole selection |
| Scroll over a selected element | Resize the whole selection |
| Arrow keys | Nudge the selection by 1 px (Shift: 10 px) |
| Right-click | Element options |
