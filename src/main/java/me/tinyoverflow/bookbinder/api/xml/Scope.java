package me.tinyoverflow.bookbinder.api.xml;

import java.util.List;
import java.util.Map;

/**
 * What the expressions of an element refer to.
 *
 * @param model the entry inside of a list, otherwise the same as {@code root}
 * @param params what was passed on to a control, with null for what is missing. Null outside of controls
 * @param slot what stands inside of the element that uses the control
 * @param slotScope what the expressions in the slot refer to
 */
record Scope(Value model, Value root, Map<String, Expression> params, List<Node> slot, Scope slotScope) {
    static Scope of(Value model) {
        return new Scope(model, model, null, List.of(), null);
    }

    Scope withModel(Value model) {
        return new Scope(model, root, params, slot, slotScope);
    }
}
