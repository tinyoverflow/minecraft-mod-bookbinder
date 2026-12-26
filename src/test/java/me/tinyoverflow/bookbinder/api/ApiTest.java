package me.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Everything mods can use is written down in {@code api.txt}, so that no change to it goes unnoticed. The newest version in
 * the mods folder serves all mods: Once there is a release, no line may disappear. Additions are fine, only a new abstract
 * method in something that mods implement is not.
 */
class ApiTest {
    private static final Path FILE = Path.of("api.txt");
    private static final Path CLASSES = Path.of("build/classes/java/main");

    @Test
    void isWrittenDown() throws Exception {
        String now = describe();
        String before = Files.exists(FILE) ? Files.readString(FILE) : "";
        Files.writeString(FILE, now);
        assertEquals(before, now, "The API has changed. api.txt is up to date again, look at the difference before you commit it");
    }

    /** Whatever is internal can change at any time, so a mod must not need it. */
    @Test
    void doesNotShowInternals() throws Exception {
        assertEquals(List.of(), describe().lines().filter(it -> it.contains("bookbinder.internal")).toList());
    }

    private static String describe() throws Exception {
        var types = new TreeMap<String, List<String>>();
        List<String> names;
        try (Stream<Path> files = Files.walk(CLASSES.resolve("me/tinyoverflow/bookbinder/api"))) {
            names = files.map(it -> CLASSES.relativize(it).toString()).filter(it -> it.endsWith(".class"))
                .map(it -> it.substring(0, it.length() - ".class".length()).replace('/', '.').replace('\\', '.')).toList();
        }
        for (String name : names) {
            Class<?> type = Class.forName(name, false, ApiTest.class.getClassLoader());
            if (isVisible(type)) types.put(type.getName(), members(type));
        }
        var text = new StringBuilder();
        types.forEach((name, members) -> text.append(String.join("\n    ", members)).append("\n\n"));
        return text.toString().strip().replace("me.tinyoverflow.bookbinder.api.", "") + "\n";
    }

    private static boolean isVisible(Class<?> type) {
        for (Class<?> it = type; it != null; it = it.getEnclosingClass()) {
            if (it.isAnonymousClass() || it.isLocalClass() || !isVisible(it.getModifiers(), it.getEnclosingClass())) return false;
        }
        return true;
    }

    /** Protected only matters where a mod can write a subclass. */
    private static boolean isVisible(int modifiers, Class<?> owner) {
        return Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers) && isOpen(owner);
    }

    private static boolean isOpen(Class<?> type) {
        return !Modifier.isFinal(type.getModifiers()) && Arrays.stream(type.getDeclaredConstructors())
            .anyMatch(it -> (it.getModifiers() & (Modifier.PUBLIC | Modifier.PROTECTED)) != 0);
    }

    private static List<String> members(Class<?> type) {
        var members = new ArrayList<String>();
        for (Field it : type.getDeclaredFields()) if (isShown(it)) members.add(it.toGenericString());
        for (Constructor<?> it : type.getDeclaredConstructors()) if (isShown(it)) members.add(it.toGenericString());
        for (Method it : type.getDeclaredMethods()) if (isShown(it)) members.add(it.toGenericString());
        String owner = type.getTypeName() + ".";
        members.replaceAll(it -> it.replace(owner, ""));
        members.sort(null);
        String parent = type.isInterface() || type.getGenericSuperclass() == null ? "" : " extends " + type.getGenericSuperclass().getTypeName();
        var interfaces = Arrays.stream(type.getGenericInterfaces()).map(Type::getTypeName).sorted().toList();
        members.addFirst(type.toGenericString() + parent + (interfaces.isEmpty() ? "" : " implements " + String.join(", ", interfaces)));
        return members;
    }

    private static boolean isShown(Member member) {
        return !member.isSynthetic() && isVisible(member.getModifiers(), member.getDeclaringClass());
    }
}
