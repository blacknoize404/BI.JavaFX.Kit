package bi.javafx.kit;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleFunction;
import java.util.function.LongFunction;

/**
 * Una medida a lo largo del tiempo: una banda del mínimo al máximo de cada franja, con la media como línea encima y, si
 * se compara con otro período, la media de aquel a trazos.
 * <p>
 * Lo que no se midió queda en blanco: la línea se corta donde faltan franjas en vez de unir los dos extremos, que
 * pintaría valores que nadie midió. Una franja en la que se intentó medir y no se pudo (media {@code NaN}) también
 * corta la línea, y puede llevar una marca.
 * <p>
 * Los colores vienen de las clases {@code range-*} de la hoja del kit, así que sigue el tema por sí sola.
 */
public final class RangeChart extends Region {

    /** Faltan más franjas que estas entre dos puntos: hay un hueco. Una suelta puede ser solo un retraso. */
    private static final double GAP_STEPS = 2.5;
    private static final double TICKS_HEIGHT = 18;
    private static final int MAX_TICKS = 6;

    /**
     * Una franja medida.
     *
     * @param time    su centro, en milisegundos desde la época
     * @param low     el mínimo
     * @param average la media, o {@code NaN} si no se obtuvo ningún valor
     * @param high    el máximo
     * @param share   qué parte de la franja se señala, de 0 (nada) a 1 (toda): p. ej. los fallos sobre los intentos.
     *                Cuanto mayor, más intensa la marca
     * @param detail  una línea más para la lectura del cursor, o null
     */
    public record Point(long time, double low, double average, double high, double share, String detail) {

        public Point(long time, double low, double average, double high) {
            this(time, low, average, high, 0, null);
        }

        boolean marked() {
            return share > 0;
        }

        boolean hasValue() {
            return !Double.isNaN(average);
        }

    }

    /** Los puntos de un período, en orden, con lo que dura cada franja en milisegundos. */
    public record Series(long from, long to, long step, List<Point> points) {

        public Series {
            points = List.copyOf(points);
        }

        /** El tiempo del período del que hay medidas, en milisegundos. */
        public long covered() {
            return Math.min(points.size() * step, to - from);
        }

        /** El punto más cercano a ese momento, o null si cae en un hueco. */
        public Point at(double time) {

            Point best = null;
            for (Point point : points) {
                if (best == null || Math.abs(point.time() - time) < Math.abs(best.time() - time)) {
                    best = point;
                }
            }
            return best != null && Math.abs(best.time() - time) <= step * 1.5 ? best : null;

        }

        /** Los tramos seguidos con valor; entre uno y otro no hay nada que pintar. */
        public List<List<Point>> segments() {

            List<List<Point>> segments = new ArrayList<>();
            List<Point> current = new ArrayList<>();
            for (Point point : points) {
                boolean gap = !current.isEmpty() && point.time() - current.getLast().time() > step * GAP_STEPS;
                if ((gap || !point.hasValue()) && !current.isEmpty()) {
                    segments.add(current);
                    current = new ArrayList<>();
                }
                if (point.hasValue()) {
                    current.add(point);
                }
            }
            if (!current.isEmpty()) {
                segments.add(current);
            }
            return segments;

        }

    }

    /** Cómo se señalan los puntos marcados. */
    public enum Marks {
        /** Una franja de arriba abajo, del ancho de lo que duró. */
        BANDS,
        /** Un punto sobre la línea. */
        DOTS
    }

    private final Line axis = styled(new Line(), "range-axis");
    private final Group marks = new Group();
    private final Path band = styled(new Path(), "range-band");
    private final Path average = styled(new Path(), "range-average");
    private final Path before = styled(new Path(), "range-before");
    private final Line limit = styled(new Line(), "range-limit");
    private final Line cursor = styled(new Line(), "range-cursor");
    private final Circle cursorDot = styled(new Circle(3), "range-cursor-dot");
    private final Label maximum = styled(new Label(), "range-label");
    private final List<Label> ticks = new ArrayList<>();
    private final Label tipTime = styled(new Label(), "range-tip-time");
    private final Label tipValue = styled(new Label(), "range-tip-value");
    private final Label tipDetail = styled(new Label(), "range-tip-time");
    private final Label tipBefore = styled(new Label(), "range-tip-time");
    private final VBox tip = styled(new VBox(tipTime, tipValue, tipDetail, tipBefore), "range-tip");
    private final Group plot = new Group(marks, band, average, before, limit, axis, cursor, cursorDot);
    private final Rectangle clip = new Rectangle();

