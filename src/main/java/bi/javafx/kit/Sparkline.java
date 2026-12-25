package bi.javafx.kit;

import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;

import java.util.ArrayList;
import java.util.List;

/**
 * Un gráfico pequeño sin ejes, para una tarjeta, un panel o una barra: una o varias líneas a la misma escala, con
 * relleno o sin él, un límite a trazos y marcas de arriba abajo. Como {@link RangeChart}, no une lo que no se midió.
 * <p>
 * Los colores vienen de las clases {@code spark-*} de la hoja del kit y siguen el tema; donde no hay hoja (una imagen
 * para la barra de tareas) se ponen con {@link #setPaints}. No tiene tamaño propio: se le da el del hueco.
 */
public final class Sparkline extends Region {

    /** Una medida. Con {@code value} {@code NaN} se intentó y no se pudo: corta la línea. */
    public record Point(double at, double value) {
    }

    /** Una línea, de la medida más antigua a la más reciente; con {@code filled}, rellena hasta la base. */
    public record Series(List<Point> points, boolean filled) {

        public Series {
            points = List.copyOf(points);
        }

        /** Valores a la misma distancia (0, 1, 2…), acabados en {@code last}. */
        public static Series ofValues(double[] values, double last, boolean filled) {

            List<Point> points = new ArrayList<>(values.length);
            for (int i = 0; i < values.length; i++) {
                points.add(new Point(last - (values.length - 1 - i), values[i]));
            }
            return new Series(points, filled);

        }
    }

    private final Line baseline = new Line();
    private final Line limitLine = new Line();
    private final Path markPath = new Path();
    private final List<Path> areas = new ArrayList<>();
    private final List<Path> lines = new ArrayList<>();

    private List<Series> series = List.of();
    private List<Double> marks = List.of();
    private List<Color> paints = List.of();
    private double from;
    private double to = 1;
    private double floor = 1;
    private double headroom = 1.15;
    private double limit = Double.NaN;
    private double gap;
    private double fillOpacity = 0.18;
    private double lineWidth = 1.5;

    public Sparkline() {

        getStyleClass().add("sparkline");
        baseline.getStyleClass().add("spark-base");
        limitLine.getStyleClass().add("spark-limit");
        markPath.getStyleClass().add("spark-mark");
        rebuild();

    }

    /** Lo que abarca de izquierda a derecha, en las unidades de {@link Point#at()}. */
    public void setRange(double from, double to) {
        this.from = from;
        this.to = to;
        requestLayout();
    }

    public void setSeries(Series... series) {

        int before = this.series.size();
        this.series = List.of(series);
        if (this.series.size() != before) {
            rebuild();
        }
        requestLayout();

    }

    /** Dónde van las marcas de arriba abajo, p. ej. los fallos. */
    public void setMarks(List<Double> marks) {
        this.marks = List.copyOf(marks);
        requestLayout();
    }

    /** La escala llega al menos hasta aquí, para que una medida casi quieta no parezca un terremoto. */
    public void setFloor(double floor) {
        this.floor = floor;
        requestLayout();
    }

    /** Aire por encima del máximo: 1 lo pega arriba. */
    public void setHeadroom(double headroom) {
        this.headroom = Math.max(1, headroom);
        requestLayout();
    }

    /** Un límite a trazos, que siempre cabe en la escala; cero, negativo o {@code NaN} lo quitan. */
    public void setLimit(double limit) {
        this.limit = limit;
        requestLayout();
    }

    /** Dos medidas más separadas que esto no se unen; cero las une siempre. */
    public void setGap(double gap) {
        this.gap = gap;
        requestLayout();
    }

    public void setFillOpacity(double opacity) {
        fillOpacity = opacity;
        rebuild();
    }

    public void setLineWidth(double width) {
        lineWidth = width;
        rebuild();
    }

    public void setBaselineVisible(boolean visible) {
        baseline.setVisible(visible);
    }

    /** Un color por serie en lugar de los de la hoja de estilos; vacío vuelve a ellos. */
    public void setPaints(Color... colors) {

        List<Color> wanted = List.of(colors);
        if (!wanted.equals(paints)) {
            paints = wanted;
            rebuild();
        }

    }

    // ------------------------------------------------------------------ dibujo

