package me.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import me.tinyoverflow.bookbinder.api.SegmentedBar.Segment;
import org.junit.jupiter.api.Test;

class SegmentedBarTest {
    @Test void segmentsFollowEachOther() {
        var bar = new SegmentedBar();
        bar.setSegments(List.of(new Segment(.25, BookColor.BLUE), new Segment(.5, BookColor.GREEN)));
        assertEquals(List.of(.25, .75), bar.getShown());
    }

    @Test void nothingIsLongerThanTheBar() {
        var bar = new SegmentedBar();
        bar.setSegments(List.of(new Segment(.75, BookColor.BLUE), new Segment(3, BookColor.GREEN), new Segment(.5, BookColor.GOLD)));
        assertEquals(List.of(.75, 1.0, 1.0), bar.getShown());
    }

    @Test void impossibleSharesAreEmpty() {
        var bar = new SegmentedBar();
        bar.setSegments(List.of(new Segment(Double.NaN, BookColor.BLUE), new Segment(-1, BookColor.GREEN)));
        assertEquals(List.of(0.0, 0.0), bar.getShown());
    }

    @Test void segmentsCanDisappear() {
        var bar = new SegmentedBar();
        bar.setSegments(List.of(new Segment(.5, BookColor.BLUE), new Segment(.5, BookColor.GREEN)));
        bar.setSegments(List.of(new Segment(.5, BookColor.BLUE)));
        assertEquals(1, bar.getShown().size());
    }
}
