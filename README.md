<img src="https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-bookbinder/main/gallery/title.png" alt="Bookbinder" width="100%">

**Want your mod's screens to look like a real book?** Bookbinder is a library for client-side Fabric mods: an open book with light, dark and resource pack designs, and everything you need to fill its pages.

> [!NOTE]
> Bookbinder is at an early stage. Until version 1.0.0, every new version may change the API.

![A book with a searchable stock of blocks on the left page and the places of the selected one on the right](https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-bookbinder/main/gallery/book.png)

Players do not install Bookbinder. Every mod that uses it carries it inside its own jar, and Fabric Loader picks the newest one. The player chooses the design once, and it applies to all of these mods.

## Features

- **Building blocks:** tabs, buttons, text fields, lists that scroll, tables, item slots and tooltips.
- **Pages in XML:** describe a page in a file and bind it to your model.
- **Mobs, players, blocks and items** in 3D, which the player can turn.
- **Notes** next to the book, and **toasts** that match it.
- **Selections:** the player marks out a box of blocks in the world and pulls it into shape.
- **Settings:** a finished book for the settings of your mod, with or without Mod Menu.

| Mobs and players | Blocks and items |
| --- | --- |
| ![A list of mobs on the left page and a big creeper on the right](https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-bookbinder/main/gallery/figures.png) | ![A list of blocks and items on the left page and a big furnace on the right](https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-bookbinder/main/gallery/exhibits.png) |

