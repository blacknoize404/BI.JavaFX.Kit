package bi.javafx.kit;

import javafx.scene.chart.Axis;
import javafx.scene.chart.ValueAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.PathElement;

import java.util.ArrayList;
import java.util.List;

/**
 * Corta las líneas de las gráficas de JavaFX donde faltan datos. {@link GapLineChart} y {@link GapAreaChart} dejan que
 * JavaFX las dibuje como siempre y, si en una serie dos puntos seguidos están más separados que el hueco fijado,
 * rehacen su trazo en tramos: lo que nadie midió queda en blanco en vez de unirse con una recta.
 */
final class Gaps {

    private Gaps() {
    }

    /**
     * Los tramos de una serie: se parte cada vez que el salto entre dos puntos seguidos supera {@code gap}. Con
     * {@code gap} cero o negativo no se parte nada. Los puntos tienen que venir ordenados por X.
     */
    static <Y> List<List<XYChart.Data<Number, Y>>> segments(List<XYChart.Data<Number, Y>> data, double gap) {

        List<List<XYChart.Data<Number, Y>>> segments = new ArrayList<>();
        List<XYChart.Data<Number, Y>> current = new ArrayList<>();
        double previous = Double.NaN;
        for (XYChart.Data<Number, Y> point : data) {
            Number xValue = point.getXValue();
            if (xValue == null) {
                continue;
            }
            double x = xValue.doubleValue();
            if (gap > 0 && !current.isEmpty() && x - previous > gap) {
                segments.add(current);
                current = new ArrayList<>();
            }
            current.add(point);
            previous = x;
        }
        if (!current.isEmpty()) {
            segments.add(current);
        }
        return segments;

    }

    /** El trazo de la línea, un tramo tras otro, con las posiciones que da cada eje. */
    static List<PathElement> line(List<List<XYChart.Data<Number, Number>>> segments,
                                  Axis<Number> xAxis, Axis<Number> yAxis) {

        List<PathElement> elements = new ArrayList<>();
        for (List<XYChart.Data<Number, Number>> segment : segments) {
            boolean first = true;
            for (XYChart.Data<Number, Number> point : segment) {
                double x = xAxis.getDisplayPosition(point.getXValue());
                double y = yAxis.getDisplayPosition(point.getYValue());
                elements.add(first ? new MoveTo(x, y) : new LineTo(x, y));
                first = false;
            }
        }
        return elements;

    }

    /** El relleno bajo la línea: cada tramo se cierra contra la base por sus dos extremos. */
    static List<PathElement> fill(List<List<XYChart.Data<Number, Number>>> segments,
                                  Axis<Number> xAxis, Axis<Number> yAxis) {

        double base = base(yAxis);
        List<PathElement> elements = new ArrayList<>();
        for (List<XYChart.Data<Number, Number>> segment : segments) {
            double firstX = xAxis.getDisplayPosition(segment.getFirst().getXValue());
            double lastX = xAxis.getDisplayPosition(segment.getLast().getXValue());
            elements.add(new MoveTo(firstX, base));
            for (XYChart.Data<Number, Number> point : segment) {
                elements.add(new LineTo(xAxis.getDisplayPosition(point.getXValue()),
                        yAxis.getDisplayPosition(point.getYValue())));
            }
            elements.add(new LineTo(lastX, base));
            elements.add(new ClosePath());
        }
        return elements;

    }

    /** La altura del cero, o la del borde inferior si el cero no está en el eje. */
    private static double base(Axis<Number> yAxis) {

        double zero = yAxis.getZeroPosition();
        if (!Double.isNaN(zero)) {
            return zero;
        }
        if (yAxis instanceof ValueAxis<Number> values) {
            return values.getDisplayPosition(values.getLowerBound());
        }
        return yAxis.getHeight();

    }

    /** Sustituye el trazo que dibujó JavaFX por el partido en tramos. */
    static void replace(Path path, List<PathElement> elements) {
        path.getElements().setAll(elements);
    }

}
