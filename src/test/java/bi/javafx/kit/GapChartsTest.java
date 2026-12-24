package bi.javafx.kit;

import javafx.collections.FXCollections;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GapChartsTest {

    @BeforeAll
    static void toolkit() throws Exception {
        Fx.start();
    }

    /** Un punto por segundo de 0 a 9 y de 100 a 109: noventa segundos sin medir entre medias. */
    private static XYChart.Series<Number, Number> withGap() {

        List<XYChart.Data<Number, Number>> data = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            data.add(new XYChart.Data<>(i, 40));
        }
        for (int i = 100; i < 110; i++) {
            data.add(new XYChart.Data<>(i, 60));
        }
        return new XYChart.Series<>("ping", FXCollections.observableArrayList(data));

    }

    private static long moves(Path path) {
        return path.getElements().stream().filter(element -> element instanceof MoveTo).count();
    }

    private static <C extends XYChart<Number, Number>> C laidOut(C chart, XYChart.Series<Number, Number> series) {

        chart.setAnimated(false);
        chart.getData().add(series);
        new Scene(chart, 600, 200);
        chart.applyCss();
        chart.layout();
        return chart;

    }

    @Test
    void lineChartStopsWhereNothingWasMeasured() throws Exception {

        long[] counts = Fx.call(() -> {
            XYChart.Series<Number, Number> series = withGap();
            GapLineChart chart = new GapLineChart(new NumberAxis(0, 110, 10), new NumberAxis(0, 100, 10));
            laidOut(chart, series);
            long joined = moves((Path) series.getNode());
            chart.setGap(5);
            chart.layout();
            return new long[]{joined, moves((Path) series.getNode())};
        });
        assertEquals(1, counts[0], "sin hueco fijado, una sola línea como en JavaFX");
        assertEquals(2, counts[1], "con el hueco, dos tramos");

    }

    @Test
    void areaChartClosesEachStretchOnItsOwn() throws Exception {

        long[] counts = Fx.call(() -> {
            XYChart.Series<Number, Number> series = withGap();
            GapAreaChart chart = laidOut(new GapAreaChart(new NumberAxis(0, 110, 10), new NumberAxis(0, 100, 10)),
                    series);
            chart.setGap(5);
            chart.layout();
            Group group = (Group) series.getNode();
            return new long[]{moves((Path) group.getChildren().get(0)), moves((Path) group.getChildren().get(1))};
        });
        assertEquals(2, counts[0], "relleno en dos tramos");
        assertEquals(2, counts[1], "línea en dos tramos");

    }

    @Test
    void closePointsStayJoined() {

        List<XYChart.Data<Number, Number>> data = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            data.add(new XYChart.Data<>(i * 3, 1));
        }
        assertEquals(1, Gaps.segments(data, 5).size());
        assertEquals(1, Gaps.segments(data, 0).size(), "con el hueco a cero no se parte nada");

    }

}