These mods use it: [Stashbook](https://github.com/tinyoverflow/minecraft-mod-stashbook), [Pulseline](https://github.com/tinyoverflow/minecraft-mod-pulseline) and [Buildbook](https://github.com/tinyoverflow/minecraft-mod-buildbook).

## Using it in your mod

Bookbinder is not in a public Maven repository yet. For now, check out the [tag](https://github.com/tinyoverflow/minecraft-mod-bookbinder/tags) of the version you want, run `./gradlew publishToMavenLocal`, and embed it:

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
  "bookbinder": ">=0.4.0"
}
```

Keep this number up to date. If the player has a separate Bookbinder jar in the mods folder, Fabric Loader prefers it over the embedded ones, even if it is older. The minimum version makes it skip a jar that is too old for your mod.

If several mods bring different versions of Bookbinder, all of them share the newest one. That is why what `me.tinyoverflow.bookbinder.api` offers is only ever extended: a mod built against an old version keeps working.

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

Pages use book coordinates: the book is 396 wide, the fold is at 198, and the origin is the top left corner. It is 220 high and grows up to 320 if the window has space, `BookbinderScreen.getBookHeight()` tells you how much it is. On small windows the whole book shrinks, mouse included.

[The example book](src/example/java/me/tinyoverflow/bookbinder/example) shows every widget and is meant to be copied from. Start the game with it with `./gradlew runExample`: in a world, B opens the book with every widget and N one with a search page written in XML. Only the package `me.tinyoverflow.bookbinder.api` is meant for mods, everything else can change at any time.

## Widgets

A page usually consists of ready-made widgets that arrange themselves. The book draws them and passes mouse and keyboard on to them:

```java
BookPage left = BookPage.left(Component.literal("Settings"), new Column(4).setScrolling()
    .add(new SwitchRow(Component.literal("Through walls"), () -> config.throughWalls, value -> config.throughWalls = value))
    .add(new SliderRow(Component.literal("Distance"), new NumberRange(16, 128, 8),
        value -> Component.literal(value + " blocks"), () -> config.distance, value -> config.distance = value)));
```

| Widget | For |
|---|---|
| `Row`, `Column`, `Spacer` | arrange widgets next to and below each other, a column can scroll |
| `TextLine`, `Paragraph`, `Badge`, `ItemIcon`, `Picture`, `Bar`, `SegmentBar`, `EmptyHint` | show something |
| `EntityView` | a mob or a player in 3D, the whole body or the head. It can look at the mouse, turn by itself, or be turned and zoomed by the player |
| `EntityFace` | the flat face of a mob or a player, for lists |
| `BlockView`, `ItemView` | a block in any of its states, or an item, in 3D with the same movements |
| `Line`, `Leader` | a thin line, and dots between a name and a number |
| `SwitchRow`, `ChoiceRow`, `SliderRow`, `NumberRow`, `TextRow`, `ColorRow`, `ItemRow` | one value each, with a title |
| `TextInput`, `TextArea`, `NumberField` | text with one line or several, or a number, without a title |
| `SearchField` | typing right away, a cross to clear it, and an optional symbol for sorting |
| `EntryView` | entries to select from, as a list or a grid. With icon, second line and number, or made of any widgets. `setGroups` puts headers between them |
| `TreeView` | entries with others inside, like folders. It remembers what is open, and while the player searches it shows everything that was found |
| `DataGrid` | a table with titles that sort, any widgets in its cells, and lines and a frame if you want them |
| `ItemGrid` | items in slots, nine in a row even next to a scroll bar |
| `ColorPicker`, `ItemPicker` | what `ColorRow` and `ItemRow` open, directly on the page |
| `TextButton`, `IconButton`, `PageTurner` | actions |
| `ConfirmButton` | actions that cannot be undone, asks first |
| `Popover` | a note that a button opens, with any widgets on it, even some that open another note |
| `FilePicker` | a large note where the player chooses files, see [below](#choosing-files) |
| `ContextMenu` | what a click with the right mouse button opens. `TreeView`, `EntryView` and `DataGrid` have one with `setMenu` |
| `ChoiceSheet` | the note of `ChoiceRow` with its choices, for a button or widget of your own |

Every widget has a sensible size. Change it with `setWidth` and `setHeight`:

| Java | XML | Meaning |
|---|---|---|
| `Length.CONTENT` | `Auto` | as much as the widget needs |
| `Length.fixed(60)` | `60` | pixels of the book |
| `Length.share(2, 3)` | `2/3` | a part of the whole space |
| `Length.FILL`, `Length.fill(2)` | `*`, `2*` | what all others leave over, also those that come later |

With `setVisible(() -> …)` a widget disappears and the others move together. Without a `Row` or `Column` you can also give most widgets an `Area` and return them from `BookPage.widgets()`.

- Create widgets once, not in `widgets()` or with every frame. They remember where the player scrolled and what is open.
- Widgets read and write your values with the functions you give them and never keep a copy, only `PageTurner` knows its page itself. A slider reports every step while it is dragged, so save your file later. The best place is `closed()` in your screen, there a number typed last already counts.
- `SearchQuery` finds words in several texts. Filter with `matches`, or use `rate` to forgive typos as well and to show the best entries first.
- For your own widgets extend `Composite` if they consist of others, otherwise `BookWidget`. For something on top of the page use `Popover`, or extend `BookOverlay` to draw it yourself.

`ProgressBar` moves smoothly to its new value, unless you call `setAnimated(false)`. With `setShowsLoss(true)` the lost part stays white for a moment, for example for health. `BookColor` has colors that match the book, `BookColor.of(0x3366CC)` makes your own, `BookColor.of(0x3366CC, 0x7FA6FF)` with another shade for the dark design. The light and dark edges are calculated.

Players can turn off all animations for every mod at once, with `"animations": false` in `config/bookbinder.json`. Everything in Bookbinder follows that by itself, and mods cannot override it. If you move something yourself, use `Spring` or ask `Animations.areEnabled()`.

Everything that opens above a book fades in while it grows a little, or unfolds, as the player likes. To let something of your own appear softly, draw it with `Fade.draw(graphics, alpha, faded -> …)`. That includes texts, items and pictures in 3D.

A `ScrollArea` moves smoothly and fades out into the paper where more follows. Draw your content with `scroll.draw(pen, () -> …)`.

## Pages in XML

Instead of building a page in Java, you can describe it in a file and bind it to an object of yours, similar to XAML:

```java
public class SettingsModel {
    public boolean throughWalls = true;
    private int distance = 64;

    public int getDistance() { return distance; }
    public void setDistance(int distance) { this.distance = distance; }
    public void reset() { throughWalls = true; distance = 64; }
}
```

```xml
<!-- assets/my-mod/bookbinder/settings.xml -->
<Page xmlns="bookbinder" Title="{Text my-mod.settings}">
    <Column Gap="4" Scroll="True">
        <SwitchRow Title="Through walls" Value="{Binding throughWalls}"/>
        <SliderRow Title="Distance" Value="{Binding distance}" Min="16" Max="128" Step="8"
                   Format="%s blocks" Visible="{Binding throughWalls}"/>
        <TextButton Text="Reset" Click="{Binding reset}"/>
    </Column>
</Page>
```

```java
BookPage left = XmlPage.left(Identifier.fromNamespaceAndPath("my-mod", "settings"), new SettingsModel());
```

- **`{Binding name}`** is a public field, a getter with its setter, or a part of a record. For `Click` it is a public method. Paths like `{Binding chest.name}` work, and if something on the way is null, the widget is empty. `{Binding !name}` turns a flag around.
- **You do not have to report changes.** Widgets read their values with every frame. So keep getters fast, and calculate expensive things only when something changes.
- **`{Text key}`** is a translation from your language files. `Format="%s blocks"` or the key of a translation says how a value is shown.
- **Lists** describe one entry: `<EntryView Items="{Binding chests}"><Entry Title="{Binding name}"/></EntryView>`. Inside, `{Binding …}` means the entry and `{Binding $root.…}` still the page. `<Entry Group="{Binding world}">` together with a `<GroupHeader>` puts a header above entries that belong together. `<Repeat>` does the same without scrolling and selecting.
- **Trees** have entries with others inside: `<TreeView Items="{Binding folders}" Open="{Binding open}"><Node Title="{Binding name}" Children="{Binding inside}"/></TreeView>`. `open` is a `Set` of yours that the tree changes, so you decide how long it is remembered. With `Moved="{Binding move}"` the player can drag entries into others, and you get a `TreeView.Move`.
- **Menus** open with the right mouse button. `Menu="{Binding menu}"` at a `TreeView`, `EntryView` or `DataGrid` calls your method with a `ContextMenu.Opening`. It knows the entry, and you add what the player can do with it: `menu.add(ContextMenu.Entry.of(label, () -> rename()).withIcon(BookIcon.EDIT))`.
- **Your own look for entries:** instead of a `Title`, put any widgets into `<Entry>`, for example a `<Row>` with an `<ItemIcon>` and two texts. `EntryHeight="32"` sets the height of all entries, and `Query` belongs to the texts then.
- **Grids** are the same with `Columns="6"`, for example with an `<ItemIcon>` above a `<TextLine>`. Only the visible entries are created, so there can be thousands. [`stock.xml`](src/example/resources/assets/bookbinder-example/bookbinder/stock.xml) shows a grid and a list.
- **Tables** have a part for each column: `<DataGrid Items="{Binding chests}" RowLines="True"><GridColumn Title="Items" Text="{Binding amount}" Sort="{Binding amount}" Width="Auto" Align="End"/></DataGrid>`. Instead of a `Text`, any widgets can stand inside of `<GridColumn>`. Turn `Frame`, `HeaderLine`, `RowLines` and `ColumnLines` on or off, only `HeaderLine` is on by default. See [`table.xml`](src/example/resources/assets/bookbinder-example/bookbinder/table.xml).
- **Notes** stand inside of their button: `<TextButton Text="More"><Popover>…</Popover></TextButton>`.
- **Widgets of your own** only need a file with `<Control>`. See [`fill_level.xml`](src/example/resources/assets/bookbinder-example/bookbinder/fill_level.xml), which [`chests.xml`](src/example/resources/assets/bookbinder-example/bookbinder/chests.xml) uses as `<my:fill_level chest="…"/>`. A widget written in Java is added with `Elements.register`.
- **`Name="…"`** lets your code find a widget: `page.onLoaded(it -> it.find("list", EntryView.class).ifPresent(…))`. It runs again whenever the file was loaded again.
- **F3+T** loads changed files while the game is running. After a mistake the last working page stays, and a toast shows the file and the line. Resource packs of the player can replace the files, those of servers cannot.

`XmlPage.check` finds mistakes in a unit test, without starting the game:

```java
@Test void pagesFitTheirModels() {
    XmlPage.check(Identifier.fromNamespaceAndPath("my-mod", "settings"), SettingsModel.class);
}
```

**Completion in the IDE** comes from [the schema](src/main/resources/assets/bookbinder/schema/bookbinder.xsd). In IntelliJ open *Settings, Languages & Frameworks, Schemas and DTDs* and add the file with the URI `bookbinder`. It knows all elements, attributes and values. Names inside of `{Binding …}` are only checked by `XmlPage.check` and by the game.

## Mobs and players

`EntityView` shows a figure in 3D and `EntityFace` a flat face. Both take a `BookEntity`:

```java
new EntityView(() -> BookEntity.of(EntityTypes.CREEPER)).setMotion(ModelMotion.DRAG)
new EntityFace(() -> BookEntity.player(uuid))
```

```xml
<EntityView Entity="minecraft:creeper" Motion="Drag" Width="*" Height="*"/>
<EntityFace Entity="{Binding uuid}"/>
```

- `BookEntity.of` takes a kind of mob, or one from the world with everything it wears. `BookEntity.player()` is whoever is playing.
- `BookEntity.player(uuid)` is any player, also one who is not on the server. The game asks Mojang for the skin in the background and shows one of the usual ones until then.
- Players have both layers of their skin. `setOuterLayer(() -> false)`, or `OuterLayer="False"`, hides the second one with hats and jackets. It can also be bound to a setting.
- Sizes, heads and faces are read from the models. So mobs of other mods and resource packs work without any preparation.
- `ModelMotion` is `STILL`, `FOLLOW` for looking at the mouse, `SPIN` for turning, or `DRAG`: then the player turns the figure with the mouse, zooms with the wheel, and puts it back with a double click.
- Mobs need a world. Before that there is a question mark.
- Every `EntityView` draws its model with every frame. Use `EntityFace` in lists.

See [`figure.xml`](src/example/resources/assets/bookbinder-example/bookbinder/figure.xml). In the example mod, press M and open the tab with the armor stand.

## Blocks and items

`BlockView` and `ItemView` work the same way, for example for a handbook. They move like an `EntityView`:

```java
new BlockView(() -> Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true)).setMotion(ModelMotion.DRAG)
new ItemView(() -> stack).setMotion(ModelMotion.SPIN)
```

```xml
<BlockView Block="minecraft:furnace[lit=true]" Motion="Drag" Width="*" Height="*"/>
<ItemView Item="minecraft:diamond_sword" Motion="Spin"/>
```

- `BlockView` takes a `Block`, a `BlockState` or an id with properties. You start at its north side. Chests, heads and signs work too.
- It shows one block. Of doors, beds and tall plants that is one half, and water and lava have no model. `ItemView` shows a whole bed.
- `ItemView` takes an `Item` or an `ItemStack` with everything that changes its look. Flat items have the thickness they have in the hand.
- Blocks also work without a world. The game knows its items only after the first world was joined, before that the area stays empty.

See [`exhibit.xml`](src/example/resources/assets/bookbinder-example/bookbinder/exhibit.xml), it is the last tab of the example.

## Notes next to the book

A page can have a note that looks out from behind the book. It is a good place for explanations and pictures:

```java
BookPage.left(title, content).withNote(BookNote.of(Component.literal("Good to know"), new Paragraph(text)));
```

For a list there can be a sheet for each entry. When another entry is selected, the stack turns over to its sheet:

```xml
<Notes Items="{Binding mobs}" Selected="{Binding selected}">
    <Note Title="{Binding name}">
        <Paragraph Text="{Binding text}"/>
    </Note>
