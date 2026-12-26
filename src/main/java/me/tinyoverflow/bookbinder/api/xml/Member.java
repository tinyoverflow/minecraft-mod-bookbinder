package me.tinyoverflow.bookbinder.api.xml;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** A public part of a class that a binding can use: a field, or a getter with or without a setter. */
final class Member {
    private static final Logger LOGGER = LoggerFactory.getLogger("Bookbinder");
    private record Key(Class<?> owner, String name) {}
    private static final Map<Key, Member> KNOWN = new ConcurrentHashMap<>();

    private final String title;
    private final Type type;
    private final Field field;
    private final Method getter;
    private final Method setter;
    private boolean failed;

    private Member(String title, Type type, Field field, Method getter, Method setter) {
        this.title = title;
        this.type = type;
        this.field = field;
        this.getter = getter;
        this.setter = setter;
    }

    Type type() { return type; }

    boolean writable() {
        return setter != null || field != null && !Modifier.isFinal(field.getModifiers());
    }

    /** Null if there is no such part. */
    static Member find(Class<?> owner, String name) {
        Key key = new Key(owner, name);
        Member known = KNOWN.get(key);
        if (known != null) return known;
        Member found = search(owner, name);
        if (found != null) KNOWN.put(key, found);
        return found;
    }

    private static Member search(Class<?> owner, String name) {
        String title = owner.getSimpleName() + "." + name;
        String capital = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        for (String getterName : new String[] {"get" + capital, "is" + capital, name}) {
            Method getter = method(owner, getterName, 0);
            if (getter == null || getter.getReturnType() == void.class) continue;
            // Kotlin calls the setter of isOpen setOpen.
            boolean kotlinFlag = getterName.equals(name) && name.startsWith("is") && name.length() > 2;
            Method setter = Arrays.stream(owner.getMethods())
                .filter(it -> it.getName().equals("set" + (kotlinFlag ? name.substring(2) : capital)) && it.getParameterCount() == 1 && it.getParameterTypes()[0] == getter.getReturnType())
                .findFirst().orElse(null);
            open(getter);
            if (setter != null) open(setter);
            return new Member(title, getter.getGenericReturnType(), null, getter, setter);
        }
        for (Field field : owner.getFields()) {
            if (!field.getName().equals(name)) continue;
            open(field);
            return new Member(title, field.getGenericType(), field, null, null);
        }
        return null;
    }

    /** The class itself does not have to be public. */
    private static void open(AccessibleObject object) {
        object.trySetAccessible();
    }

