package bi.javafx.kit;

import javafx.beans.NamedArg;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.chart.Axis;
import javafx.scene.chart.LineChart;
import javafx.scene.shape.Path;

import java.util.List;

/**
 * Un {@link LineChart} que corta la línea donde faltan datos: si dos puntos seguidos de una serie están más separados
 * que {@link #gapProperty() el hueco} (en unidades del eje X), entre ellos no se pinta nada. Con el hueco a cero se
 * comporta como un {@code LineChart} normal. Se usa igual, también desde FXML.
 */
public class GapLineChart extends LineChart<Number, Number> {

    private final DoubleProperty gap = new SimpleDoubleProperty(this, "gap", 0);

    public GapLineChart(@NamedArg("xAxis") Axis<Number> xAxis, @NamedArg("yAxis") Axis<Number> yAxis) {
        super(xAxis, yAxis);
        gap.addListener((observable, before, after) -> requestChartLayout());
    }

    /** La separación mínima entre dos puntos, en unidades del eje X, que se considera un hueco; cero, nunca. */
    public final DoubleProperty gapProperty() {
        return gap;
    }

    public final double getGap() {
        return gap.get();
    }

    public final void setGap(double value) {
        gap.set(value);
    }

    @Override
    protected void layoutPlotChildren() {

        super.layoutPlotChildren();
        if (gap.get() <= 0) {
            return;
        }
        for (Series<Number, Number> series : getData()) {
            if (!(series.getNode() instanceof Path line)) {
                continue;
            }
            List<List<Data<Number, Number>>> segments = Gaps.segments(series.getData(), gap.get());
            if (segments.size() > 1) {
                Gaps.replace(line, Gaps.line(segments, getXAxis(), getYAxis()));
            }
        }

    }

}