</Notes>
```

- If any page of a book has a note when the book opens, there is space for it. On pages without one it moves behind the book, and the book stays where it is.
- If the window is too small, only a corner of the paper is visible. A click on it lays the note on the left page. So do not put anything on a note that players must not miss.
- `Visible` should depend on the page and never on the mouse.

See [`mobs.xml`](src/example/resources/assets/bookbinder-example/bookbinder/mobs.xml) and [`NoteBook`](src/example/java/me/tinyoverflow/bookbinder/example/NoteBook.java). In the example mod, press M.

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
- Position, time and turning off the toasts of single mods are up to the player and shared by all mods. They are in the first chapter of the [settings](#settings).

## Selecting blocks in the world

![Flying above an unfinished house, with a green frame and golden handles around it](https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-bookbinder/main/gallery/selection.jpg)

Let the player mark out a box of blocks. They choose two corners and the height, and then pull at the handles until it fits:

```java
Selection.of(Component.literal("Building site"))
    .allow(box -> box.width() <= 64 && box.depth() <= 64)
    .onDone(box -> save(box))
    .onCancel(() -> client.gui.setScreen(new MyBook()))
    .start();
```

- The view leaves the player and flies while they choose. With `flying(false)` they stay on foot.
- `box(…)` skips the corners, so that they can change a box they chose before. `Selection.isInReach(…)` says if it is close enough.
- A note at the top of the screen says what to do. Hide what your mod draws there while `Selection.getActive()` is not null.
- Damage, another world, or `Selection.stop()` ends it, and then neither `onDone` nor `onCancel` is called.

The handles are two [Blockbench](https://www.blockbench.net) projects with their textures and animations: [`corner.bbmodel` and `side.bbmodel`](https://github.com/tinyoverflow/minecraft-mod-bookbinder/tree/main/src/main/resources/assets/bookbinder/blockbench). Resource packs can replace them at the same place, `assets/bookbinder/blockbench/`:

- The animation `show` plays when the player looks at a handle, and `hide` when they look away. Both have to be there.
- Bookbinder uses cubes, groups and keyframes for position, rotation and scale. Keyframes need plain numbers, not formulas.
- Textures have to be saved inside of the project, which is what Blockbench does unless you turn it off.

## Choosing files

`FilePicker` is a large note above the book, with the usual folders, a table that the player can sort, a path they can type, and space for a preview of your own:

```java
var picker = new FilePicker(Component.literal("Add schematics"), files -> read(files))
    .setEndings(Component.literal("Schematics"), List.of(".schem", ".nbt"))
    .setMany()
    .setFolder(() -> lastFolder, it -> lastFolder = it);