    /** A public method, but nothing that every object has. Null if there is none. */
    static Method method(Class<?> owner, String name, int parameters) {
        for (Method method : owner.getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == parameters && !method.isBridge() && !isFromObject(method)) {
                open(method);
                return method;
            }
        }
        return null;
    }

    /** Whether it is not clear which of several methods is meant. */
    static boolean isAmbiguous(Class<?> owner, String name) {
        return Arrays.stream(owner.getMethods()).filter(it -> it.getName().equals(name) && it.getParameterCount() == 1 && !it.isBridge() && !isFromObject(it))
            .map(it -> it.getParameterTypes()[0]).distinct().count() > 1;
    }

    private static boolean isFromObject(Method method) {
        return Arrays.stream(Object.class.getDeclaredMethods()).anyMatch(it -> it.getName().equals(method.getName()) && it.getParameterCount() == method.getParameterCount());
    }

    /** Why a name was not found. */
    static String explain(Class<?> owner, String name, boolean command) {
        for (Class<?> type = owner; type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) if (field.getName().equals(name)) return owner.getSimpleName() + "." + name + " is not public";
            for (Method method : type.getDeclaredMethods()) if (method.getName().equals(name) && !Modifier.isPublic(method.getModifiers())) return owner.getSimpleName() + "." + name + "() is not public";
        }
        var names = new TreeSet<String>();
        for (Field field : owner.getFields()) names.add(field.getName());
        for (Method method : owner.getMethods()) {
            if (isFromObject(method) || method.getName().contains("$")) continue;
            boolean isVoid = method.getReturnType() == void.class;
            String full = method.getName();
            if (command && method.getParameterCount() <= 1) names.add(full);
            if (command || isVoid || method.getParameterCount() > 0) continue;
            int prefix = full.startsWith("get") ? 3 : full.startsWith("is") ? 2 : 0;
            names.add(prefix > 0 && full.length() > prefix && Character.isUpperCase(full.charAt(prefix)) ? Character.toLowerCase(full.charAt(prefix)) + full.substring(prefix + 1) : full);
        }
        return owner.getSimpleName() + " has no " + (command ? "method" : "public part") + " \"" + name + "\"" + Names.suggest(name, names);
    }

    Object get(Object owner) {
        if (owner == null) return null;
        try {
            return field != null ? field.get(owner) : getter.invoke(owner);
        } catch (ReflectiveOperationException | RuntimeException e) {
            report("read", e);
            return null;
        }
    }

    void set(Object owner, Object value) {
        if (owner == null) return;
        try {
            if (field != null) field.set(owner, value);
            else setter.invoke(owner, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            report("changed", e);
        }
    }

    /** Values are read with every frame, so it is only written once. */
    private void report(String action, Exception e) {
        if (failed) return;
        failed = true;
        LOGGER.error("{} could not be {}", title, action, e instanceof InvocationTargetException ? e.getCause() : e);
    }

    static Class<?> classOf(Type type) {
        return switch (type) {
            case Class<?> c -> c;
            case ParameterizedType generic -> (Class<?>) generic.getRawType();
            case WildcardType wildcard -> classOf(wildcard.getUpperBounds()[0]);
            case TypeVariable<?> variable -> classOf(variable.getBounds()[0]);
            case GenericArrayType array -> classOf(array.getGenericComponentType()).arrayType();
            default -> Object.class;
        };
    }

    /** What is in a list or an array. {@code Object} if the code does not say it. */
    static Type itemOf(Type list) {
        if (list instanceof GenericArrayType array) return array.getGenericComponentType();
        Class<?> type = classOf(list);
        if (type.isArray()) return type.getComponentType();
        Type item = resolve(list, Iterable.class.getTypeParameters()[0]);
        return item instanceof TypeVariable<?> ? Object.class : item;
    }

    private record Generic(Class<?> raw, Type[] arguments, Type outer) implements ParameterizedType {
        @Override public Type[] getActualTypeArguments() { return arguments; }
        @Override public Type getRawType() { return raw; }
        @Override public Type getOwnerType() { return outer; }
    }

    /** What a type inside of the owner really is: with a {@code Setting<Boolean>}, its {@code T} is a {@code Boolean}. Stays a variable if nobody says it. */
    static Type resolve(Type owner, Type type) {
        if (type instanceof Class<?>) return type;
        var known = new HashMap<TypeVariable<?>, Type>();
        collect(owner, known);
        return replace(type, known);
    }

    private static void collect(Type type, Map<TypeVariable<?>, Type> known) {
        switch (type) {
            case null -> {}
            case WildcardType wildcard -> collect(wildcard.getUpperBounds()[0], known);
            case TypeVariable<?> variable -> collect(variable.getBounds()[0], known);
            case ParameterizedType generic -> {
                var parameters = ((Class<?>) generic.getRawType()).getTypeParameters();
                for (int i = 0; i < parameters.length; i++) known.putIfAbsent(parameters[i], replace(generic.getActualTypeArguments()[i], known));
                collect(generic.getRawType(), known);
            }
            case Class<?> plain -> {
                collect(plain.getGenericSuperclass(), known);
                for (Type implemented : plain.getGenericInterfaces()) collect(implemented, known);
            }
            default -> {}
        }
    }

    private static Type replace(Type type, Map<TypeVariable<?>, Type> known) {
        return switch (type) {
            case TypeVariable<?> variable -> known.getOrDefault(variable, variable);
            case ParameterizedType generic -> new Generic((Class<?>) generic.getRawType(), Arrays.stream(generic.getActualTypeArguments()).map(it -> replace(it, known)).toArray(Type[]::new), generic.getOwnerType());
            case GenericArrayType array -> replace(array.getGenericComponentType(), known) instanceof Class<?> item ? item.arrayType() : array;
            default -> type;
        };
    }

    /** Whether the code leaves open what it is, so nobody can check what is written into it. */
    static boolean isOpen(Type type) {
        return type instanceof TypeVariable<?> || type instanceof WildcardType;
    }

    static Class<?> boxed(Class<?> type) {
        return java.lang.invoke.MethodType.methodType(type).wrap().returnType();
    }
}
