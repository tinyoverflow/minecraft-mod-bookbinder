package io.github.tinyoverflow.bookbinder.api;

import io.github.tinyoverflow.bookbinder.internal.Config;
import io.github.tinyoverflow.bookbinder.internal.SkinManager;

/** The design of all books. It is shared by every mod that uses Bookbinder. */
public final class Skins {
    private Skins() {}

    public static BookSkin active() {
        return SkinManager.active(getDesign());
    }

    public static Design getDesign() {
        return Config.get().design();
    }

    /** Takes effect immediately and is stored. */
    public static void setDesign(Design design) {
        Config.get().setDesign(design);
    }

    /**
     * For mods that had their own choice of design before Bookbinder: takes it over, unless there already is one.
     * It is stored permanently and applies to all mods, so do not use it to set a default for your mod.
     */
    public static void adoptDesign(Design design) {
        if (!Config.get().hasDesign()) setDesign(design);
    }

    /** Whether a server pack changes the GUI. The light book then replaces {@link Design#PACK}. */
    public static boolean isServerOverride() {
        return SkinManager.isServerOverride();
    }
}
