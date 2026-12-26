package me.tinyoverflow.bookbinder.api.xml;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.lang.reflect.Type;
import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;
import me.tinyoverflow.bookbinder.api.BookColor;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.widget.BookEntity;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import me.tinyoverflow.bookbinder.api.widget.Length;
import me.tinyoverflow.bookbinder.internal.Stacks;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What stands in the file for one widget. Suppliers always give the newest value of a binding, so pass them on to the widget.
 * If an attribute is missing, they give its fallback, or nothing: an empty text, 0 or false.
 */
public final class Attributes {
    private final Node node;
    private final Element element;
    private final Scope scope;
    private final XmlBuilder builder;

    Attributes(Node node, Element element, Scope scope, XmlBuilder builder) {
        this.node = node;
        this.element = element;
        this.scope = scope;
        this.builder = builder;
    }

    /** Null if it is missing. */
    Expression find(String name) {
        Attribute attribute = element.attributes.get(name);
        if (attribute == null) throw new IllegalArgumentException("The element does not declare the attribute " + name);
        String raw = node.attributes().get(name);
        Expression found = raw == null ? null : Expression.parse(raw, scope, node.place());
        return found == null && attribute.fallback != null ? Expression.constant(attribute.fallback, node.place()) : found;
    }

    /** Whether it stands in the file or has a fallback. */
    public boolean has(String name) {
        return find(name) != null;
    }

    private Value bound(String name) {
        Expression expression = find(name);
        return expression != null && expression.kind == Expression.Kind.BINDING ? expression.value() : null;
    }

    private String constant(String name) {
        Expression expression = find(name);
        return expression == null ? null : expression.text;
    }

    /** Null if it is missing or bound, for checks. */
    Integer writtenNumber(String name) {
        Expression expression = find(name);
        return expression == null || expression.kind != Expression.Kind.CONSTANT ? null : Integer.valueOf(expression.text.strip());
    }

    public Supplier<Component> text(String name) {
        Expression expression = find(name);
        if (expression == null) return Component::empty;
        if (expression.kind == Expression.Kind.BINDING) {
            Value value = expression.value();
            return () -> expression.show(value.get());
        }
        Component text = expression.kind == Expression.Kind.TEXT ? Component.translatable(expression.text) : Component.literal(expression.text);
        return () -> text;
    }

    /** Like {@link #text}, but with several lines. It can also be bound to a list with one entry for each. Empty if it is missing. */
    public Supplier<List<Component>> lines(String name) {
        Expression expression = find(name);
        if (expression != null && expression.kind == Expression.Kind.BINDING) {
            Value value = expression.value();
            return () -> {
                Object now = value.get();
                return Expression.lines(now instanceof Collection ? now : expression.show(now));
            };
        }
        var text = text(name);
        return () -> Expression.lines(text.get());
    }

    /** Null if it is missing. */
    public String string(String name) {
        return constant(name);
    }

    public Consumer<String> changeText(String name) {
        Value value = bound(name);
        return value == null ? text -> {} : value::set;
    }

    private Supplier<Number> anyNumber(String name) {
        Value value = bound(name);
        if (value != null) return () -> value.get() instanceof Number number ? number : 0;
        String constant = constant(name);
        Number number = constant == null ? 0 : Double.parseDouble(constant.strip());
        return () -> number;
    }

    public IntSupplier number(String name) {
        var number = anyNumber(name);
        return () -> number.get().intValue();
    }

    public IntConsumer changeNumber(String name) {
        Value value = bound(name);
        if (value == null) return number -> {};
        var change = Attribute.numbers(value);
        return change::accept;
    }

    public DoubleSupplier decimal(String name) {
        var number = anyNumber(name);
        return () -> number.get().doubleValue();
    }

    public BooleanSupplier flag(String name) {
        Expression expression = find(name);
        Value value = bound(name);
        if (value == null) {
            boolean constant = expression != null && Boolean.parseBoolean(expression.text.strip());
            return () -> constant;
        }
        return () -> Boolean.TRUE.equals(value.get()) != expression.negated;
    }

    public Consumer<Boolean> changeFlag(String name) {
        Expression expression = find(name);
        Value value = bound(name);
        return value == null ? flag -> {} : flag -> value.set(flag != expression.negated);
    }

    Length length(String name) {
        String constant = constant(name);
        return constant == null ? null : Length.parse(constant);
    }

    public Supplier<BookColor> color(String name) {
        Value value = bound(name);
        if (value != null) return () -> Attribute.colorOf(value.get());
        BookColor color = Attribute.colorOf(constant(name));
        return () -> color;
    }

