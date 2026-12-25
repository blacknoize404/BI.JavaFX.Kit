package bi.javafx.kit;

import javafx.beans.NamedArg;
import javafx.beans.property.BooleanProperty;
import javafx.scene.Node;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.StackedBarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleFunction;

/**
 * Barras con varias partes apiladas (bajada y subida, por ejemplo): verticales para algo que pasa en el tiempo o, con
 * {@code horizontal}, un ranking con la primera arriba. Una barra sin valores deja su hueco vacío en vez de juntar las
 * de los lados. Se usa también desde FXML: {@code <StackedBars horizontal="true" />}.
 * <p>
 * Los colores de las partes vienen de {@code .stacked-bars} en la hoja del kit y siguen el tema.
 */
public final class StackedBars extends Region {

    /**
     * Una barra.
     *
     * @param label  su nombre en el eje; si se repite recortado, sale entero
     * @param values lo que mide cada parte, en el orden de {@link #setParts}; vacío, sin datos
     * @param detail lo que dice al pasar el ratón, o null
     */
    public record Bar(String label, List<? extends Number> values, String detail) {

        public Bar {
            values = List.copyOf(values);
        }
    }

    private static final Duration TIP_DELAY = Duration.millis(150);

    private final boolean horizontal;
    private final CategoryAxis names = new CategoryAxis();
    private final NumberAxis amounts = new NumberAxis();
    private final StackedBarChart<Object, Object> chart;
    private List<String> parts = List.of();
    private List<Bar> bars = List.of();
    private int longestLabel = Integer.MAX_VALUE;

    public StackedBars() {
        this(false);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public StackedBars(@NamedArg(value = "horizontal", defaultValue = "false") boolean horizontal) {

        this.horizontal = horizontal;
        getStyleClass().add("stacked-bars");
        getStyleClass().add(horizontal ? "ranking" : "timeline");
        names.setAnimated(false);
        // Las categorías se fijan a mano: con el eje automático, al cambiar los datos quedaban mezcladas viejas y nuevas
        names.setAutoRanging(false);
        amounts.setAnimated(false);
        amounts.setMinorTickVisible(false);
        // Los tipos de los ejes dependen de la orientación; aquí dentro siempre van con los suyos
        chart = horizontal ? new StackedBarChart(amounts, names) : new StackedBarChart(names, amounts);
        chart.setAnimated(false);
        chart.setCategoryGap(horizontal ? 3 : 4);
        chart.setLegendVisible(!horizontal);
        getChildren().add(chart);

    }

    public boolean isHorizontal() {
        return horizontal;
    }

    public BooleanProperty legendVisibleProperty() {
        return chart.legendVisibleProperty();
    }

    public boolean isLegendVisible() {
        return chart.isLegendVisible();
    }

    public void setLegendVisible(boolean visible) {
        chart.setLegendVisible(visible);
    }

    /** Cómo se escribe una cantidad en el eje. */
    public void setFormat(DoubleFunction<String> format) {

        amounts.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                return format.apply(value.doubleValue());
            }

            @Override
            public Number fromString(String text) {
                return 0;
            }
        });

    }

    /** Los nombres más largos se recortan con «…», para que el eje no se coma el gráfico. */
    public void setLongestLabel(int characters) {
        longestLabel = Math.max(2, characters);
        rebuild();
    }

    /** Los nombres de las partes, de la base hacia fuera; salen en la leyenda. */
    public void setParts(String... names) {
        parts = List.of(names);
        rebuild();
    }

    /** Las barras: de izquierda a derecha o, en horizontal, de arriba abajo. */
    public void setBars(List<Bar> bars) {
        this.bars = List.copyOf(bars);
        rebuild();
    }

    private void rebuild() {

        List<String> labels = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (Bar bar : bars) {
            String label = shorten(bar.label());
            if (!used.add(label)) {
                // Dos nombres largos que se recortan igual: el completo, que no se repite
                label = bar.label();
                used.add(label);
            }
            labels.add(label);
        }

        List<XYChart.Series<Object, Object>> all = new ArrayList<>();
        for (int part = 0; part < parts.size(); part++) {
            XYChart.Series<Object, Object> series = new XYChart.Series<>();
            series.setName(parts.get(part));
            for (int i = 0; i < bars.size(); i++) {
                Bar bar = bars.get(i);
                if (part < bar.values().size()) {
                    Object value = bar.values().get(part);
                    XYChart.Data<Object, Object> data = horizontal
                            ? new XYChart.Data<>(value, labels.get(i)) : new XYChart.Data<>(labels.get(i), value);
                    explain(data, bar.detail());
                    series.getData().add(data);
                }
            }
            all.add(series);
        }
        chart.getData().clear();
        // El eje vertical pinta la primera abajo
        names.getCategories().setAll(horizontal ? labels.reversed() : labels);
        chart.getData().setAll(all);

    }

    private String shorten(String name) {
        return name.length() <= longestLabel ? name : name.substring(0, longestLabel - 1) + "…";
    }

    /** Pone el aviso a la barra en cuanto exista su nodo. */
    private static void explain(XYChart.Data<Object, Object> data, String detail) {

        if (detail == null) {
            return;
        }
        data.nodeProperty().addListener((o, was, node) -> {
            if (node != null) {
                Tooltip tooltip = new Tooltip(detail);
                tooltip.setShowDelay(TIP_DELAY);
                Tooltip.install(node, tooltip);
            }
        });

    }

    /** Los nombres del eje, para las pruebas: de izquierda a derecha o de abajo arriba. */
    List<String> labels() {
        return names.getCategories();
    }

    Node chart() {
        return chart;
    }

    // ------------------------------------------------------------------ tamaño: el del gráfico

    @Override
    protected void layoutChildren() {
        chart.resizeRelocate(snappedLeftInset(), snappedTopInset(),
                getWidth() - snappedLeftInset() - snappedRightInset(),
                getHeight() - snappedTopInset() - snappedBottomInset());
    }

    @Override
    protected double computeMinWidth(double height) {
        return chart.minWidth(height);
    }

    @Override
    protected double computeMinHeight(double width) {
        return chart.minHeight(width);
    }

    @Override
    protected double computePrefWidth(double height) {
        return chart.prefWidth(height);
    }

    @Override
    protected double computePrefHeight(double width) {
        return chart.prefHeight(width);
    }

}
