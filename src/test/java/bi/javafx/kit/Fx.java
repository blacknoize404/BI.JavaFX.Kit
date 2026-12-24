package bi.javafx.kit;

import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** El hilo de JavaFX para las pruebas, con la plataforma sin pantalla. */
final class Fx {

    private static boolean started;

    private Fx() {
    }

    static synchronized void start() throws Exception {

        if (started) {
            return;
        }
        started = true;
        CompletableFuture<Void> ready = new CompletableFuture<>();
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            Kit.install();
            ready.complete(null);
        });
        ready.get(30, TimeUnit.SECONDS);

    }

    static <T> T call(Callable<T> task) throws Exception {

        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(task.call());
            } catch (Throwable e) {
                result.completeExceptionally(e);
            }
        });
        return result.get(30, TimeUnit.SECONDS);

    }

    static void run(Runnable task) throws Exception {
        call(() -> {
            task.run();
            return null;
        });
    }

}
