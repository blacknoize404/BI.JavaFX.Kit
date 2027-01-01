package bi.javafx.kit;

import javafx.scene.Scene;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RangeChartTest {

    private static final long MINUTE = 60_000;

    @BeforeAll
    static void toolkit() throws Exception {
        Fx.start();
    }

    private static RangeChart.Point point(long minute, double average) {
        return new RangeChart.Point(minute * MINUTE, average - 5, average, average + 5);
    }

    private static RangeChart.Point failed(long minute) {
        return new RangeChart.Point(minute * MINUTE, 0, Double.NaN, 0, 1, "60 de 60 sin respuesta");
    }

    /** De 0 a 9 y de 40 a 49: media hora sin medir entre medias. */
    private static RangeChart.Series withGap() {

        List<RangeChart.Point> points = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            points.add(point(i, 50));
        }
        for (int i = 40; i < 50; i++) {
            points.add(point(i, 80));
        }
        return new RangeChart.Series(0, 50 * MINUTE, MINUTE, points);

    }

    private static RangeChart laidOut(RangeChart.Series series, RangeChart.Series compared) throws Exception {

        return Fx.call(() -> {
            RangeChart chart = new RangeChart();
            chart.setFormats(value -> Math.round(value) + " ms", time -> time / MINUTE + "'", "ahora");
            chart.setData(series, compared);
            Kit.style(new Scene(chart, 500, 150), true);
            chart.applyCss();
            chart.layout();
            return chart;
        });

    }

    @Test
    void missingTimeSplitsTheLineInsteadOfJoiningItsEnds() throws Exception {

        assertEquals(2, withGap().segments().size());
        assertEquals(20 * MINUTE, withGap().covered());
        RangeChart chart = laidOut(withGap(), null);
        assertEquals(2, chart.averageStrokes());

        // El cursor lee el dato más cercano; sobre el hueco no inventa nada
        Fx.run(() -> chart.hover(30));
        assertEquals("3'\n45 ms  ·  50 ms  ·  55 ms", chart.cursorText());
        Fx.run(() -> chart.hover(250));
        assertEquals("", chart.cursorText());

    }

    @Test
    void oneLateSampleIsNotAGap() {

        RangeChart.Series series = new RangeChart.Series(0, 10 * MINUTE, MINUTE, List.of(point(0, 1), point(1, 1), point(3, 1), point(4, 1)));
        assertEquals(1, series.segments().size());
        assertNull(withGap().at(25 * MINUTE));

    }

    @Test
    void failuresCutTheLineAndConsecutiveOnesShareOneBand() throws Exception {

        List<RangeChart.Point> points = new ArrayList<>(List.of(point(0, 50), point(1, 50), failed(2), failed(3), failed(4), point(5, 50), point(6, 50)));
        points.add(failed(9));
        RangeChart chart = laidOut(new RangeChart.Series(0, 10 * MINUTE, MINUTE, points), null);
        assertEquals(2, chart.averageStrokes());
        assertEquals(2, chart.markCount(), "three in a row are one band");
        Fx.run(() -> chart.hover(150));
        assertEquals("3'\n60 de 60 sin respuesta", chart.cursorText());

        Fx.run(() -> {
            chart.setMarks(RangeChart.Marks.DOTS, null);
            chart.layout();
        });
        assertEquals(4, chart.markCount());

    }

    @Test
    void aLonePointAndAnEmptyChartAreDrawnWithoutTrouble() throws Exception {

        assertEquals(1, laidOut(new RangeChart.Series(0, 60 * MINUTE, MINUTE, List.of(point(30, 5))), null).averageStrokes());
        assertEquals(0, laidOut(new RangeChart.Series(0, 60 * MINUTE, MINUTE, List.of()), null).averageStrokes());
        assertEquals(0, laidOut(null, null).averageStrokes());

    }

    @Test
    void theOtherPeriodIsReadAtTheSamePlace() throws Exception {

        List<RangeChart.Point> now = new ArrayList<>();
        List<RangeChart.Point> before = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            before.add(point(i, 20));
            now.add(point(i + 10, 40));
        }
        RangeChart chart = laidOut(new RangeChart.Series(10 * MINUTE, 20 * MINUTE, MINUTE, now),
                new RangeChart.Series(0, 10 * MINUTE, MINUTE, before));
        Fx.run(() -> {
            chart.setComparedCaption("Antes");
            chart.hover(250);
        });
        assertTrue(chart.cursorText().endsWith("Antes (5'): 20 ms"), chart.cursorText());

    }

    /** Más fallos, más intensa la marca; uno entre cientos se ve, pero tenue. */
    @Test
    void theMarkIsStrongerTheMoreItStandsFor() throws Exception {

        double lone = RangeChart.markStrength(1 / 360.0);
        assertEquals(0, RangeChart.markStrength(0));
        assertEquals(1, RangeChart.markStrength(1), 1e-9);
        assertTrue(lone > 0.2 && lone < 0.3, "lone " + lone);
        assertTrue(RangeChart.markStrength(0.1) > lone && RangeChart.markStrength(0.5) > RangeChart.markStrength(0.1));

        List<RangeChart.Point> points = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            points.add(new RangeChart.Point(i * MINUTE + MINUTE / 2, 5, 10, 15, i < 3 ? 0.02 : 1, null));
        }
        RangeChart chart = laidOut(new RangeChart.Series(0, 6 * MINUTE, MINUTE, points), null);
        // Las tres flojas se juntan en una franja y las tres fuertes en otra, pegadas y sin solaparse
        List<javafx.scene.shape.Rectangle> bands = Fx.call(chart::markBands);
        assertEquals(2, bands.size());
        assertTrue(bands.get(0).getOpacity() < bands.get(1).getOpacity());
        assertEquals(bands.get(0).getX() + bands.get(0).getWidth(), bands.get(1).getX(), 1e-9);

    }

    @Test
    void compactChartUsesItsWholeHeightAndStillReadsTheCursor() throws Exception {

        String text = Fx.call(() -> {
            RangeChart chart = new RangeChart();
            chart.setCompact(true);
            chart.setFormats(value -> Math.round(value) + " ms", time -> time / MINUTE + "'", "ahora");
            chart.setData(withGap(), null);
            Kit.style(new Scene(chart, 240, 30), true);
            chart.applyCss();
            chart.layout();
            chart.hover(20);
            return chart.cursorText();
        });
        assertTrue(text.contains("ms"), text);

    }

    @Test
    void otherMeasuresAreLinesThatAlsoStopAtGapsAndShowInTheReading() throws Exception {

        String text = Fx.call(() -> {
            RangeChart chart = new RangeChart();
            chart.setFormats(value -> Math.round(value) + " ms", time -> time / MINUTE + "'", "ahora");
            chart.setData(withGap(), null);
            chart.setLines(List.of(new RangeChart.Overlay("otro", withGap(), null)));
            Kit.style(new Scene(chart, 500, 150), true);
            chart.applyCss();
            chart.layout();
            chart.hover(20);
            return chart.cursorText();
        });
        assertTrue(text.contains("otro: 50 ms"), text);
        int dots = Fx.call(() -> {
            RangeChart chart = new RangeChart();
            chart.setData(withGap(), null);
            chart.setLines(List.of(new RangeChart.Overlay("a", withGap(), javafx.scene.paint.Color.ORANGE),
                    new RangeChart.Overlay("b", withGap(), null)));
            Kit.style(new Scene(chart, 500, 150), true);
            chart.applyCss();
            chart.layout();
            chart.hover(20);
            return chart.lineDotCount();
        });
        assertEquals(2, dots, "a cursor dot on every line, not only the main one");

    }

    @Test
    void scrollingMovesWhatIsDrawnWithoutRedrawing() throws Exception {

        double[] result = Fx.call(() -> {
            RangeChart chart = new RangeChart();
            chart.setFormats(value -> Math.round(value) + " ms", time -> time / MINUTE + "'", "ahora");
            chart.setData(withGap(), null);
            Kit.style(new Scene(chart, 500, 150), true);
            chart.applyCss();
            chart.layout();
            long strokes = chart.averageStrokes();
            chart.scrollTo(5 * MINUTE, 55 * MINUTE);
            boolean stillLaidOut = !chart.isNeedsLayout();
            return new double[]{strokes, chart.averageStrokes(), stillLaidOut ? 1 : 0, chart.timelineShift()};
        });
        assertEquals(result[0], result[1], "nothing redrawn");
        assertEquals(1, result[2], "no new layout requested");
        assertEquals(-50, result[3], 0.5, "moved 5 of 50 minutes of 500 px to the left");

    }

}
