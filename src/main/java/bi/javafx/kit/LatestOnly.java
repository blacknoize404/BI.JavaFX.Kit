package bi.javafx.kit;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Lleva al hilo de la interfaz solo lo último de una medida que llega desde otros. Los monitores miden a ritmo fijo y,
 * al despertar el equipo de una suspensión, recuperan de golpe las medidas atrasadas (miles, tras unas horas): con un
 * aviso en cola por cada una la interfaz se atascaría y la memoria se dispararía. Aquí nunca hay más de uno pendiente.
 */
public final class LatestOnly<T> {

    private record Pending<T>(T value) {
    }

    private final AtomicReference<Pending<T>> pending = new AtomicReference<>();
    private final Consumer<T> show;

    public LatestOnly(Consumer<T> show) {
        this.show = show;
    }

    public void offer(T value) {

        if (pending.getAndSet(new Pending<>(value)) == null) {
            Platform.runLater(() -> show.accept(pending.getAndSet(null).value()));
        }

    }

    /** Un escucha que ofrece cada valor nuevo. */
    public static <T> ChangeListener<T> listener(Consumer<T> show) {

        LatestOnly<T> latest = new LatestOnly<>(show);
        return (observable, was, now) -> latest.offer(now);

    }

}
