package me.tinyoverflow.bookbinder.gametest;

import java.util.ArrayList;
import java.util.List;
import me.tinyoverflow.bookbinder.api.SearchQuery;

/** Everything on the page of changing.xml can change while it is open. */
public class ChangingModel {
    public String label = "a";
    public SearchQuery query = SearchQuery.EMPTY;
    public boolean canOpen = true;
    public final List<String> names = new ArrayList<>();
    public int lines = 1;

    public void clear() {
        names.clear();
    }
}
