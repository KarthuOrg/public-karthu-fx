package org.karthu.fx.theme;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.geometry.BoundingBox;
import javafx.geometry.Point2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.IndexRange;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.transform.Translate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.karthu.fx.theme.scale.SceneScale;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The scale of the interface seen by an application that shows no window: its range, its steps, and what it does to
 * the themed scenes, their roots and their sizes. The windows and popups on a display are
 * {@link InterfaceScaleWindowTest}'s.
 */
@ExtendWith(OnFxThread.class)
class InterfaceScaleTest {

    @BeforeAll
    static void startToolkit() {
        ShownWindow.startToolkit();
    }

    @AfterEach
    void backToNormal() {
        InterfaceScale.scaleProperty().unbind();
        InterfaceScale.reset();
        ThemeManager.setAppearance(Appearance.DARK);
    }

    /** An application's root: at least 300 x 100, 320 x 120 when it may choose. */
    private static Region content() {
        Region root = new VBox();
        root.setMinSize(300, 100);
        root.setPrefSize(320, 120);
        return root;
    }

    private static void layOut(Scene scene) {
        scene.getRoot().applyCss();
        scene.getRoot().layout();
    }

    // --- The value ---------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("without a choice the scale is 1.0, and its steps are the nine from 50 to 300 %")
    void normalAndSteps() {
        assertEquals(1.0, InterfaceScale.getScale());
        assertEquals(List.of(0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0, 2.5, 3.0), InterfaceScale.getSteps());
    }

    @Test
    @DisplayName("a value between two steps stays as set, one out of the range is limited to it")
    void limited() {
        InterfaceScale.setScale(1.1);
        assertEquals(1.1, InterfaceScale.getScale());

        InterfaceScale.setScale(0.1);
        assertEquals(0.5, InterfaceScale.getScale());

        InterfaceScale.setScale(-3);
        assertEquals(0.5, InterfaceScale.getScale());

        InterfaceScale.setScale(7);
        assertEquals(3.0, InterfaceScale.getScale());

        InterfaceScale.scaleProperty().set(Double.POSITIVE_INFINITY);
        assertEquals(3.0, InterfaceScale.getScale());
    }

    @Test
    @DisplayName("a value that is no number is refused and leaves the scale as it was")
    void noNumberRefused() {
        InterfaceScale.setScale(1.5);

        assertThrows(IllegalArgumentException.class, () -> InterfaceScale.setScale(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> InterfaceScale.scaleProperty().set(Double.NaN));
        assertThrows(NullPointerException.class, () -> InterfaceScale.scaleProperty().setValue(null));

        assertEquals(1.5, InterfaceScale.getScale());
    }

    @Test
    @DisplayName("larger and smaller go from step to step and stop at the ends")
    void stepsUpAndDown() {
        List<Double> up = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            InterfaceScale.larger();
            up.add(InterfaceScale.getScale());
        }
        assertEquals(List.of(1.25, 1.5, 1.75, 2.0, 2.5, 3.0, 3.0), up);

        List<Double> down = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            InterfaceScale.smaller();
            down.add(InterfaceScale.getScale());
        }
        assertEquals(List.of(2.5, 2.0, 1.75, 1.5, 1.25, 1.0, 0.75, 0.5, 0.5), down);

