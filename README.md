# Bookbinder

A library for client-side Fabric mods whose screens look like an open book. It brings the book itself, its light, dark and resource pack designs, and the building blocks for the pages: tabs, buttons, text fields, lists that scroll, item slots and tooltips.

Players do not install Bookbinder. Every mod that uses it carries it inside its own jar, and Fabric Loader picks the newest one. The player chooses the design once, and it applies to all of these mods.

> [!NOTE]
> Bookbinder is at an early stage. Until version 1.0.0, every new version may change the API.

## Using it in your mod

Bookbinder is not published yet. For now, build it yourself with `./gradlew publishToMavenLocal` and embed it:

```kotlin
repositories {
    mavenLocal { content { includeGroup("me.tinyoverflow") } }
}

dependencies {
    implementation("me.tinyoverflow:bookbinder:$bookbinder_version")
    include("me.tinyoverflow:bookbinder:$bookbinder_version")
}
```

In your `fabric.mod.json`, require at least the version you build against:

```json
"depends": {
  "bookbinder": ">=0.0.0"
}
```

Keep this number up to date. If the player has a separate Bookbinder jar in the mods folder, Fabric Loader prefers it over the embedded ones, even if it is older. The minimum version makes it skip a jar that is too old for your mod.

## A first book

```java
public class MyBook extends BookbinderScreen {
    public MyBook() {
        super(Component.literal("My book"));
    }

    @Override
    protected List<BookTab> tabs() {
        BookPage left = (pen, delta) -> pen.heading("Hello", 101);
        BookPage right = (pen, delta) -> pen.paragraph("This is a page.", 210, 30, pen.getSkin().getPage().text());
        return List.of(new BookTab(Identifier.fromNamespaceAndPath("my-mod", "start"),
            Component.literal("Start"), () -> new ItemStack(Items.BOOK), left, right));
    }
}
```

Open it with `minecraft.gui.setScreen(new MyBook())`.

Pages use book coordinates: the book is 396 wide and 220 high, the fold is at 198, and the origin is the top left corner. On small windows the whole book shrinks, mouse included.

[ExampleBook](src/example/java/me/tinyoverflow/bookbinder/example/ExampleBook.java) uses every building block and is meant to be copied from. Only the package `me.tinyoverflow.bookbinder.api` is meant for mods, everything else can change at any time.

## Toasts

A toast is a small note for a short message, in the game and above open screens:

```java
Toasts.show(BookToast.of("my-mod", Component.literal("Chest remembered"))
    .text(Component.literal("It is in the book now."))
    .icon(Items.WRITABLE_BOOK));
```

With an id you can update it. The time starts again, and if the toast is already gone, a new one appears. This way one toast can accompany something that takes a while:

```java
var toast = BookToast.of("my-mod", Component.literal("Loading recipes")).id("recipes");
Toasts.show(toast.progress(0.3).stay());
// later
Toasts.show(toast.progress(1));
```

- `stay()` keeps a toast until you update it without `stay()` or call `Toasts.close("my-mod", "recipes")`. Always do one of the two, also after an error: at most three toasts are visible, and the others wait. Leaving the world removes toasts that stay.
- Titles and texts are never cut off. They are broken into lines and the toast grows.
- You can call `Toasts` from any thread and at any time, even while the game is starting. Minecraft only knows its items once a world was joined, before that `icon(Items.…)` is left out and a `new ItemStack(…)` throws. A sprite always works.
- At most 20 toasts of each mod wait, more are dropped.
- Position, time and turning off the toasts of single mods are up to the player and shared by all mods. For now they are only in `config/bookbinder.json`, with 1 to 60 seconds and the positions `TOP_LEFT`, `TOP`, `TOP_RIGHT`, `BOTTOM_LEFT`, `BOTTOM` and `BOTTOM_RIGHT`:

```json
{ "toasts": { "position": "TOP_RIGHT", "seconds": 5, "disabled": ["some-mod"] } }
```

## Building

You need JDK 25.

```sh
./gradlew build                 # jar in build/libs
./gradlew runClientGameTest     # tests in a real client, needs a display
```

## License

[LGPL-3.0-only](COPYING.LESSER). Your mod can have any license as long as it only uses Bookbinder. If you change Bookbinder itself, you have to share these changes under the same license.
