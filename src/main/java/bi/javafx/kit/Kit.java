package bi.javafx.kit;

import javafx.scene.Scene;
import javafx.scene.text.Font;

import java.util.List;
import java.util.Objects;

/**
 * Las hojas del kit y su puesta en marcha. {@link #STYLESHEET} trae las reglas y usa los colores por nombre
 * ({@code -surface-1}, {@code -text-0}, {@code -accent-fill}…), que define una paleta: la del kit
 * ({@link #DARK_PALETTE}, {@link #LIGHT_PALETTE}) o una propia con los mismos nombres. Cambiar de tema es cambiar de
 * paleta en la escena; las reglas no se tocan.
 */
public final class Kit {

    public static final String STYLESHEET = resource("kit.css");
    public static final String DARK_PALETTE = resource("palette-dark.css");
    public static final String LIGHT_PALETTE = resource("palette-light.css");

    private static boolean installed;

    private Kit() {
    }

    /**
     * Carga la letra del kit (DM Sans) y empieza a seguir la preferencia de movimiento del sistema. Una vez, desde el
     * hilo de JavaFX y antes de crear ventanas; repetirlo no hace nada.
     */
    public static void install() {

        if (installed) {
            return;
        }
        installed = true;
        for (String weight : List.of("Regular", "Medium", "SemiBold", "Black")) {
            Font.loadFont(resource("fonts/DMSans-" + weight + ".ttf"), 12);
        }
        Motion.follow();

    }

    /** Viste una escena con el kit y una de sus paletas, y quita la otra; para quien no tenga paletas propias. */
    public static void style(Scene scene, boolean dark) {

        List<String> sheets = new java.util.ArrayList<>(scene.getStylesheets());
        sheets.removeAll(List.of(STYLESHEET, DARK_PALETTE, LIGHT_PALETTE));
        sheets.add(0, dark ? DARK_PALETTE : LIGHT_PALETTE);
        sheets.add(1, STYLESHEET);
        // Un solo cambio: entre quitar una paleta y poner la otra no hay un instante sin colores que resolver
        scene.getStylesheets().setAll(sheets);

    }

    private static String resource(String name) {
        return Objects.requireNonNull(Kit.class.getResource(name), name).toExternalForm();
    }

}
