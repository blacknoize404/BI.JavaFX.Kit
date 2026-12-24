package bi.javafx.kit;

import javafx.beans.NamedArg;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.Group;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.Axis;
import javafx.scene.shape.Path;

import java.util.List;

/**
 * Un {@link AreaChart} que corta la línea y el relleno donde faltan datos: si dos puntos seguidos de una serie están
 * más separados que {@link #gapProperty() el hueco} (en unidades del eje X), entre ellos no se pinta nada y cada tramo
 * se cierra contra la base por su cuenta. Con el hueco a cero se comporta como un {@code AreaChart} normal. Se usa
 * igual, también desde FXML.
 */
public class GapAreaChart extends AreaChart<Number, Number> {

    private final DoubleProperty gap = new SimpleDoubleProperty(this, "gap", 0);

    public GapAreaChart(@NamedArg("xAxis") Axis<Number> xAxis, @NamedArg("yAxis") Axis<Number> yAxis) {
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
            // AreaChart guarda cada serie como un grupo con el relleno y la línea, en ese orden
            if (!(series.getNode() instanceof Group group) || group.getChildren().size() < 2
                    || !(group.getChildren().get(0) instanceof Path fill)
                    || !(group.getChildren().get(1) instanceof Path line)) {
                continue;
            }
            List<List<Data<Number, Number>>> segments = Gaps.segments(series.getData(), gap.get());
            if (segments.size() > 1) {
                Gaps.replace(fill, Gaps.fill(segments, getXAxis(), getYAxis()));
                Gaps.replace(line, Gaps.line(segments, getXAxis(), getYAxis()));
            }
        }

    }

}
