package me.tinyoverflow.bookbinder.api.xml;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.widget.BookEntity;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.api.xml.XmlException.Place;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** An attribute of an {@link Element}. The descriptions end up in the schema, so the IDE shows them. */
public final class Attribute {
    enum Kind { TEXT, STRING, NUMBER, DECIMAL, FLAG, LENGTH, COLOR, RGB, ITEM, BLOCK, ENTITY, CHOICE, COMMAND, LIST, VALUE, QUERY, ANY }

    static final Map<String, BookColor> COLORS = Map.of("Gold", BookColor.GOLD, "Green", BookColor.GREEN, "Red", BookColor.RED,
        "Blue", BookColor.BLUE, "Purple", BookColor.PURPLE, "Orange", BookColor.ORANGE, "Gray", BookColor.GRAY);
    static final String ITEM_PATTERN = "([a-z0-9_.\\-]+:)?[a-z0-9_.\\-/]+";

    static final String ENTITY_PATTERN = ITEM_PATTERN;
    static final String BLOCK_PATTERN = ITEM_PATTERN + "(\\[[a-z0-9_=, ]*])?";

    final String name;
    final Kind kind;
    final String doc;
    final List<String> choices;
    boolean required;
    boolean writable;
    private int least = Integer.MIN_VALUE;
    String fallback;
    /** For what the widget passes on: a class, or the name of the attribute with the list whose entries are passed on. */
    Object passes;

    private Attribute(String name, Kind kind, String doc, List<String> choices) {
        this.name = name;
        this.kind = kind;
        this.doc = doc;
        this.choices = choices;
    }

    /** A text for the player: plain, translated or bound to anything. */
    public static Attribute text(String name, String doc) { return new Attribute(name, Kind.TEXT, doc, List.of()); }
    /** A text for the program that cannot be bound. */
    public static Attribute string(String name, String doc) { return new Attribute(name, Kind.STRING, doc, List.of()); }
    public static Attribute number(String name, String doc) { return new Attribute(name, Kind.NUMBER, doc, List.of()); }
    public static Attribute decimal(String name, String doc) { return new Attribute(name, Kind.DECIMAL, doc, List.of()); }
    /** {@code True} or {@code False}. */
    public static Attribute flag(String name, String doc) { return new Attribute(name, Kind.FLAG, doc, List.of()); }
    static Attribute length(String name, String doc) { return new Attribute(name, Kind.LENGTH, doc, List.of()); }
    /** One of the palette or {@code #RRGGBB}. */
    public static Attribute color(String name, String doc) { return new Attribute(name, Kind.COLOR, doc, List.of()); }
    /** A color as a number, {@code #RRGGBB}. */
    public static Attribute rgb(String name, String doc) { return new Attribute(name, Kind.RGB, doc, List.of()); }
    public static Attribute item(String name, String doc) { return new Attribute(name, Kind.ITEM, doc, List.of()); }
    /** The id of a block, with its properties if they matter: {@code minecraft:furnace[lit=true]}. */
    public static Attribute block(String name, String doc) { return new Attribute(name, Kind.BLOCK, doc, List.of()); }
    /** The id of a mob, {@code minecraft:player} for whoever is playing, or the UUID of any player. */
    public static Attribute entity(String name, String doc) { return new Attribute(name, Kind.ENTITY, doc, List.of()); }
    /** One of the values of an enum. It cannot be bound. */
    public static <E extends Enum<E>> Attribute choice(String name, Class<E> values, String doc) {
        return new Attribute(name, Kind.CHOICE, doc, Arrays.stream(values.getEnumConstants()).map(Attribute::titleOf).toList());
    }
    /** A public method. */
    public static Attribute command(String name, String doc) { return new Attribute(name, Kind.COMMAND, doc, List.of()); }
    /** A list or an array. */
    public static Attribute list(String name, String doc) { return new Attribute(name, Kind.LIST, doc, List.of()); }
    /** Anything. */
    public static Attribute value(String name, String doc) { return new Attribute(name, Kind.VALUE, doc, List.of()); }
    static Attribute query(String name, String doc) { return new Attribute(name, Kind.QUERY, doc, List.of()); }

