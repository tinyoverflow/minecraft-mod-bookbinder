package me.tinyoverflow.bookbinder.api.xml;

import java.util.Collection;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import me.tinyoverflow.bookbinder.api.xml.XmlException.Place;
import net.minecraft.network.chat.Component;

/** The value of an attribute: plain text, {@code {Text key}}, {@code {Binding path}} or {@code {Param name}}, which is replaced by what was passed on. */
final class Expression {
    enum Kind { CONSTANT, TEXT, BINDING }

    private static final String ROOT = "$root";

    final Kind kind;
    /** The constant, the key or the path. */
    final String text;
    final boolean negated;
    private final String format;
    private final String parameter;
    private final Scope scope;
    /** The parameter can stand in another file than the path, if a control adds it. */
    private final Scope parameterScope;
    private final Place place;

    private Expression(Kind kind, String text, boolean negated, String format, String parameter, Scope scope, Scope parameterScope, Place place) {
        this.kind = kind;
        this.text = text;
        this.negated = negated;
        this.format = format;
        this.parameter = parameter;
        this.scope = scope;
        this.parameterScope = parameterScope;
        this.place = place;
    }

    static Expression constant(String text, Place place) {
        return new Expression(Kind.CONSTANT, text, false, null, null, null, null, place);
    }

    /** Null for a parameter that was not passed on. */
    static Expression parse(String raw, Scope scope, Place place) {
        String text = raw.strip();
        if (text.startsWith("{}")) return constant(text.substring(2), place);
        if (!text.startsWith("{")) return constant(raw, place);
        if (!text.endsWith("}")) throw new XmlException(place, "The closing brace is missing in " + raw + ". Start with {} if the text begins with a brace");
        String inside = text.substring(1, text.length() - 1).strip();
        int space = inside.indexOf(' ');
        String kind = space < 0 ? inside : inside.substring(0, space);
        List<String> parts = split(space < 0 ? "" : inside.substring(space + 1));
        String first = "";
        String format = null;
        String parameter = null;
        for (int i = 0; i < parts.size(); i++) {
            String part = parts.get(i).strip();
            int equals = part.indexOf('=');
            String name = equals < 0 ? "" : part.substring(0, equals).strip();
            String value = unquote(part.substring(equals + 1).strip());
            if (name.isEmpty() && i == 0 || name.equals("Path")) first = value;
            else if (name.equals("Format")) format = value;
            else if (name.equals("Parameter")) parameter = value;
            else throw new XmlException(place, "Unknown \"" + part + "\" in " + raw + Names.suggest(name, Set.of("Path", "Format", "Parameter")));
        }
        return switch (kind) {
            case "Text" -> {
                if (first.isEmpty()) throw new XmlException(place, "{Text} needs the key of a translation");
                yield new Expression(Kind.TEXT, first, false, null, null, scope, scope, place);
            }
            case "Binding" -> binding(first, format, parameter, scope, place);
            case "Param" -> param(first, format, parameter, scope, place);
            default -> throw new XmlException(place, "Unknown {" + kind + "}" + Names.suggest(kind, Set.of("Binding", "Text", "Param")));
        };
    }

    private static Expression binding(String path, String format, String parameter, Scope scope, Place place) {
        boolean negated = path.startsWith("!");
        return new Expression(Kind.BINDING, negated ? path.substring(1).strip() : path, negated, format, parameter, scope, scope, place);
    }

    private static Expression param(String path, String format, String parameter, Scope scope, Place place) {
        if (scope.params() == null) throw new XmlException(place, "{Param} only exists in a file whose root is <Control>");
        boolean negated = path.startsWith("!");
        if (negated) path = path.substring(1).strip();
        int dot = path.indexOf('.');
        String name = dot < 0 ? path : path.substring(0, dot);
        if (!scope.params().containsKey(name)) throw new XmlException(place, "The control has no <Parameter Name=\"" + name + "\"/>" + Names.suggest(name, scope.params().keySet()));
        Expression passed = scope.params().get(name);
        if (passed == null || !negated && dot < 0 && format == null && parameter == null) return passed;
        if (passed.kind != Kind.BINDING) {
            if (negated) return constant(String.valueOf(!Boolean.parseBoolean(passed.text)), place);
            throw new XmlException(place, "\"" + name + "\" is \"" + passed.text + "\", so there is nothing inside of it");
        }
        String full = dot < 0 ? passed.text : passed.text.isEmpty() || passed.text.equals(".") ? path.substring(dot + 1) : passed.text + path.substring(dot);
        return new Expression(Kind.BINDING, full, negated != passed.negated, format != null ? format : passed.format, parameter != null ? parameter : passed.parameter, passed.scope, parameter != null ? scope : passed.parameterScope, place);
    }

    /** At commas, but not in quotes. */
    private static List<String> split(String text) {
        var parts = new ArrayList<String>();
        var part = new StringBuilder();
        boolean quoted = false;
        for (char c : text.toCharArray()) {
            if (c == '\'') quoted = !quoted;
            if (c == ',' && !quoted) {
                parts.add(part.toString());
                part.setLength(0);
            } else part.append(c);
        }
        if (!part.isEmpty() || !parts.isEmpty()) parts.add(part.toString());
        return parts;
    }

    private static String unquote(String text) {
        return text.length() > 1 && text.startsWith("'") && text.endsWith("'") ? text.substring(1, text.length() - 1) : text;
    }

    private Value find(String path, Scope scope) {
        if (path.equals(ROOT)) return scope.root();
        return path.startsWith(ROOT + ".") ? scope.root().at(path.substring(ROOT.length() + 1), place) : scope.model().at(path, place);
    }

    /** Only for bindings. */
    Value value() {
        return find(text, scope);
    }

    /** Only for bindings. */
    Consumer<Object> command(Type passed) {
        boolean root = text.startsWith(ROOT + ".");
        Value argument = parameter == null ? null : find(parameter, parameterScope);
        return (root ? scope.root() : scope.model()).command(root ? text.substring(ROOT.length() + 1) : text, argument, passed, place);
    }

    Component show(Object value) {
        return format == null ? plain(value) : format(format, value);
    }

    /** @param format a text with {@code %s} in it, or the key of a translation that gets the value */
    static Component format(String format, Object value) {
        return format.contains("%s") ? Component.literal(format.replace("%s", plain(value).getString())) : Component.translatable(format, plain(value));
    }

    /** Every entry of a list is a line and keeps its colors, a text is split where it breaks. */
    static List<Component> lines(Object value) {
        if (value instanceof Collection<?> all) return all.stream().map(Expression::plain).toList();
        return plain(value).getString().lines().map(it -> (Component) Component.literal(it)).toList();
    }

    static Component plain(Object value) {
        return value == null ? Component.empty() : value instanceof Component component ? component : Component.literal(String.valueOf(value));
    }
}
