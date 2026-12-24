package bi.javafx.kit;

import javafx.animation.AnimationTimer;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Control;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Pone una vista grande en la ventana por partes. Un control crea su aspecto la primera vez que recibe estilo, y eso
 * solo puede pasar en el hilo de la interfaz: con una sección entera de golpe se quedaría parado hasta un segundo. Aquí
 * la vista entra vacía y sus partes se añaden de pocas en pocas, sin pasar de unos milisegundos por fotograma.
 */
public final class GradualAttach extends AnimationTimer {

    /** Lo que se puede gastar en cada fotograma; el resto queda para dibujar. */
    private static final long BUDGET_NANOS = 6_000_000L;
    /** Una caja con menos controles entra entera. */
    private static final int WORTH_SPLITTING = 3;

    private final Deque<Runnable> steps = new ArrayDeque<>();
    private final Runnable done;
    private boolean finished;

    /** Vacía la vista; hay que llamar después a {@link #start()} con ella ya en la ventana. */
    public GradualAttach(Parent view, Runnable done) {
        this.done = done;
        split(view, steps);
    }

    private void split(Node node, Deque<Runnable> into) {

        switch (node) {
            case BorderPane box -> {
                for (Node part : new Node[]{box.getTop(), box.getLeft(), box.getCenter(), box.getRight(), box.getBottom()}) {
                    split(part, into);
                }
            }
            // Su contenido no está en la ventana hasta que crean su aspecto: eso va antes que lo de dentro
            case ScrollPane scroll -> {
                into.add(scroll::applyCss);
                split(scroll.getContent(), into);
            }
            case TabPane tabs -> {
                into.add(tabs::applyCss);
                for (Tab tab : tabs.getTabs()) {
                    split(tab.getContent(), into);
                }
            }
            case Pane box when controls(box) >= WORTH_SPLITTING -> {
                List<Node> children = List.copyOf(box.getChildren());
                box.getChildren().clear();
                for (Node child : children) {
                    // Primero la caja (ya vacía) y luego lo suyo, para conservar el orden
                    Deque<Runnable> inside = new ArrayDeque<>();
                    split(child, inside);
                    into.add(() -> {
                        box.getChildren().add(child);
                        if (child.getScene() != null) {
                            child.applyCss();
                        }
                    });
                    into.addAll(inside);
                }
            }
            case null, default -> { }
        }

    }

    private static int controls(Node node) {

        return switch (node) {
            case ScrollPane scroll -> 1 + controls(scroll.getContent());
            case Control _ -> 1;
            case Parent parent -> parent.getChildrenUnmodifiable().stream().mapToInt(GradualAttach::controls).sum();
            case null, default -> 0;
        };

    }

    @Override
    public void handle(long now) {

        long started = System.nanoTime();
        while (!steps.isEmpty() && System.nanoTime() - started < BUDGET_NANOS) {
            steps.poll().run();
        }
        if (steps.isEmpty()) {
            finish();
        }

    }

    /** Completa la vista ya, sin esperar: para cuando deja de verse a medias. */
    public void finish() {

        stop();
        if (finished) {
            return;
        }
        finished = true;
        while (!steps.isEmpty()) {
            steps.poll().run();
        }
        done.run();

    }

}
