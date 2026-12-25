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

[The example book](src/example/java/me/tinyoverflow/bookbinder/example) shows every widget and is meant to be copied from. Only the package `me.tinyoverflow.bookbinder.api` is meant for mods, everything else can change at any time.

## Widgets

A page can consist of ready-made widgets. The book draws them and passes mouse and keyboard on to them:

```java
var rows = new Column(new Area(14, 32, 176, 172), 4).setScrolling()
    .add(new SwitchRow(0, 0, Component.literal("Through walls"), () -> config.throughWalls, value -> config.throughWalls = value))
    .add(new SliderRow(0, 0, Component.literal("Distance"), new NumberRange(16, 128, 8),
        value -> Component.literal(value + " blocks"), () -> config.distance, value -> config.distance = value));

BookPage left = new BookPage() {
    @Override public void draw(Pen pen, float delta) { pen.heading("Settings", 101); }
    @Override public List<BookWidget> widgets() { return List.of(rows); }
};
```

| Widget | For |
|---|---|
| `SwitchRow`, `ChoiceRow`, `SliderRow`, `NumberRow`, `ColorRow`, `ItemRow` | one value each, with a title |
| `Row`, `Column` | arrange widgets next to and below each other, a column can scroll |
| `SearchField` | typing right away, a cross to clear it, and an optional symbol for sorting |
| `EntryList` | entries with icon, second line and number, highlights what was searched for |
| `ItemGrid` | items in slots, nine in a row even next to a scroll bar |
| `TextButton`, `IconButton`, `PageTurner` | actions |
| `ConfirmButton` | actions that cannot be undone, asks first |
| `Picture`, `EmptyHint` | pictures and empty pages |

- Create widgets once, not in `widgets()` or with every frame. They remember where the player scrolled and what is open.
- Widgets read and write your values with the functions you give them and never keep a copy, only `PageTurner` knows its page itself. A slider reports every step while it is dragged, so save your file later. The best place is `closed()` in your screen, there a number typed last already counts.
- `SearchQuery` finds words in several texts. Filter with `matches`, or use `rate` to forgive typos as well and to show the best entries first.
- For your own widgets extend `BookWidget`, for notes on top of the page `BookOverlay`.

`ProgressBar` moves smoothly to its new value, unless you call `setAnimated(false)`. With `setShowsLoss(true)` the lost part stays white for a moment, for example for health. `BookColor` has colors that match the book, `BookColor.of(0x3366CC)` makes your own, `BookColor.of(0x3366CC, 0x7FA6FF)` with another shade for the dark design. The light and dark edges are calculated.

Players can turn off all animations for every mod at once, with `"animations": false` in `config/bookbinder.json`. Everything in Bookbinder follows that by itself, and mods cannot override it. If you move something yourself, use `Spring` or ask `Animations.areEnabled()`.

A `ScrollArea` moves smoothly and fades out into the paper where more follows. Draw your content with `scroll.draw(pen, () -> …)`.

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
