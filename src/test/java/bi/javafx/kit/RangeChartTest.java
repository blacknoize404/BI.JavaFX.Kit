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
        return new RangeChart.Point(minute * MINUTE, 0, Double.NaN, 0, true, "60 de 60 sin respuesta");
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

}
