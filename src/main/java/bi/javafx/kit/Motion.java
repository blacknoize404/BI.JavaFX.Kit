package bi.javafx.kit;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.value.WritableValue;
import javafx.scene.Node;
import javafx.util.Duration;

/**
 * Animaciones cortas, y ninguna si el sistema pide reducir el movimiento (en Windows,
 * «Efectos de animación» desactivado).
 */
public final class Motion {

    private static final Duration ENTER = Duration.millis(170);
    private static final Duration RESIZE = Duration.millis(160);
    private static final Duration PULSE = Duration.millis(850);
    private static final String RUNNING = Motion.class.getName();

    /** Se sigue en el hilo de la interfaz: el sistema solo deja preguntarlo ahí, y las siluetas se montan en otro. */
    private static volatile boolean reduced;

    private Motion() {
    }

    /** Lee la preferencia del sistema y la sigue; una vez, desde el hilo de la interfaz. */
    static void follow() {

        reduced = Platform.getPreferences().isReducedMotion();
        Platform.getPreferences().reducedMotionProperty().addListener((observable, was, now) -> reduced = now);

    }

    public static boolean isReduced() {
        return reduced;
    }

    /** El contenido nuevo entra con un fundido y sube unos píxeles. */
    public static void enter(Node node) {

        // Una entrada a medias (cambios seguidos de sección) no deja el nodo translúcido ni desplazado
        if (node.getProperties().remove(RUNNING) instanceof Animation previous) {
            previous.stop();
        }
        node.setOpacity(1);
        node.setTranslateY(0);
        if (isReduced()) {
            return;
        }
        node.setOpacity(0);
        node.setTranslateY(8);
        FadeTransition fade = new FadeTransition(ENTER, node);
        fade.setToValue(1);
        TranslateTransition rise = new TranslateTransition(ENTER, node);
        rise.setToY(0);
        rise.setInterpolator(Interpolator.EASE_OUT);
        ParallelTransition both = new ParallelTransition(fade, rise);
        both.setOnFinished(event -> node.getProperties().remove(RUNNING));
        node.getProperties().put(RUNNING, both);
        both.play();

    }

    /** Lleva un valor (un ancho) a su destino y avisa al llegar; sin animaciones, de golpe. */
    public static Animation slide(WritableValue<Number> value, double target, Runnable done) {

        Timeline timeline = new Timeline(new KeyFrame(RESIZE, new KeyValue(value, target, Interpolator.EASE_OUT)));
        timeline.setOnFinished(event -> done.run());
        if (isReduced()) {
            value.setValue(target);
            done.run();
        } else {
            timeline.play();
        }
        return timeline;

    }

    /** Late mientras el nodo está en la ventana; al quitarlo, para. */
    public static void pulse(Node node) {

        Timeline pulse = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(node.opacityProperty(), 1)),
                new KeyFrame(PULSE, new KeyValue(node.opacityProperty(), 0.45, Interpolator.EASE_BOTH)));
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        node.sceneProperty().addListener((observable, was, scene) -> {
            if (scene != null && !isReduced()) {
                pulse.playFromStart();
            } else {
                pulse.stop();
            }
        });

    }

}
