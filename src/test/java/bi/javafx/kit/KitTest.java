package bi.javafx.kit;

import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KitTest {

    @BeforeAll
    static void toolkit() throws Exception {
        Fx.start();
    }

    private static String css(String url) throws IOException {
        try (InputStream in = URI.create(url).toURL().openStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceAll("(?s)/\\*.*?\\*/", "");
        }
    }

    private static Set<String> names(String css, String pattern) {
        Set<String> names = new TreeSet<>();
        Matcher matcher = Pattern.compile(pattern).matcher(css);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    /** Las dos paletas definen los mismos nombres, y entre ellos están todos los que usan las reglas. */
    @Test
    void thePalettesDefineEveryColourTheRulesUse() throws IOException {

        Set<String> dark = names(css(Kit.DARK_PALETTE), "(?m)^\\s*(-(?!fx-)[\\w-]+)\\s*:");
        assertEquals(dark, names(css(Kit.LIGHT_PALETTE), "(?m)^\\s*(-(?!fx-)[\\w-]+)\\s*:"));
        Set<String> used = new TreeSet<>();
        Matcher values = Pattern.compile(":\\s*([^;{}]+);").matcher(css(Kit.STYLESHEET));
        while (values.find()) {
            used.addAll(names(values.group(1), "(?<![\\w-])(-(?!fx-)[a-z][\\w-]*)"));
        }
        used.removeAll(dark);
        // Y los que la propia hoja da a un gráfico para que se puedan cambiar
        used.removeAll(names(css(Kit.STYLESHEET), "(?m)^\\s*(-(?!fx-)[\\w-]+)\\s*:"));
        assertTrue(used.isEmpty(), "sin definir: " + used);

    }

    /** Un montón de medidas atrasadas de golpe (al despertar el equipo) solo pinta la última. */
    @Test
    void aBurstReachesTheInterfaceOnce() throws Exception {

        AtomicInteger painted = new AtomicInteger();
        AtomicInteger last = new AtomicInteger();
        SimpleObjectProperty<Integer> measure = new SimpleObjectProperty<>(0);
        measure.addListener(LatestOnly.listener(value -> {
            painted.incrementAndGet();
            last.set(value);
        }));
        CompletableFuture<Void> release = new CompletableFuture<>();
        Platform.runLater(release::join);
        for (int i = 1; i <= 19_000; i++) {
            measure.set(i);
        }
        release.complete(null);
        Fx.run(() -> { });
        assertEquals(1, painted.get());
        assertEquals(19_000, last.get());

    }

    /** Entrar por partes termina con lo mismo y en el mismo orden, también si se completa de golpe. */
    @Test
    void attachingGraduallyKeepsEveryChildInOrder() throws Exception {

        AtomicInteger done = new AtomicInteger();
        VBox view = Fx.call(() -> {
            VBox inner = new VBox(new Button("b"), new TextField("c"), new Button("d"));
            VBox box = new VBox(new Button("a"), inner, new Button("e"));
            GradualAttach attach = new GradualAttach(box, done::incrementAndGet);
            assertEquals(0, box.getChildren().size());
            new Scene(new VBox(box));
            attach.finish();
            attach.finish();
            return box;
        });
        assertEquals(1, done.get());
        assertEquals(3, view.getChildren().size());
        assertEquals(List.of("b", "d"), ((VBox) view.getChildren().get(1)).getChildren().stream()
                .filter(Button.class::isInstance).map(node -> ((Button) node).getText()).toList());

    }

}
