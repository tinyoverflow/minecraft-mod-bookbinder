package me.tinyoverflow.bookbinder.api.xml;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.function.Consumer;
import java.util.function.Supplier;
import me.tinyoverflow.bookbinder.api.xml.XmlException.Place;
import org.slf4j.LoggerFactory;

/** Something that a binding points to. It is read whenever it is needed. */
interface Value extends Supplier<Object> {
    /** What the code says about it, {@code Object} if that is unknown. */
    Type type();

    default boolean isWritable() { return false; }

    default void set(Object value) {}

    static Value of(Type type, Supplier<Object> source) {
        return new Value() {
            @Override public Type type() { return type; }
            @Override public Object get() { return source.get(); }
        };
    }

    /** A part of this value, for example {@code player.name}. An empty path or a dot means the value itself. */
    default Value at(String path, Place place) {
        Value value = this;
        if (path.isEmpty() || path.equals(".")) return value;
        for (String name : path.split("\\.", -1)) value = part(value, name, path, place);
        return value;
    }

    private static Value part(Value owner, String name, String path, Place place) {
        if (!isName(name)) throw new XmlException(place, "\"" + path + "\" is not a path. Use names with dots between them, for example player.name");
        Class<?> known = Member.classOf(owner.type());
        if (known == Object.class) return new UnknownPart(owner, name);
        Member member = Member.find(known, name);
        if (member == null) throw new XmlException(place, Member.explain(known, name, false));
        return new Part(owner, member, Member.resolve(owner.type(), member.type()));
    }

    private static boolean isName(String name) {
        return !name.isEmpty() && Character.isJavaIdentifierStart(name.charAt(0)) && name.chars().allMatch(Character::isJavaIdentifierPart);
    }

    record Part(Value owner, Member member, Type type) implements Value {
        @Override public Object get() { return member.get(owner.get()); }
        @Override public boolean isWritable() { return member.writable(); }
        @Override public void set(Object value) { member.set(owner.get(), value); }
    }

    /** The code does not say what the owner is, for example in a {@code List<?>}, so it is found out at runtime. */
    record UnknownPart(Value owner, String name) implements Value {
        private Member member(Object object) { return object == null ? null : Member.find(object.getClass(), name); }

        @Override public Type type() { return Object.class; }

        @Override
        public Object get() {
            Object object = owner.get();
            Member member = member(object);
            return member == null ? null : member.get(object);
        }

        @Override public boolean isWritable() { return true; }

        @Override
        public void set(Object value) {
            Object object = owner.get();
            Member member = member(object);
            if (member != null && member.writable() && (value == null || Member.boxed(Member.classOf(member.type())).isInstance(value))) member.set(object, value);
        }
    }

    /** The method at the end of the path. It gets {@code argument} or else what the widget passes on, if it has a parameter. */
    default Consumer<Object> command(String path, Value argument, Type passed, Place place) {
        int dot = path.lastIndexOf('.');
        Value owner = at(dot < 0 ? "" : path.substring(0, dot), place);
        String name = path.substring(dot + 1);
        if (!isName(name)) throw new XmlException(place, "\"" + path + "\" is not the name of a method");
        Class<?> type = Member.classOf(owner.type());
        Type given = argument != null ? argument.type() : passed;
        Method method = given == null ? null : Member.method(type, name, 1);
        if (method == null && argument == null) method = Member.method(type, name, 0);
        if (method != null) {
            if (method.getParameterCount() == 1) {
                if (Member.isAmbiguous(type, name)) throw new XmlException(place, type.getSimpleName() + " has several methods " + name + " with one value, give them different names");
                Class<?> wanted = Member.boxed(Member.classOf(Member.resolve(owner.type(), method.getGenericParameterTypes()[0])));
                Class<?> has = Member.boxed(Member.classOf(given));
                if (has != Object.class && !wanted.isAssignableFrom(has)) throw new XmlException(place, name + " needs " + wanted.getSimpleName() + ", but gets " + has.getSimpleName());
            }
            Method found = method;
            return value -> call(owner.get(), found, argument != null ? argument.get() : value);
        }
        Member member = Member.find(type, name);
        if (member != null && Runnable.class.isAssignableFrom(Member.classOf(member.type()))) {
            return value -> {
                try {
                    if (member.get(owner.get()) instanceof Runnable action) action.run();
                } catch (RuntimeException e) {
                    LoggerFactory.getLogger("Bookbinder").error("{}.{} failed", type.getSimpleName(), name, e);
                }
            };
        }
        if (type == Object.class) {
            return value -> {
                Object object = owner.get();
                Object sent = argument != null ? argument.get() : value;
                Method found = object == null ? null : Member.method(object.getClass(), name, 1);
                if (found == null && object != null) found = Member.method(object.getClass(), name, 0);
                if (found != null) call(object, found, sent);
            };
        }
        if (Member.method(type, name, 1) != null) throw new XmlException(place, name + " needs a value. Add it with {Binding " + path + ", Parameter=…}");
        throw new XmlException(place, Member.explain(type, name, true));
    }

    private static void call(Object owner, Method method, Object argument) {
        if (owner == null) return;
        try {
            if (method.getParameterCount() == 0) method.invoke(owner);
            else method.invoke(owner, argument);
        } catch (InvocationTargetException | IllegalAccessException | IllegalArgumentException e) {
            // Called by a click, so every time matters, but the game goes on.
            LoggerFactory.getLogger("Bookbinder").error("{}.{} failed", owner.getClass().getSimpleName(), method.getName(), e instanceof InvocationTargetException ? e.getCause() : e);
        }
    }
}
