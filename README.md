# Bookbinder

A library for client-side Fabric mods whose screens look like an open book. It brings the book itself, its light, dark and resource pack designs, and the building blocks for the pages: tabs, buttons, text fields, lists that scroll, item slots and tooltips.

Players do not install Bookbinder. Every mod that uses it carries it inside its own jar, and Fabric Loader picks the newest one. The player chooses the design once, and it applies to all of these mods.

> [!NOTE]
> Bookbinder is at an early stage. Until version 1.0.0, every new version may change the API.

## Using it in your mod

Bookbinder is not published yet. For now, build it yourself with `./gradlew publishToMavenLocal` and embed it:

```kotlin
repositories {
    mavenLocal { content { includeGroup("io.github.tinyoverflow") } }
}

dependencies {
    implementation("io.github.tinyoverflow:bookbinder:$bookbinder_version")
    include("io.github.tinyoverflow:bookbinder:$bookbinder_version")
}
```

In your `fabric.mod.json`, require at least the version you build against:

```json
"depends": {
  "bookbinder": ">=0.0.0"
}
```

Keep this number up to date. If the player has a separate Bookbinder jar in the mods folder, Fabric Loader prefers it over the embedded ones, even if it is older. With the right minimum version, the game names the problem at startup instead of crashing later.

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

[ExampleBook](src/example/java/io/github/tinyoverflow/bookbinder/example/ExampleBook.java) uses every building block and is meant to be copied from. Only the package `io.github.tinyoverflow.bookbinder.api` is meant for mods, everything else can change at any time.

## Building

You need JDK 25.

```sh
./gradlew build                 # jar in build/libs
./gradlew runClientGameTest     # tests in a real client, needs a display
```

## License

[LGPL-3.0-only](COPYING.LESSER). Your mod can have any license as long as it only uses Bookbinder. If you change Bookbinder itself, you have to share these changes under the same license.