    private Series series;
    private Series compared;
    private Marks markStyle = Marks.BANDS;
    private Paint markPaint;
    private double fixedMaximum = Double.NaN;
    private double limitValue = Double.NaN;
    private DoubleFunction<String> valueFormat = value -> String.format(Locale.ROOT, "%.0f", value);
    private LongFunction<String> timeFormat = time -> "";
    private String endLabel;
    private String beforeCaption = "";
    /** El punto bajo el cursor, por si los datos cambian con el ratón quieto. */
    private double hoverX = Double.NaN;

    private final DoubleProperty top = new SimpleDoubleProperty();

    public RangeChart() {

        getStyleClass().add("range-chart");
        setMinSize(0, 60);
        setPrefSize(300, 128);
        marks.getStyleClass().add("range-marks");
        plot.setClip(clip);
        tip.setMouseTransparent(true);
        for (int i = 0; i <= MAX_TICKS; i++) {
            ticks.add(styled(new Label(), "range-label"));
        }
        getChildren().add(plot);
        getChildren().addAll(ticks);
        getChildren().addAll(maximum, tip);
        getChildren().forEach(node -> node.setManaged(false));
        hideCursor();
        setOnMouseMoved(this::moveCursor);
        setOnMouseExited(event -> {
            hoverX = Double.NaN;
            hideCursor();
        });

    }

    private static <T extends javafx.scene.Node> T styled(T node, String styleClass) {
        node.getStyleClass().add(styleClass);
        return node;
    }

    // ------------------------------------------------------------------ lo que se pinta

    /** Los datos del período y los de otro con el que se compara (o null), que se dibuja sobre las horas de este. */
    public void setData(Series series, Series compared) {
        this.series = series;
        this.compared = compared;
        requestLayout();
    }

    /** Cómo se escriben los valores y las horas; {@code endLabel} sustituye a la última hora («ahora»), o null. */
    public void setFormats(DoubleFunction<String> value, LongFunction<String> time, String endLabel) {
        this.valueFormat = value;
        this.timeFormat = time;
        this.endLabel = endLabel;
        requestLayout();
    }

    /** Lo que precede a la media del otro período en la lectura del cursor («Antes»). */
    public void setComparedCaption(String caption) {
        beforeCaption = caption;
    }

    /** Un máximo fijo para el eje (100 en un porcentaje); {@code NaN}, el de los datos con un poco de aire. */
    public void setMaximum(double value) {
        fixedMaximum = value;
        requestLayout();
    }

    /** Una línea horizontal de aviso; {@code NaN}, ninguna. Solo se ve si cabe: no aplasta los datos por ella. */
    public void setLimit(double value) {
        limitValue = value;
        requestLayout();
    }

    /** Cómo y de qué color se señalan los puntos marcados; con color null, el de la hoja de estilos. */
    public void setMarks(Marks style, Paint paint) {
        markStyle = style;
        markPaint = paint;
        requestLayout();
    }

    // ------------------------------------------------------------------ dibujo

    private double plotHeight() {
        return Math.max(1, getHeight() - TICKS_HEIGHT);
    }

    private double x(double time) {
        return (time - series.from()) / (double) Math.max(1, series.to() - series.from()) * getWidth();
    }

    private double y(double value) {
        double height = plotHeight() - 1;
        return height - Math.clamp(value / top.get(), 0, 1) * (height - 1);
    }

