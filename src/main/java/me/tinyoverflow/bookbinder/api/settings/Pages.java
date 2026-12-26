package me.tinyoverflow.bookbinder.api.settings;

import java.util.List;
import me.tinyoverflow.bookbinder.api.BookPage;
import me.tinyoverflow.bookbinder.api.SearchQuery;
import me.tinyoverflow.bookbinder.api.widget.BookWidget;
import net.minecraft.network.chat.Component;

/** Both open pages of the settings book and what stands on the note next to them. */
interface Pages {
    BookPage getLeft();

    BookPage getRight();

    /** Empty while there is no note. */
    List<Sheet> getSheets();

    /** Null for the first one. */
    Sheet getSelected();

    int getPosition(Sheet sheet);

    /** Null without a heading. */
    Component getTitle(Sheet sheet);

    BookWidget createContent(Sheet sheet);

    default SearchQuery getQuery() {
        return SearchQuery.EMPTY;
    }
}