    private void rebuild() {

        areas.clear();
        lines.clear();
        for (int i = 0; i < series.size(); i++) {
            Path area = new Path();
            area.setStroke(null);
            area.setOpacity(fillOpacity);
            Path line = new Path();
            line.setFill(null);
            line.setStrokeWidth(lineWidth);
            if (i < paints.size()) {
                area.setFill(paints.get(i));
                line.setStroke(paints.get(i));
            } else {
                area.getStyleClass().addAll("spark-area", "series" + i);
                line.getStyleClass().addAll("spark-line", "series" + i);
            }
            areas.add(area);
            lines.add(line);
        }
        getChildren().setAll(baseline, markPath, limitLine);
        for (int i = 0; i < series.size(); i++) {
            getChildren().addAll(areas.get(i), lines.get(i));
        }
        getChildren().forEach(child -> {
            child.setManaged(false);
            child.setMouseTransparent(true);
        });
        requestLayout();

    }

    /** Hasta dónde llega la escala con lo que hay. */
    double scale() {

        double top = floor;
        for (Series one : series) {
            for (Point point : one.points()) {
                if (point.value() * headroom > top) {
                    top = point.value() * headroom;
                }
            }
        }
        return limit > 0 ? Math.max(top, limit * headroom) : top;

    }

    /** Los tramos que se dibujan seguidos: los cortan los huecos y lo que no se pudo medir. */
    List<List<Point>> segments(Series one) {

        List<List<Point>> segments = new ArrayList<>();
        List<Point> current = null;
        Point last = null;
        for (Point point : one.points()) {
            boolean apart = last != null && gap > 0 && point.at() - last.at() > gap;
            last = point;
            if (Double.isNaN(point.value())) {
                current = null;
                continue;
            }
            if (current == null || apart) {
                current = new ArrayList<>();
                segments.add(current);
            }
            current.add(point);
        }
        return segments;

    }

    private double x(double at) {
        return to == from ? 0 : (at - from) / (to - from) * getWidth();
    }

    @Override
    protected void layoutChildren() {

        double width = getWidth();
        double height = getHeight();
        double top = scale();
        baseline.setStartY(height - 0.5);
        baseline.setEndY(height - 0.5);
        baseline.setEndX(width);

        limitLine.setVisible(limit > 0);
        if (limit > 0) {
            double y = Math.round(height - limit / top * (height - 2)) - 0.5;
            limitLine.setStartY(y);
            limitLine.setEndY(y);
            limitLine.setEndX(width);
        }

        markPath.getElements().clear();
        for (double mark : marks) {
            if (mark >= from && mark <= to) {
                markPath.getElements().addAll(new MoveTo(x(mark), 1), new LineTo(x(mark), Math.max(1, height - 1)));
            }
        }

        for (int i = 0; i < series.size(); i++) {
            Path area = areas.get(i);
            Path line = lines.get(i);
            area.getElements().clear();
            line.getElements().clear();
            for (List<Point> segment : segments(series.get(i))) {
                draw(segment, top, height, line, series.get(i).filled() ? area : null);
            }
        }

    }

    private void draw(List<Point> segment, double top, double height, Path line, Path area) {

        double first = x(segment.getFirst().at());
        // Una medida suelta entre dos huecos también se ve, como un trazo corto
        double last = segment.size() == 1 ? first + 1 : x(segment.getLast().at());
        if (area != null) {
            area.getElements().add(new MoveTo(first, height));
        }
        for (int i = 0; i < segment.size(); i++) {
            double x = x(segment.get(i).at());
            double y = height - 1 - segment.get(i).value() / top * (height - 2);
            line.getElements().add(i == 0 ? new MoveTo(x, y) : new LineTo(x, y));
            if (area != null) {
                area.getElements().add(new LineTo(x, y));
            }
            if (segment.size() == 1) {
                line.getElements().add(new LineTo(last, y));
                if (area != null) {
                    area.getElements().add(new LineTo(last, y));
                }
            }
        }
        if (area != null) {
            area.getElements().addAll(new LineTo(last, height), new ClosePath());
        }

    }

    /** Las líneas dibujadas, para las pruebas. */
    List<Path> linePaths() {
        return lines;
    }

}