        InterfaceScale.reset();
        assertEquals(1.0, InterfaceScale.getScale());
    }

    @Test
    @DisplayName("from a value between two steps, larger and smaller go to the next step in their direction")
    void stepsFromBetween() {
        InterfaceScale.setScale(1.3);
        InterfaceScale.larger();
        assertEquals(1.5, InterfaceScale.getScale());

        InterfaceScale.setScale(1.3);
        InterfaceScale.smaller();
        assertEquals(1.25, InterfaceScale.getScale());
    }

    @Test
    @DisplayName("bound to a property of the application, the scale follows it within the range, no number as 1.0")
    void bound() {
        DoubleProperty kept = new SimpleDoubleProperty(1.5);
        InterfaceScale.scaleProperty().bind(kept);
        assertEquals(1.5, InterfaceScale.getScale());

        kept.set(9);
        assertEquals(3.0, InterfaceScale.getScale());

        kept.set(Double.NaN);
        assertEquals(1.0, InterfaceScale.getScale());
    }

    // --- The themed scenes -------------------------------------------------------------------------------------------

    @Test
    @DisplayName("at 1.0 a themed scene's root is the application's own, without a transform and with its own sizes")
    void nothingAtNormal() {
        Region root = content();
        Scene scene = new Scene(root, 400, 200);
        ThemeManager.apply(scene);

        assertSame(root, scene.getRoot());
        assertSame(root, InterfaceScale.getRoot(scene));
        assertEquals(List.of(), root.getTransforms());
        assertEquals(300, root.minWidth(-1));
    }

    @Test
    @DisplayName("a change reaches a themed scene at once: its content is laid out at the scene's size over the scale"
            + " and fills the scene")
    void themedSceneFollows() {
        Region root = content();
        Scene scene = new Scene(root, 400, 200);
        ThemeManager.apply(scene);

        InterfaceScale.setScale(2);
        layOut(scene);

        assertEquals(200, root.getWidth());
        assertEquals(100, root.getHeight());
        assertEquals(new BoundingBox(0, 0, 400, 200), root.localToScene(root.getLayoutBounds()));
        assertEquals(400, scene.getWidth(), "the scene keeps its size");

        InterfaceScale.setScale(0.5);
        layOut(scene);

        assertEquals(800, root.getWidth());
        assertEquals(new BoundingBox(0, 0, 400, 200), root.localToScene(root.getLayoutBounds()));
    }

    @Test
    @DisplayName("a scene themed later has the scale from the start, a scene without the theme never")
    void themedLater() {
        InterfaceScale.setScale(2);
        Region root = content();
        Scene scene = new Scene(root, 400, 200);
        Region plain = content();
        Scene unthemed = new Scene(plain, 400, 200);
        ThemeManager.apply(scene);
        layOut(scene);
        layOut(unthemed);

        assertEquals(200, root.getWidth());
        assertSame(plain, unthemed.getRoot());
        assertEquals(400, plain.getWidth());
    }

    @Test
    @DisplayName("back at 1.0 the scene's root is the application's own again, as it was before")
    void backToNormalRestores() {
        Region root = content();
        root.getStyleClass().add("application-root");
        Scene scene = new Scene(root, 400, 200);
        ThemeManager.apply(scene);
        List<String> styleClasses = List.copyOf(root.getStyleClass());

        for (double scale : new double[]{2, 0.5, 1, 3, 1}) {
            InterfaceScale.setScale(scale);
            layOut(scene);
        }

        assertSame(root, scene.getRoot());
        assertEquals(List.of(), root.getTransforms());
        assertEquals(styleClasses, root.getStyleClass());
        assertEquals(400, root.getWidth());
        assertEquals(300, root.minWidth(-1));
    }

    @Test
    @DisplayName("the scene's root measures the application's content times the scale, for a stage sized to its scene"
            + " and a least size taken from it")
    void rootMeasuresScaled() {
        Region root = content();
        Scene scene = new Scene(root);
        ThemeManager.apply(scene);

        InterfaceScale.setScale(1.5);

        Parent shown = scene.getRoot();
        assertEquals(450, shown.minWidth(-1));
        assertEquals(150, shown.minHeight(-1));
        assertEquals(480, shown.prefWidth(-1));
        assertEquals(180, shown.prefHeight(-1));
    }

    @Test
    @DisplayName("a text that wraps is measured at the width it gets: the scene's over the scale")
    void wrappedTextMeasured() {
        Label text = new Label("one two three four five six seven eight nine ten ".repeat(6));
        text.setWrapText(true);
        VBox root = new VBox(text);
        root.setFillWidth(true);
        Scene scene = new Scene(root, 400, 200);
        ThemeManager.apply(scene);
        layOut(scene);
        double heightAt200 = root.prefHeight(200);

        InterfaceScale.setScale(2);
        layOut(scene);

        assertEquals(heightAt200 * 2, scene.getRoot().prefHeight(400), 1);
    }

    // --- Replaced roots ----------------------------------------------------------------------------------------------

    @Test
    @DisplayName("a root the application replaces is scaled too, and the one before it is as it was")
    void replacedRoot() {
        Region first = content();
        Scene scene = new Scene(first, 400, 200);
        ThemeManager.apply(scene);
        InterfaceScale.setScale(2);

        Region second = content();
        scene.setRoot(second);
        layOut(scene);

        assertSame(second, InterfaceScale.getRoot(scene));
        assertEquals(200, second.getWidth());
        assertEquals(new BoundingBox(0, 0, 400, 200), second.localToScene(second.getLayoutBounds()));
        assertNull(first.getParent());
        assertEquals(List.of(), first.getTransforms());
        assertEquals(List.of(), first.getStyleClass());

        scene.setRoot(first);
        layOut(scene);
        assertSame(first, InterfaceScale.getRoot(scene));
        assertEquals(200, first.getWidth(), "the application's own root set again");
    }

    @Test
    @DisplayName("a lock screen that noted the scene's root puts it back: scaled once, at the scale there is by then")
    void notedRootSetAgain() {
        for (double later : new double[]{2, 0.75, 1}) {
            InterfaceScale.setScale(2);
            Region window = content();
            Scene scene = new Scene(window, 400, 200);
            ThemeManager.apply(scene);

            Parent noted = scene.getRoot();
            scene.setRoot(content());
            layOut(scene);
            InterfaceScale.setScale(later);
            scene.setRoot(noted);
            layOut(scene);

            assertSame(window, InterfaceScale.getRoot(scene));
            assertEquals(400 / later, window.getWidth(), 1e-9, "at " + later);
            assertEquals(new BoundingBox(0, 0, 400, 200), window.localToScene(window.getLayoutBounds()));
            assertEquals(List.of(), window.getTransforms());
        }
    }

    @Test
    @DisplayName("a root noted at 1.0 and put back while a scale is on is scaled")
    void notedAtNormalSetAgainScaled() {
        Region window = content();
        Scene scene = new Scene(window, 400, 200);
        ThemeManager.apply(scene);

        Parent noted = scene.getRoot();
        scene.setRoot(content());
        InterfaceScale.setScale(2);
        scene.setRoot(noted);
        layOut(scene);

        assertSame(window, InterfaceScale.getRoot(scene));
        assertEquals(200, window.getWidth());
    }

    @Test
    @DisplayName("an application that lays something over its whole window by putting the scene's root into a pane"
            + " keeps its window, scaled once, whichever it does first")
    void rootPutIntoAPane() {
        for (boolean paneFirst : new boolean[]{true, false}) {
            InterfaceScale.setScale(2);
            Region window = content();
            Scene scene = new Scene(window, 800, 400);
            ThemeManager.apply(scene);

            Parent noted = scene.getRoot();
            StackPane pane = new StackPane();
            if (paneFirst) {
                pane.getChildren().add(noted);
                scene.setRoot(pane);
            } else {
                scene.setRoot(pane);
                pane.getChildren().add(noted);
            }
            layOut(scene);

            assertSame(pane, InterfaceScale.getRoot(scene));
            assertEquals(new BoundingBox(0, 0, 800, 400), window.localToScene(window.getLayoutBounds()));
            assertEquals(400, window.getWidth());

            InterfaceScale.reset();
            layOut(scene);
            assertSame(pane, scene.getRoot());
            assertEquals(new BoundingBox(0, 0, 800, 400), window.localToScene(window.getLayoutBounds()));
            assertEquals(800, window.getWidth());
        }
    }

    @Test
    @DisplayName("an application's own root put into a pane that becomes the root is scaled once")
    void ownRootPutIntoAPane() {
        InterfaceScale.setScale(2);
        Region window = content();
        Scene scene = new Scene(window, 800, 400);
        ThemeManager.apply(scene);

        StackPane pane = new StackPane(window);
        scene.setRoot(pane);
        layOut(scene);

        assertEquals(List.of(), window.getTransforms());
        assertEquals(new BoundingBox(0, 0, 800, 400), window.localToScene(window.getLayoutBounds()));
    }

    @Test
    @DisplayName("a scene whose root the application bound takes no region and stays at 1.0")
    void boundRoot() {
        Region root = content();
        Scene scene = new Scene(content(), 400, 200);
        ThemeManager.apply(scene);
        scene.rootProperty().bind(new SimpleObjectProperty<>(root));

        InterfaceScale.setScale(2);
        layOut(scene);

        assertSame(root, scene.getRoot());
        assertEquals(400, root.getWidth());
        assertEquals(1.0, SceneScale.of(root));
    }

    @Test
    @DisplayName("the library's own parts learn the scale of the scene they are in, 1.0 in none and without the theme")
    void scaleOfAScene() {
        InterfaceScale.setScale(2);
        Region themed = content();
        Region plain = content();
        ThemeManager.apply(new Scene(themed, 400, 200));
        Scene unthemed = new Scene(plain, 400, 200);

        assertEquals(2.0, SceneScale.of(themed));
        assertEquals(2.0, SceneScale.of(themed.getScene()));
        assertEquals(1.0, SceneScale.of(plain));
        assertEquals(1.0, SceneScale.of(unthemed));
        assertEquals(1.0, SceneScale.of(content()));
    }

    @Test
    @DisplayName("a transform of the application's on its root is kept, and is scaled with the root")
    void ownTransformKept() {
        Region root = content();
        Translate moved = new Translate(10, 0);
        root.getTransforms().add(moved);
        Scene scene = new Scene(root, 400, 200);
        ThemeManager.apply(scene);

        InterfaceScale.setScale(2);
        layOut(scene);
        assertEquals(new Point2D(20, 0), root.localToScene(0, 0));

        InterfaceScale.reset();
        assertEquals(List.of(moved), root.getTransforms());
    }

    @Test
    @DisplayName("a translation, a rotation and a scale of the application's on its root mean the same as at 100 %")
    void ownMovesKept() {
        Region root = content();
        root.setTranslateX(30);
        root.setLayoutY(8);
        root.setRotate(30);
        root.setScaleX(0.5);
        ThemeManager.apply(new Scene(root, 400, 200));
        layOut(root.getScene());
        Point2D normal = root.localToScene(10, 20);

        InterfaceScale.setScale(2);
        Region scaled = content();
        scaled.setTranslateX(30);
        scaled.setLayoutY(8);
        scaled.setRotate(30);
        scaled.setScaleX(0.5);
        ThemeManager.apply(new Scene(scaled, 800, 400));
        layOut(scaled.getScene());

        Point2D shown = scaled.localToScene(10, 20);
        assertEquals(normal.getX() * 2, shown.getX(), 1e-9);
        assertEquals(normal.getY() * 2, shown.getY(), 1e-9);
    }

    // --- The theme on a scaled scene ---------------------------------------------------------------------------------

    @Test
    @DisplayName("the application's root keeps the style classes of a scene's root and the pseudo-class of the colour"
            + " scheme, and the rules on them hold once")
    void rootRulesHoldOnce() {
        Region probe = new Region();
        probe.getStyleClass().add("probe");
        VBox root = new VBox(probe);
        root.getStyleClass().add("application-root");
        Scene scene = new Scene(root, 400, 200);
        ThemeManager.apply(scene);
        scene.getStylesheets().add(stylesheet(".root { -fx-padding: 10px; }\n"
                + ".root.application-root:light .probe { -fx-background-color: #ff0000; }\n"
                + ".root.application-root:dark .probe { -fx-background-color: #00ff00; }\n"));

        InterfaceScale.setScale(2);
        layOut(scene);
        assertEquals(Color.web("#00ff00"), background(probe));
        assertEquals(new Point2D(20, 20), probe.localToScene(0, 0), "the padding, once and scaled");
        assertEquals(Color.web("#1b1d30"), background(root), "the theme's window colour");

        ThemeManager.setAppearance(Appearance.LIGHT);
        layOut(scene);
        assertEquals(Color.web("#ff0000"), background(probe));

        VBox second = new VBox();
        second.getStyleClass().add("application-root");
        scene.setRoot(second);
        layOut(scene);
        second.getChildren().add(probe);
        layOut(scene);
        assertEquals(Color.web("#ff0000"), background(probe), "a replaced root has the scheme's pseudo-class");
        assertFalse(root.getPseudoClassStates().contains(PseudoClass.getPseudoClass("light")));

        InterfaceScale.reset();
        layOut(scene);
        assertEquals(Color.web("#ff0000"), background(probe));
    }

    @Test
    @DisplayName("the focus stays where it is through every change of the scale")
    void focusStays() {
        TextField field = new TextField("abcdef");
        Scene scene = new Scene(new VBox(new TextField(), field), 400, 200);
        ThemeManager.apply(scene);
        layOut(scene);
        field.requestFocus();
        field.selectRange(2, 4);

        for (double scale : new double[]{2, 1, 0.5, 1}) {
            InterfaceScale.setScale(scale);
            layOut(scene);
            assertSame(field, scene.getFocusOwner(), "at " + scale);
            assertEquals(new IndexRange(2, 4), field.getSelection());
        }
    }

    @Test
    @DisplayName("neither a scene nobody holds, nor its root, nor a root it had before is kept alive")
    void keepsNothingAlive() throws InterruptedException {
        InterfaceScale.setScale(2);
        List<WeakReference<Object>> dropped = new ArrayList<>();
        Region held = content();
        dropAScene(held, dropped);
        InterfaceScale.setScale(1.5);

        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (dropped.stream().anyMatch(reference -> reference.get() != null) && System.nanoTime() < deadline) {
            System.gc();
            Thread.sleep(20);
        }

        assertEquals(List.of(), dropped.stream().map(WeakReference::get).filter(Objects::nonNull).toList());
        assertNull(held.getParent());
    }

    /** Themes a scene, replaces its root and drops both, keeping only the root the scene had first. */
    private static void dropAScene(Region first, List<WeakReference<Object>> dropped) {
        Scene scene = new Scene(first, 400, 200);
        ThemeManager.apply(scene);
        Region second = content();
        dropped.add(new WeakReference<>(scene));
        dropped.add(new WeakReference<>(scene.getRoot()));
        dropped.add(new WeakReference<>(second));
        scene.setRoot(second);
        layOut(scene);
    }

    private static Color background(Region region) {
        return (Color) region.getBackground().getFills().getFirst().getFill();
    }

    private static String stylesheet(String css) {
        return "data:text/css;base64," + Base64.getEncoder().encodeToString(css.getBytes(StandardCharsets.UTF_8));
    }
}