    /** As {@code 0xRRGGBB}. */
    public IntSupplier rgb(String name) {
        if (bound(name) != null) return number(name);
        String constant = constant(name);
        int color = constant == null ? 0 : Attribute.rgbOf(constant);
        return () -> color;
    }

    public IntConsumer changeRgb(String name) {
        return changeNumber(name);
    }

    /** Null without a choice. */
    public <E extends Enum<E>> E choice(String name, Class<E> values) {
        String constant = constant(name);
        return constant == null ? null : Arrays.stream(values.getEnumConstants()).filter(it -> it.name().equalsIgnoreCase(constant.strip())).findFirst().orElseThrow();
    }

    private static Item itemOf(Object value) {
        return switch (value) {
            case Item item -> item;
            case ItemStack stack -> stack.getItem();
            case Identifier id -> BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            case String text -> Identifier.tryParse(text.strip()) == null ? null : BuiltInRegistries.ITEM.getOptional(Identifier.tryParse(text.strip())).orElse(null);
            case null, default -> null;
        };
    }

    /** Null without an item. */
    public Supplier<Item> item(String name) {
        Value value = bound(name);
        if (value != null) return () -> itemOf(value.get());
        String constant = constant(name);
        if (constant == null) return () -> null;
        Item item = itemOf(constant);
        if (item == null) throw new XmlException(node.place(), "There is no item " + constant);
        return () -> item;
    }

