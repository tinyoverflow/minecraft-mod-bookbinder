package me.tinyoverflow.bookbinder.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import me.tinyoverflow.bookbinder.internal.BookClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProgressBarTest {
    private final ProgressBar bar = new ProgressBar();

    @BeforeEach void setUp() { bar.setShowsLoss(true); }

    private void values(double... shares) {
        for (double share : shares) bar.setValue(share);
    }

    private void check(double shown, double lost) {
        assertEquals(shown, bar.getShown(), 1e-9);
        assertEquals(lost, bar.getLost(), 1e-9);
    }

    @Test void theFirstValueAppearsAtOnce() {
        values(.7);
        check(.7, .7);
    }

    @Test void aLossGrowsFromTheRightStaysAndRunsOut() {
        values(1, .5);
        check(1, 1);
        bar.step(.125);
        check(.75, 1);
        bar.step(.125);
        check(.5, 1);
        bar.step(.99);
        check(.5, 1);
        bar.step(.135);
        check(.5, .75);
        bar.step(.13);
        check(.5, .5);
    }

    @Test void anotherLossStopsTheWhitePartWhereItIs() {
        values(1, .5);
        bar.step(1.375);
        values(.2);
        bar.step(1.24);
        check(.2, .75);
        bar.step(.27);
        check(.2, .2);
    }

    @Test void aGainFillsSoftlyAndCoversTheWhitePart() {
        values(.2, .6);
        bar.step(.4);
        check(.4, .4);
        bar.step(.5);
        check(.6, .6);
    }

    @Test void theWhitePartIsAnOption() {
        bar.setShowsLoss(false);
        values(1, .5);
        bar.step(.125);
        check(.75, .75);
        bar.step(.125);
        check(.5, .5);
    }

    @Test void theSameValueDoesNotRestartAnything() {
        values(1, .5);
        bar.step(.9);
        values(.5);
        bar.step(.61);
        check(.5, .5);
    }

    @Test void withoutAnimationsEverythingJumps() {
        bar.setAnimated(false);
        values(1, .5);
        check(.5, .5);
    }

    @Test void wrongValuesAreLimited() {
        values(3);
        check(1, 1);
        var other = new ProgressBar();
        other.setValue(Double.NaN);
        assertEquals(0, other.getShown());
    }

    @Test void keepsUpWithAValueThatRisesAllTheTime() {
        values(0);
        for (int i = 1; i <= 60; i++) {
            values(i / 100.0);
            bar.step(.05);
        }
        assertTrue(bar.getShown() > .45, "Stuck at " + bar.getShown());
    }

    @Test void showsALossThatHappenedWhileItWasHidden() {
        var clock = BookClock.millis;
        try {
            long[] now = {0};
            BookClock.millis = () -> now[0];
            bar.setShowsLoss(true);
            values(1);
            bar.tick();
            now[0] = 60_000;
            values(.5);
            bar.tick();
            check(1, 1);
            now[0] += 125;
            bar.tick();
            check(.75, 1);
        } finally {
            BookClock.millis = clock;
        }
    }
}
