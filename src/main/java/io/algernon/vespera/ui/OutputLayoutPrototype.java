package io.algernon.vespera.ui;

import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * PROTOTYPE, throwaway: never merged to main (branch prototype/output-and-ending-layout).
 *
 * <p>Question: the output and the ending panel take too much vertical space; how should they be arranged? Four layouts
 * of the same two real nodes, switched live from a floating bar at the bottom of the window:
 * A stacked (as main has it), B side by side, C tabs, D the ending as a collapsible strip above the output.
 * Start on one with {@code -Dvespera.prototype.outputLayout=B}.
 */
final class OutputLayoutPrototype {

    private record Variant(String key, String name) {
    }

    private static final List<Variant> VARIANTS = List.of(new Variant("A", "Stacked, as today"),
            new Variant("B", "Side by side"), new Variant("C", "Tabs"), new Variant("D", "Ending as a strip"));

    private final Node output;
    private final Node ending;
    private final StackPane area = new StackPane();
    private final Label label = new Label();
    private boolean endingShown;
    private int current;
    private double stackedDivider = 0.7;
    private double sideDivider = 0.6;
    private SplitPane split;
    private TabPane tabs;
    private TitledPane strip;

    OutputLayoutPrototype(Node output, Node ending) {
        this.output = output;
        this.ending = ending;
        area.setId("output-and-ending");
        area.setMinHeight(0);
        String asked = System.getProperty("vespera.prototype.outputLayout", "A");
        for (int at = 0; at < VARIANTS.size(); at++) {
            if (VARIANTS.get(at).key().equalsIgnoreCase(asked)) {
                current = at;
            }
        }
        draw();
    }

    /** The node the column holds where the output and the ending panel stand. */
    Region area() {
        return area;
    }

    boolean endingShown() {
        return endingShown;
    }

    void showEnding() {
        if (!endingShown) {
            endingShown = true;
            draw();
        }
    }

    void hideEnding() {
        if (endingShown) {
            endingShown = false;
            draw();
        }
    }

    /** The floating bar: previous, the variant's key and name, next. */
    Node switcher() {
        Button previous = new Button("◀");
        Button next = new Button("▶");
        previous.setOnAction(event -> move(-1));
        next.setOnAction(event -> move(1));
        for (Button each : List.of(previous, next)) {
            each.setFocusTraversable(false);
            each.setStyle("-fx-background-color: transparent; -fx-text-fill: #ffffff; -fx-font-size: 14px;");
        }
        label.setStyle("-fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px;");
        label.setMinWidth(220);
        label.setAlignment(Pos.CENTER);
        HBox bar = new HBox(6, previous, label, next);
        bar.setAlignment(Pos.CENTER);
        bar.setPadding(new Insets(4, 10, 4, 10));
        bar.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        bar.setStyle("-fx-background-color: #e0115f; -fx-background-radius: 18;"
                + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 10, 0, 0, 2);");
        StackPane.setAlignment(bar, Pos.BOTTOM_CENTER);
        StackPane.setMargin(bar, new Insets(0, 0, 14, 0));
        showLabel();
        return bar;
    }

    private void move(int by) {
        rememberDividers();
        current = Math.floorMod(current + by, VARIANTS.size());
        draw();
    }

    private void showLabel() {
        Variant variant = VARIANTS.get(current);
        label.setText("PROTOTYPE  " + variant.key() + " (" + variant.name() + ")");
    }

    private void rememberDividers() {
        if (split != null && split.getItems().size() == 2) {
            double at = split.getDividerPositions()[0];
            if (split.getOrientation() == Orientation.VERTICAL) {
                stackedDivider = at;
            } else {
                sideDivider = at;
            }
        }
    }

    private void draw() {
        rememberDividers();
        // detach both nodes from whatever held them before
        if (split != null) {
            split.getItems().clear();
        }
        if (tabs != null) {
            tabs.getTabs().forEach(tab -> tab.setContent(null));
        }
        if (strip != null) {
            strip.setContent(null);
        }
        area.getChildren().clear();
        split = null;
        tabs = null;
        strip = null;
        showLabel();
        switch (VARIANTS.get(current).key()) {
            case "B" -> drawSplit(Orientation.HORIZONTAL, sideDivider);
            case "C" -> drawTabs();
            case "D" -> drawStrip();
            default -> drawSplit(Orientation.VERTICAL, stackedDivider);
        }
    }

    private void drawSplit(Orientation orientation, double divider) {
        split = new SplitPane(output);
        split.setOrientation(orientation);
        split.getStyleClass().add("output-and-ending");
        if (endingShown) {
            split.getItems().add(ending);
            split.setDividerPositions(divider);
        }
        area.getChildren().add(split);
    }

    private void drawTabs() {
        tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        Tab outputTab = new Tab("Output", output);
        tabs.getTabs().add(outputTab);
        if (endingShown) {
            Tab endingTab = new Tab("Last invocation", ending);
            tabs.getTabs().add(endingTab);
            tabs.getSelectionModel().select(endingTab);
        }
        area.getChildren().add(tabs);
    }

    private void drawStrip() {
        VBox column = new VBox();
        if (endingShown) {
            strip = new TitledPane("Last invocation's ending (click to open)", ending);
            strip.setExpanded(false);
            strip.setAnimated(false);
            column.getChildren().add(strip);
        }
        column.getChildren().add(output);
        VBox.setVgrow(output, Priority.ALWAYS);
        area.getChildren().add(column);
    }
}