picker.setPreview(new TextLine(() -> nameOf(picker.getShown())));
var button = new IconButton(BookIcon.IMPORT, () -> Component.literal("Add"), picker);
```

Some launchers, for example those from Flatpak, hide a part of the folders from the game. The window of the system can still open them. A button in the note leads there, and from then on it opens right away, for all mods. The player can change that in the settings. You can also use the window alone:

```java
FileChooser.of(files -> read(files))
    .withEndings(Component.literal("Schematics"), List.of(".schem", ".nbt"))
    .withMany()
    .onFailed(() -> openFolder())
    .show();
```

It opens the window that the operating system has for this, and the game goes on behind it. If the player cancels, nothing is called.

## Settings

All mods that use Bookbinder share one book with settings. It has a table of contents, and every mod is a chapter with categories, a search and a note for explanations. Players reach it from a tab in your book, from Mod Menu, from a button in the menus, or with a key they choose.

Name your chapter in `fabric.mod.json`:

```json
"entrypoints": { "bookbinder": ["my.mod.MySettings"] }
```

```java
public final class MySettings implements BookbinderMod {
    private static final SettingsFile FILE = SettingsFile.of("my-mod"); // config/my-mod.json
    public static final SettingValue<Boolean> THROUGH_WALLS = FILE.toggle("throughWalls", true);