    @Override
    protected void layoutChildren() {

        double width = getWidth();
        double height = plotHeight();
        clip.setWidth(width);
        clip.setHeight(height);
        axis.setStartX(0);
        axis.setEndX(width);
        axis.setStartY(height - 0.5);
        axis.setEndY(height - 0.5);

        band.getElements().clear();
        average.getElements().clear();
        before.getElements().clear();
        marks.getChildren().clear();
        maximum.setVisible(series != null && series.points().stream().anyMatch(Point::hasValue));
        limit.setVisible(false);
        if (series == null || width <= 0) {
            ticks.forEach(tick -> tick.setVisible(false));
            hideCursor();
            return;
        }

        top.set(scale());
        drawMarks(height);
        for (List<Point> segment : series.segments()) {
            draw(segment, series.step());
        }
        if (compared != null) {
            // El otro período se dibuja sobre las horas de este
            long shift = series.to() - compared.to();
            for (List<Point> segment : compared.segments()) {
                trace(before, segment, compared.step(), shift);
            }
        }
        if (!Double.isNaN(limitValue) && limitValue > 0 && limitValue <= top.get()) {
            limit.setVisible(true);
            limit.setStartX(0);
            limit.setEndX(width);
            limit.setStartY(y(limitValue));
            limit.setEndY(y(limitValue));
        }

        maximum.setText(valueFormat.apply(top.get()));
        maximum.applyCss();
        maximum.autosize();
        maximum.relocate(2, 0);
        layoutTicks(width, height);
        if (Double.isNaN(hoverX)) {
            hideCursor();
        } else {
            showCursor(hoverX);
        }

    }

    private double scale() {

        if (!Double.isNaN(fixedMaximum)) {
            return fixedMaximum;
        }
        double high = series.points().stream().filter(Point::hasValue).mapToDouble(Point::high).max().orElse(0);
        if (compared != null) {
            high = Math.max(high, compared.points().stream().filter(Point::hasValue).mapToDouble(Point::average).max().orElse(0));
        }
        return high <= 0 ? 1 : high * 1.1;

    }

    private void draw(List<Point> segment, long step) {

        List<Point> points = widened(segment, step);
        for (int i = 0; i < points.size(); i++) {
            Point point = points.get(i);
            band.getElements().add(i == 0 ? new MoveTo(x(point.time()), y(point.high())) : new LineTo(x(point.time()), y(point.high())));
        }
        for (Point point : points.reversed()) {
            band.getElements().add(new LineTo(x(point.time()), y(point.low())));
        }
        band.getElements().add(new ClosePath());
        trace(average, segment, step, 0);

    }

    private void trace(Path path, List<Point> segment, long step, long shift) {

        boolean first = true;
        for (Point point : widened(segment, step)) {
            double px = x(point.time() + shift);
            double py = y(point.average());
            path.getElements().add(first ? new MoveTo(px, py) : new LineTo(px, py));
            first = false;
        }

    }

    /** Un punto suelto, entre dos huecos, ocupa el ancho de su franja para que se vea. */
    private static List<Point> widened(List<Point> segment, long step) {

        if (segment.size() > 1) {
            return segment;
        }
        Point only = segment.getFirst();
        return List.of(moved(only, -step / 2), moved(only, step / 2));

    }

    private static Point moved(Point point, long by) {
        return new Point(point.time() + by, point.low(), point.average(), point.high(), point.share(), point.detail());
    }

    /**
     * La intensidad de una marca, de 0 a 1, según la parte señalada. Crece deprisa al principio: un fallo entre cientos
     * tiene que verse, tenue, y aún queda margen para distinguir un rato malo de una caída entera.
     */
    public static double markStrength(double share) {
        return share <= 0 ? 0 : 0.2 + 0.8 * Math.pow(Math.min(1, share), 0.7);
    }

    private void drawMarks(double height) {

        Rectangle last = null;
        for (Point point : series.points()) {
            if (!point.marked()) {
                continue;
            }
            double strength = Math.round(markStrength(point.share()) * 20) / 20.0;
            if (markStyle == Marks.DOTS) {
                Circle dot = styled(new Circle(x(point.time()), point.hasValue() ? y(point.high()) : height - 5, 3.5), "range-mark");
                // Un punto es pequeño: por debajo de esto no se vería
                paint(dot, Math.max(0.5, strength));
                marks.getChildren().add(dot);
                continue;
            }
            // En píxeles enteros: dos franjas seguidas comparten borde, sin una raya entre medias
            double start = Math.round(x(point.time() - series.step() / 2.0));
            double end = Math.max(start + 2, Math.round(x(point.time() + series.step() / 2.0)));
            if (last != null && start <= last.getX() + last.getWidth() && last.getUserData().equals(strength)) {
                last.setWidth(end - last.getX());
                continue;
            }
            if (last != null) {
                start = Math.max(start, last.getX() + last.getWidth());
            }
            last = styled(new Rectangle(start, 0, Math.max(1, end - start), height), "range-mark");
            last.setUserData(strength);
            paint(last, strength);
            marks.getChildren().add(last);
        }

    }

