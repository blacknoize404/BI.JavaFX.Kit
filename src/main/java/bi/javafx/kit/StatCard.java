package bi.javafx.kit;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;

/**
 * La tarjeta de una medida: su nombre, el mínimo, la media y el máximo del período y su {@link RangeChart}. Con otro
 * período para comparar, una línea dice cuánto valía antes la media y cuánto ha cambiado.
 */
public final class StatCard extends VBox {

    private final Label title = new Label();
    private final Label minimum = value();
    private final Label average = value();
    private final Label maximum = value();
    private final Label before = new Label();
    private final Label change = new Label();
    private final HBox beforeRow;
    private final RangeChart chart = new RangeChart();

    /** Los rótulos de los tres números, en el idioma de la aplicación. */
    public StatCard(String name, String minimumCaption, String averageCaption, String maximumCaption) {

        super(8);
        getStyleClass().addAll("card", "stat-card");
        title.setText(name);
        title.getStyleClass().add("stat-title");
        title.setMinWidth(0);
        average.getStyleClass().add("average");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox head = new HBox(16, title, spacer, number(minimumCaption, minimum), number(averageCaption, average),
                number(maximumCaption, maximum));
        head.setAlignment(Pos.TOP_LEFT);

        Line key = new Line(0, 0, 16, 0);
        key.getStyleClass().add("range-before");
        before.getStyleClass().add("stat-before");
        change.getStyleClass().add("stat-change");
        beforeRow = new HBox(6, key, before, change);
        beforeRow.setAlignment(Pos.CENTER_LEFT);
        setBefore(null, null);

        VBox.setVgrow(chart, Priority.ALWAYS);
        getChildren().addAll(head, beforeRow, chart);
        setNumbers(null, null, null);

    }

    private static Label value() {
        Label label = new Label();
        label.getStyleClass().add("stat-value");
        label.setMinWidth(Region.USE_PREF_SIZE);
        return label;
    }

    private static VBox number(String caption, Label value) {

        Label label = new Label(caption);
        label.getStyleClass().add("stat-caption");
        label.setMinWidth(Region.USE_PREF_SIZE);
        VBox box = new VBox(label, value);
        box.setAlignment(Pos.TOP_RIGHT);
        return box;

    }

    public RangeChart chart() {
        return chart;
    }

    public void setTitle(String text) {
        title.setText(text);
    }

    /** Los tres números ya escritos; con null, una raya. */
    public void setNumbers(String low, String mean, String high) {
        minimum.setText(low == null ? "—" : low);
        average.setText(mean == null ? "—" : mean);
        maximum.setText(high == null ? "—" : high);
    }

    /** La media de antes («Antes, de media 61 ms») y su cambio («+12 %»); con null se oculta la línea. */
    public void setBefore(String text, String difference) {

        before.setText(text == null ? "" : text);
        change.setText(difference == null ? "" : difference);
        beforeRow.setVisible(text != null);
        beforeRow.setManaged(text != null);

    }

}