    static BlockState blockOf(Object value) {
        return switch (value) {
            case BlockState state -> state;
            case Block block -> block.defaultBlockState();
            case Identifier id -> BuiltInRegistries.BLOCK.getOptional(id).map(Block::defaultBlockState).orElse(null);
            case String text -> {
                try {
                    yield BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text.strip(), false).blockState();
                } catch (CommandSyntaxException e) {
                    yield null;
                }
            }
            case null, default -> null;
        };
    }

    /** Null without a block. */
    public Supplier<BlockState> block(String name) {
        Value value = bound(name);
        if (value != null) return () -> blockOf(value.get());
        String constant = constant(name);
        if (constant == null) return () -> null;
        BlockState block = blockOf(constant);
        if (block == null) throw new XmlException(node.place(), "There is no block " + constant);
        return () -> block;
    }

    static BookEntity entityOf(Object value) {
        return switch (value) {
            case BookEntity entity -> entity;
            case EntityType<?> type -> BookEntity.of(type);
            case Entity entity -> BookEntity.of(entity);
            case UUID id -> BookEntity.player(id);
            case Identifier id -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(BookEntity::of).orElse(null);
            case String text -> {
                try {
                    // Otherwise it also takes shorter ones.
                    if (text.strip().length() == 36) yield BookEntity.player(UUID.fromString(text.strip()));
                } catch (IllegalArgumentException e) {
                    // Then it is an id.
                }
                Identifier id = Identifier.tryParse(text.strip());
                yield id == null ? null : entityOf(id);
            }
            case null, default -> null;
        };
    }

    /** Null without an entity. */
    public Supplier<BookEntity> entity(String name) {
        Value value = bound(name);
        if (value != null) return () -> entityOf(value.get());
        String constant = constant(name);
        if (constant == null) return () -> null;
        BookEntity entity = entityOf(constant);
        if (entity == null) throw new XmlException(node.place(), "There is no entity " + constant);
        return () -> entity;
    }

    /** Empty without an item, never null. */
    public Supplier<ItemStack> stack(String name) {
        Value value = bound(name);
        var item = item(name);
        return () -> value != null ? stackOf(value.get()) : stackOf(item.get());
    }

    static ItemStack stackOf(Object value) {
        if (value instanceof ItemStack stack) return stack;
        Item item = itemOf(value);
        return item == null || item == Items.AIR ? ItemStack.EMPTY : Stacks.of(item);
    }

    public Consumer<Item> changeItem(String name) {
        Value value = bound(name);
        if (value == null) return item -> {};
        Class<?> type = Member.classOf(value.type());
        return item -> {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            value.set(type == String.class ? id.toString() : type == Identifier.class ? id : item);
        };
    }

    /** Does nothing if it is missing. */
    public Runnable command(String name) {
        var action = action(name);
        return () -> action.accept(null);
    }

    /** A command that gets what it is given, if its method has a parameter. */
    public Consumer<Object> action(String name) {
        Expression expression = find(name);
        return expression == null ? value -> {} : expression.command(passed(element.attributes.get(name)));
    }

    /** The newest entries as a copy without null. */
    public Supplier<List<Object>> list(String name) {
        Value value = bound(name);
        return () -> switch (value == null ? null : value.get()) {
            case Collection<?> all -> all.stream().filter(Objects::nonNull).map(it -> (Object) it).toList();
            case Iterable<?> all -> StreamSupport.stream(all.spliterator(), false).filter(Objects::nonNull).map(it -> (Object) it).toList();
            case Object[] all -> Arrays.stream(all).filter(Objects::nonNull).toList();
            case Object all when all.getClass().isArray() -> IntStream.range(0, Array.getLength(all)).mapToObj(it -> Array.get(all, it)).toList();
            case null, default -> List.of();
        };
    }

    public Supplier<Object> value(String name) {
        Value value = bound(name);
        String constant = value == null ? constant(name) : null;
        return value != null ? value : () -> constant;
    }

    public Consumer<Object> changeValue(String name) {
        Value value = bound(name);
        return value == null ? it -> {} : value::set;
    }

    /** What the code says about a value, {@code Object} if it does not say anything. */
    Class<?> typeOf(String name) {
        Value value = bound(name);
        return value == null ? Object.class : Member.boxed(Member.classOf(value.type()));
    }

    Consumer<SearchQuery> changeQuery(String name, Supplier<String> text) {
        Value value = bound(name);
        if (value == null) return query -> {};
        boolean isText = typeOf(name) != SearchQuery.class;
        return query -> value.set(isText ? text.get() : query);
    }

    /** What comes out of the widget for this attribute, null if nothing does. */
    Type passed(Attribute attribute) {
        if (attribute.passes instanceof Class<?> type) return type;
        return attribute.passes instanceof String list ? entryType(list) : null;
    }

    Type entryType(String list) {
        Value value = bound(list);
        return value == null ? Object.class : Member.itemOf(value.type());
    }

    /** Whether anything stands inside of it. */
    boolean hasChildren() {
        return !node.children().isEmpty();
    }

    boolean hasPart(String name) {
        return node.children().stream().anyMatch(it -> it.mod().isEmpty() && it.name().equals(name));
    }

    /** The widgets inside of this one. */
    public List<BookWidget> getWidgets() {
        return builder.widgets(node.children().stream().filter(it -> !it.mod().isEmpty() || !element.parts.containsKey(it.name())).toList(), scope);
    }

    /** The widgets inside of this one for an entry of a list. */
    BuiltEntry widgetsFor(Object entry, String list) {
        var own = builder.forEntry();
        return new BuiltEntry(own.widgets(node.children(), scope.withModel(Value.of(entryType(list), () -> entry))), own.updates);
    }

    record BuiltEntry(List<BookWidget> widgets, List<Runnable> updates) {}

    /** The parts with this name. */
    public List<Attributes> parts(String name) {
        Element part = element.parts.get(name).element();
        return node.children().stream().filter(it -> it.mod().isEmpty() && it.name().equals(name)).map(it -> new Attributes(it, part, scope, builder)).toList();
    }

    /**
     * The part that describes every entry of a list.
     *
     * @param read gets the attributes of the part once and returns what is asked for every entry
     * @return turns an entry into what {@code read} describes. Null if there is no such part
     */
    public <R> Function<Object, R> perEntry(String name, Function<Attributes, Supplier<R>> read) {
        Element.Part part = element.parts.get(name);
        Node found = node.children().stream().filter(it -> it.mod().isEmpty() && it.name().equals(name)).findFirst().orElse(null);
        if (found == null) return null;
        Object[] current = new Object[1];
        Scope inside = scope.withModel(Value.of(entryType(part.list()), () -> current[0]));
        Supplier<R> look = read.apply(new Attributes(found, part.element(), inside, builder));
        return entry -> {
            current[0] = entry;
            return look.get();
        };
    }

    /** The part that describes every entry of a list, with bindings that keep reading this entry. For widgets that are there at the same time. */
    Attributes partFor(Object entry, String name) {
        return partsFor(entry, name).getFirst();
    }

    /** Like {@link #partFor}, if there are several with that name. */
    List<Attributes> partsFor(Object entry, String name) {
        Element.Part part = element.parts.get(name);
        Scope inside = scope.withModel(Value.of(entryType(part.list()), () -> entry));
        return node.children().stream().filter(it -> it.mod().isEmpty() && it.name().equals(name)).map(it -> new Attributes(it, part.element(), inside, builder.forEntry())).toList();
    }

    /** Whatever the attribute is bound to. */
    Object get(String name) {
        return value(name).get();
    }

    void update() {
        builder.updates.forEach(Runnable::run);
    }

    /** For parts with a name. Widgets get theirs without it. */
    void giveName(BookWidget widget) {
        if (has("Name")) builder.named.putIfAbsent(string("Name"), widget);
    }

    /** Runs before every frame, for widgets that have to be told about new values. */
    public void onFrame(Runnable update) {
        builder.updates.add(update);
    }
}