    /** El color elegido (o el de la hoja), con la intensidad encima de la transparencia que ya tenga. */
    private void paint(javafx.scene.shape.Shape mark, double strength) {
        if (markPaint != null) {
            // En línea: manda sobre la hoja de estilos, que trae el color por defecto
            mark.getStyleClass().remove("range-mark");
            mark.setFill(markPaint);
        }
        mark.setOpacity(strength);
    }

    /** La primera hora a la izquierda, la última (o «ahora») a la derecha y, si hay sitio, unas cuantas entre medias. */
    private void layoutTicks(double width, double height) {

        int parts = (int) Math.clamp(width / 150, 1, MAX_TICKS);
        for (int i = 0; i < ticks.size(); i++) {
            Label tick = ticks.get(i);
            tick.setVisible(i <= parts);
            if (i > parts) {
                continue;
            }
            long time = series.from() + (series.to() - series.from()) * i / parts;
            tick.setText(i == parts && endLabel != null ? endLabel : timeFormat.apply(time));
            tick.applyCss();
            tick.autosize();
            double at = width * i / parts;
            double left = i == 0 ? 0 : i == parts ? width - tick.getWidth() : at - tick.getWidth() / 2;
            tick.relocate(left, height + 4);
        }

    }

    // ------------------------------------------------------------------ cursor

    private void moveCursor(MouseEvent event) {
        hoverX = event.getX();
        showCursor(hoverX);
    }

    private void hideCursor() {
        cursor.setVisible(false);
        cursorDot.setVisible(false);
        tip.setVisible(false);
    }

    /** El cursor salta al dato más cercano; sobre un hueco no hay nada que leer. */
    private void showCursor(double mouseX) {

        if (series == null || getWidth() <= 0) {
            hideCursor();
            return;
        }
        double time = series.from() + mouseX / getWidth() * (series.to() - series.from());
        Point point = series.at(time);
        if (point == null) {
            hideCursor();
            return;
        }
        double px = x(point.time());
        cursor.setStartX(px);
        cursor.setEndX(px);
        cursor.setStartY(0);
        cursor.setEndY(plotHeight());
        cursor.setVisible(true);
        cursorDot.setVisible(point.hasValue());
        if (point.hasValue()) {
            cursorDot.setCenterX(px);
            cursorDot.setCenterY(y(point.average()));
        }

        tipTime.setText(timeFormat.apply(point.time()));
        text(tipValue, !point.hasValue() ? null : point.low() == point.high() ? valueFormat.apply(point.average())
                : valueFormat.apply(point.low()) + "  ·  " + valueFormat.apply(point.average()) + "  ·  " + valueFormat.apply(point.high()));
        text(tipDetail, point.detail());
        Point was = compared == null ? null : compared.at(point.time() - (series.to() - compared.to()));
        text(tipBefore, was == null || !was.hasValue() ? null
                : beforeCaption + " (" + timeFormat.apply(was.time()) + "): " + valueFormat.apply(was.average()));
        tip.applyCss();
        tip.autosize();
        double left = px + 10 + tip.getWidth() > getWidth() ? px - 10 - tip.getWidth() : px + 10;
        tip.relocate(Math.max(0, left), 4);
        tip.setVisible(true);

    }

    private static void text(Label label, String text) {
        label.setText(text == null ? "" : text);
        label.setVisible(text != null);
        label.setManaged(text != null);
    }

    /** Lo que muestra el cursor, para las pruebas y los lectores de pantalla; vacío si no señala nada. */
    public String cursorText() {
        return tip.isVisible() ? String.join("\n", tip.getChildren().stream().filter(javafx.scene.Node::isVisible)
                .map(node -> ((Label) node).getText()).toList()) : "";
    }

    /** Coloca el cursor en esa posición horizontal, como si pasara el ratón. */
    void hover(double x) {
        hoverX = x;
        showCursor(x);
    }

    /** Los trazos de la línea de la media: uno por tramo sin huecos. */
    long averageStrokes() {
        return average.getElements().stream().filter(MoveTo.class::isInstance).count();
    }

    List<Rectangle> markBands() {
        return marks.getChildren().stream().filter(Rectangle.class::isInstance).map(Rectangle.class::cast).toList();
    }

    int markCount() {
        return marks.getChildren().size();
    }

}