    @Override
    public SettingsChapter createSettings() {
        var chapter = new SettingsChapter();
        chapter.addCategory("marking", Component.translatable("my-mod.marking")).add(
            Setting.toggle(Component.translatable("my-mod.through_walls"), THROUGH_WALLS)
                .setDescription(Component.translatable("my-mod.through_walls.description")));
        return chapter;
    }
}
```

- There are switches, choices, sliders, numbers, texts, colors and buttons that ask first. If you keep your values somewhere else, describe them with `SettingValue.of(standard, get, set)`.
- Changes apply and are stored right away.
- Descriptions and pictures can depend on the value. The note already shows them while the mouse is on another value of a choice.
- `setPreview` puts a widget of your own above the explanation, for example a mob in 3D or something that moves. It gets the value below the mouse too.
- `setVisible` hides a setting or a category as long as it does not matter, for example because of another setting.
- A category can be a page of your own with `setPage`, and `setUnavailable` says why it cannot be used right now, for example outside of a world.
- The chapter is created whenever it is opened, also in the main menu. If your code fails, only your chapter is replaced by a hint.
- `BookbinderSettings.createScreen(parent, "my-mod")` opens your chapter from anywhere.

The table of contents shows buttons for `homepage`, `sources`, `issues`, `wiki` and `discord` from `contact` in your `fabric.mod.json`, and for the links that you have for Mod Menu.

Players can be told about new releases of your mod on GitHub. Add this to the same class:

```java
@Override
public UpdateSource getUpdates() {
    return UpdateSource.github("<owner>/<repository>").withModrinth("<id of the project>");
}
```

- Once per start, Bookbinder looks for a newer release. Each one is reported once with a toast. After that, only a dot stays on the tab for the settings.
- The table of contents has links to the new release, and to Modrinth as soon as the same version is there. Without a project on Modrinth, leave `withModrinth` out.
- Tags have to look like `v1.2.3` or `1.2.3`. Pre-releases are only offered to players who already have one, or a version below 1.0.
- A release is only offered to players whose version of the game fits `depends.minecraft` in `fabric.mod.json` at its tag. The version has to stand there as it is, not as a placeholder for your build. If the file is not at `src/main/resources/fabric.mod.json`, name its place with `withMetadata("fabric/src/main/resources/fabric.mod.json")`.
- Players can turn all of it off, then nothing is asked. While you develop your mod, nothing is asked either.

To let players arrange the tabs of your book, return an id from `getBookId()` in your screen and describe the book in `getBooks()`. Its namespace is the id of your mod, then the book also gets a tab for the settings.

You do not need an entrypoint for Mod Menu, Bookbinder adds the button there. Without Mod Menu, the table of contents lists all installed mods and opens the settings that they describe for Mod Menu.

See [`ExampleSettings`](src/example/java/me/tinyoverflow/bookbinder/example/ExampleSettings.java).

## Requirements

- Minecraft 26.3 with [Fabric Loader](https://fabricmc.net/use/)

## License

Copyright © 2026 tinyoverflow. Bookbinder is open source under the [GNU Lesser General Public License, version 3](https://github.com/tinyoverflow/minecraft-mod-bookbinder/blob/main/COPYING.LESSER). Your mod can have any license as long as it only uses Bookbinder. If you change Bookbinder itself and pass it on, its source code must be available under the same license.

The jar contains the interface of [Mod Menu](https://github.com/TerraformersMC/ModMenu), which is under the MIT license. It is only used if Mod Menu is not installed.

<!-- modrinth:end -->

## Building

You need JDK 25.

```sh
./gradlew build                 # jar in build/libs
./gradlew runExample            # the game with the example books
./gradlew runClientGameTest     # tests in a real client, needs a display
./gradlew runClientGameTest -PwithModMenu   # the same next to Mod Menu
```

`api.txt` lists everything that mods can use. The tests write it again when something changes and fail once. Once a version is released, lines must not disappear or change. New lines are fine, except for abstract methods in what mods implement or extend.

The page of every mod in this family follows the [same standard](https://github.com/tinyoverflow/minecraft-mod-common/blob/main/page/README.md): title, icons, pictures and the order of the README.
