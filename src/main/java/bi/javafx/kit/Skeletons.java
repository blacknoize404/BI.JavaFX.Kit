package bi.javafx.kit;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Piezas para la silueta de lo que aún no está: se colocan como el contenido de verdad, para que cada cosa tenga su
 * sitio desde el primer momento y nada salte al llegar. {@link Motion#pulse} las hace latir.
 */
public final class Skeletons {

    private Skeletons() {
    }

    /** Una tarjeta de ese alto y todo el ancho. */
    public static Region block(double height) {

        Region block = new Region();
        block.getStyleClass().addAll("skeleton", "skeleton-card");
        block.setMinHeight(height);
        block.setPrefSize(100, height);
        block.setMaxHeight(height);
        block.setMaxWidth(Double.MAX_VALUE);
        return block;

    }

    /** Una tarjeta que ocupa el alto que quede en su columna. */
    public static Region filling() {

        Region block = block(120);
        block.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(block, Priority.ALWAYS);
        return block;

    }

    /** Un texto de ese ancho. */
    public static Region bar(double width) {

        Region bar = new Region();
        bar.getStyleClass().add("skeleton");
        bar.setMinSize(0, 12);
        bar.setPrefSize(width, 12);
        bar.setMaxHeight(12);
        return bar;

    }

    /** Una línea de texto que ocupa esa parte (de 0 a 1) del ancho de su columna. */
    public static Node line(double part) {

        Region text = bar(100);
        HBox line = new HBox(text, new Region());
        text.prefWidthProperty().bind(line.widthProperty().multiply(part));
        return line;

    }

    /** Dos tarjetas a partes iguales. */
    public static HBox pair(double height) {

        Region left = block(height);
        Region right = block(height);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        return new HBox(12, left, right);

    }

    /** Filas de una tabla que todavía no tiene datos; ya laten. */
    public static Node rows(int count) {

        VBox rows = new VBox(14);
        rows.setPadding(new Insets(14, 12, 14, 12));
        rows.setAlignment(Pos.TOP_LEFT);
        for (int i = 0; i < count; i++) {
            HBox row = new HBox(18, bar(20), bar(110 + i * 37 % 70), bar(50), growing(), growing(), bar(70));
            rows.getChildren().add(row);
        }
        rows.setMinSize(0, 0);
        Motion.pulse(rows);
        return rows;

    }

    private static Region growing() {

        Region bar = bar(60);
        bar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bar, Priority.ALWAYS);
        return bar;

    }

}