    /** Passed on to a control, which checks it where it uses it. */
    static Attribute any(String name, String doc) { return new Attribute(name, Kind.ANY, doc, List.of()); }

    public Attribute required() {
        required = true;
        return this;
    }

    /** The widget changes it, so it has to be bound to something that can be written. */
    public Attribute writable() {
        writable = true;
        return this;
    }

    /** For numbers that are written into the file. A binding can still be lower. */
    public Attribute atLeast(int least) {
        this.least = least;
        return this;
    }

    /** Used if the attribute is missing. */
    public Attribute fallback(String value) {
        fallback = value;
        return this;
    }

    /** For commands and values: what they get. */
    public Attribute passes(Class<?> type) {
        passes = type;
        return this;
    }

    /** For commands and values: they get an entry of the list in that attribute. */
    public Attribute passesEntryOf(String list) {
        passes = list;
        return this;
    }

    static String titleOf(Enum<?> value) {
        String name = value.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /** @param passed the type of what the widget passes on, or null */
    void check(Expression expression, Type passed, Place place) {
        if (kind == Kind.ANY) return;
        switch (expression.kind) {
            case CONSTANT -> checkConstant(expression.text, place);
            case TEXT -> {
                if (kind != Kind.TEXT) throw new XmlException(place, name + " is not a text for the player, so it cannot be translated");
            }
            case BINDING -> {
                if (kind == Kind.STRING || kind == Kind.CHOICE || kind == Kind.LENGTH) throw new XmlException(place, name + " cannot be bound, write the value into the file");
                if (kind == Kind.COMMAND) {
                    expression.command(passed);
                    return;
                }
                Value value = expression.value();
                Class<?> type = Member.boxed(Member.classOf(value.type()));
                if (expression.negated && kind != Kind.FLAG) throw new XmlException(place, "Only true and false can be turned around with !, but " + name + " needs " + describe());
                if (type != Object.class && !reads(type)) throw new XmlException(place, name + " needs " + describe() + ", but \"" + expression.text + "\" is " + type.getSimpleName());
                if (!writable) return;
                if (expression.format != null) throw new XmlException(place, name + " changes its value, so it cannot have a Format");
                if (!value.isWritable()) throw new XmlException(place, name + " changes its value, but \"" + expression.text + "\" can only be read. Make the field not final or add a setter");
                if (Member.isOpen(value.type())) throw new XmlException(place, "The code does not say which type \"" + expression.text + "\" has, so " + name + " cannot change it");
                if (type != Object.class && !writes(type, passed)) throw new XmlException(place, name + " cannot store its value in \"" + expression.text + "\", which is " + type.getSimpleName());
            }
        }
    }

    private boolean reads(Class<?> type) {
        return switch (kind) {
            case NUMBER, RGB, DECIMAL -> Number.class.isAssignableFrom(type);
            case FLAG -> type == Boolean.class;
            case COLOR -> type == BookColor.class || type == Integer.class;
            case ITEM -> Item.class.isAssignableFrom(type) || type == ItemStack.class || type == String.class || type == Identifier.class;
            case BLOCK -> Block.class.isAssignableFrom(type) || List.of(BlockState.class, String.class, Identifier.class).contains(type);
            case ENTITY -> List.of(BookEntity.class, UUID.class, String.class, Identifier.class).contains(type) || EntityType.class.isAssignableFrom(type) || Entity.class.isAssignableFrom(type);
            case LIST -> Iterable.class.isAssignableFrom(type) || type.isArray();
            case QUERY -> type == String.class || type == SearchQuery.class;
            default -> true;
        };
    }

    private boolean writes(Class<?> type, Type passed) {
        return switch (kind) {
            case TEXT -> type == String.class;
            case NUMBER, RGB, DECIMAL -> List.of(Integer.class, Long.class, Double.class, Float.class, Number.class).contains(type);
            case ITEM -> type == Item.class || type == String.class || type == Identifier.class;
            case VALUE -> passed == null || Member.classOf(passed) == Object.class || type.isAssignableFrom(Member.boxed(Member.classOf(passed)));
            default -> true;
        };
    }

    private String describe() {
        return switch (kind) {
            case NUMBER, DECIMAL -> "a number";
            case FLAG -> "true or false";
            case COLOR, RGB -> "a color";
            case ITEM -> "an item";
            case BLOCK -> "a Block, a BlockState or an id";
            case ENTITY -> "a BookEntity, an EntityType, an Entity, an id or a UUID";
            case LIST -> "a list";
            case QUERY -> "a String or a SearchQuery";
            default -> "another value";
        };
    }

    private void checkConstant(String text, Place place) {
        if (writable) throw new XmlException(place, name + " changes its value, so it needs a binding like {Binding name}");
        String problem = switch (kind) {
            case NUMBER -> matches("-?\\d{1,9}", text) ? null : "is not a whole number";
            case DECIMAL -> matches("-?\\d+(\\.\\d+)?", text) ? null : "is not a number";
            case FLAG -> text.equalsIgnoreCase("True") || text.equalsIgnoreCase("False") ? null : "is not True or False";
            case COLOR -> isColor(text) || COLORS.keySet().stream().anyMatch(text::equalsIgnoreCase) ? null : "is not a color. Use #RRGGBB or one of " + String.join(", ", new java.util.TreeSet<>(COLORS.keySet()));
            case RGB -> isColor(text) ? null : "is not a color, use #RRGGBB";
            case ITEM -> matches(ITEM_PATTERN, text) ? null : "is not the id of an item";
            case BLOCK -> matches(BLOCK_PATTERN, text) ? null : "is not the id of a block";
            case ENTITY -> matches(ENTITY_PATTERN, text) ? null : "is neither the id of an entity nor a UUID";
            case CHOICE -> choices.stream().anyMatch(text::equalsIgnoreCase) ? null : "is unknown" + Names.suggest(text, choices);
            case COMMAND, LIST, QUERY -> "has to be a binding like {Binding name}";
            case LENGTH -> {
                try {
                    Length.parse(text);
                    yield null;
                } catch (IllegalArgumentException e) {
                    throw new XmlException(place, name + ": " + e.getMessage());
                }
            }
            case TEXT, STRING, VALUE, ANY -> null;
        };
        if (problem == null && kind == Kind.NUMBER && Integer.parseInt(text.strip()) < least) problem = "is too small, it needs at least " + least;
        if (problem != null) throw new XmlException(place, name + "=\"" + text + "\" " + problem);
    }

    private static boolean matches(String pattern, String text) {
        return Pattern.matches(pattern, text.strip());
    }

    private static boolean isColor(String text) {
        return matches("#[0-9a-fA-F]{6}", text);
    }

    static BookColor colorOf(Object value) {
        if (value instanceof BookColor color) return color;
        if (value instanceof Number number) return BookColor.of(number.intValue());
        if (!(value instanceof String text)) return BookColor.GRAY;
        if (isColor(text)) return BookColor.of(rgbOf(text));
        return COLORS.entrySet().stream().filter(it -> it.getKey().equalsIgnoreCase(text.strip())).findFirst().map(Map.Entry::getValue).orElse(BookColor.GRAY);
    }

    static int rgbOf(String text) {
        return Integer.parseInt(text.strip().substring(1), 16);
    }

    /** Stores a number in the type that the code uses. */
    static Consumer<Number> numbers(Value value) {
        return number -> value.set(switch (Member.boxed(Member.classOf(value.type())).getSimpleName()) {
            case "Long" -> (Object) number.longValue();
            case "Double" -> number.doubleValue();
            case "Float" -> number.floatValue();
            default -> number;
        });
    }
}
