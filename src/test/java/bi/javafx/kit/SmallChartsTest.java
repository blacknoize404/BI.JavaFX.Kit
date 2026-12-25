package bi.javafx.kit;

import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmallChartsTest {

    @BeforeAll
    static void toolkit() throws Exception {
        Fx.start();
    }

    /** En una escena con el kit y ya colocado; así se resuelven los colores y las medidas. */
    private static <T extends javafx.scene.layout.Region> T laidOut(T chart) {

        Scene scene = new Scene(new StackPane(chart), 300, 200);
        Kit.style(scene, true);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        return chart;

    }

    /** Las barras dibujadas; la leyenda usa la misma clase para sus muestras. */
    private static long drawn(StackedBars bars) {
        return bars.lookupAll(".chart-bar").stream()
                .filter(node -> !node.getStyleClass().contains("chart-legend-item-symbol")).count();
    }

    private static long strokes(Path path) {
        return path.getElements().stream().filter(MoveTo.class::isInstance).count();
    }

    @Test
    void aSparklineBreaksAtGapsAndFailures() throws Exception {

        Sparkline chart = Fx.call(() -> {
            Sparkline line = new Sparkline();
            line.setRange(0, 100);
            line.setGap(10);
            line.setSeries(new Sparkline.Series(List.of(
                    new Sparkline.Point(0, 5), new Sparkline.Point(5, 6),
                    // Un hueco de 35
                    new Sparkline.Point(40, 7), new Sparkline.Point(45, 8),
                    // Un fallo
                    new Sparkline.Point(50, Double.NaN), new Sparkline.Point(55, 9)), false));
            return laidOut(line);
        });
        assertEquals(3, strokes(chart.linePaths().getFirst()));
        Fx.run(() -> {
            chart.setGap(0);
            chart.getScene().getRoot().layout();
        });
        assertEquals(2, strokes(chart.linePaths().getFirst()), "only the failure cuts it");

    }

    @Test
    void aSparklineKeepsRoomForItsLimitAndItsFloor() throws Exception {

        Fx.run(() -> {
            Sparkline line = new Sparkline();
            line.setHeadroom(1);
            line.setFloor(50);
            line.setSeries(Sparkline.Series.ofValues(new double[]{1, 2, 3}, 59, true));
            assertEquals(50, line.scale());
            line.setLimit(200);
            assertEquals(200, line.scale());
            line.setLimit(0);
            line.setSeries(Sparkline.Series.ofValues(new double[]{1, 300}, 59, true));
            assertEquals(300, line.scale());
        });

    }

    @Test
    void aSparklineTakesItsColoursFromTheThemeOrFromItsOwner() throws Exception {

        Fx.run(() -> {
            Sparkline line = new Sparkline();
            line.getStyleClass().add("transfer");
            line.setSeries(Sparkline.Series.ofValues(new double[]{1, 2}, 1, true),
                    Sparkline.Series.ofValues(new double[]{2, 1}, 1, false));
            laidOut(line);
            assertEquals(Color.web("#3FA9F5"), line.linePaths().get(0).getStroke());
            assertEquals(Color.web("#FBB03B"), line.linePaths().get(1).getStroke());
            line.setPaints(Color.RED, Color.BLUE);
            line.getScene().getRoot().applyCss();
            assertEquals(Color.RED, line.linePaths().get(0).getStroke());
            assertEquals(Color.BLUE, line.linePaths().get(1).getStroke());
        });

    }

    @Test
    void aRankingReadsFromTheTopAndKeepsLongNamesApart() throws Exception {

        Fx.run(() -> {
            StackedBars bars = new StackedBars(true);
            bars.setParts("Bajada", "Subida");
            bars.setLongestLabel(8);
            bars.setBars(List.of(
                    new StackedBars.Bar("servicio-a", List.of(9, 1), "a"),
                    new StackedBars.Bar("servicio-b", List.of(5, 1), "b"),
                    new StackedBars.Bar("corto", List.of(1, 1), null)));
            // El eje vertical empieza por abajo; el segundo, que se recortaría igual, sale entero
            assertEquals(List.of("corto", "servicio-b", "servici…"), bars.labels());
            laidOut(bars);
            assertEquals(6, drawn(bars));
        });

    }

    @Test
    void aBarWithoutDataKeepsItsSlot() throws Exception {

        Fx.run(() -> {
            StackedBars bars = new StackedBars();
            bars.setParts("Bajada", "Subida");
            bars.setBars(List.of(
                    new StackedBars.Bar("lun", List.of(3, 1), null),
                    new StackedBars.Bar("mar", List.of(), null),
                    new StackedBars.Bar("mié", List.of(4, 2), null)));
            assertEquals(List.of("lun", "mar", "mié"), bars.labels());
            laidOut(bars);
            assertEquals(4, drawn(bars));
            assertTrue(bars.getWidth() > 0 && bars.chart().getLayoutBounds().getWidth() == bars.getWidth());
        });

    }

}
