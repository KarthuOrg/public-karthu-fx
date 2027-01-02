package org.karthu.fx.showcase.viewmodel;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.HPos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import org.karthu.fx.showcase.viewmodel.Permission.Area;
import org.karthu.fx.showcase.viewmodel.Permission.Right;

import java.util.HashSet;
import java.util.Set;

/**
 * A table of ticks: an area of the program in each row, a right in each column. It is a control of the application's
 * own, which knows nothing of forms. What makes it fit into one is a property with its value, here the set of what is
 * ticked, which is another set after each tick. It also knows itself how to be read-only, and so stays readable then.
 */
final class PermissionTable extends GridPane {

    private final ObjectProperty<Set<Permission>> permissions =
            new SimpleObjectProperty<>(this, "permissions", Set.of());
    private final BooleanProperty readOnly = new SimpleBooleanProperty(this, "readOnly", false);

    /** Creates a table without a tick. */
    PermissionTable() {
        setStyle("-fx-border-color: -fx-control-border; -fx-border-radius: 3; -fx-padding: 6 10 8 10; -fx-vgap: 6;");
        getColumnConstraints().add(column(32));
        for (Right right : Right.values()) {
            getColumnConstraints().add(column(17));
            Label heading = new Label(right.toString());
            heading.setStyle("-fx-text-fill: -fx-text-secondary-color;");
            addCentered(heading, right, 0);
        }
        for (Area area : Area.values()) {
            int row = area.ordinal() + 1;
            add(new Label(area.toString()), 0, row);
            for (Right right : Right.values()) {
                addCentered(tick(new Permission(area, right)), right, row);
            }
        }
    }

    private static ColumnConstraints column(double percent) {
        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(percent);
        return column;
    }

    private void addCentered(Node node, Right right, int row) {
        setHalignment(node, HPos.CENTER);
        add(node, right.ordinal() + 1, row);
    }

    private CheckBox tick(Permission permission) {
        // The mouse, the keys and a screen reader all end here, so a tick can be refused without being greyed out.
        CheckBox tick = new CheckBox() {
            @Override
            public void fire() {
                if (!readOnly.get()) {
                    super.fire();
                }
            }
        };
        tick.setAccessibleText(permission.area() + ", " + permission.right());
        permissions.addListener((observable, before, now) -> tick.setSelected(now.contains(permission)));
        tick.selectedProperty().addListener((observable, before, ticked) -> ticked(permission, ticked));
        return tick;
    }

    private void ticked(Permission permission, boolean ticked) {
        // A tick that follows the property finds itself in it, and sets what is there already.
        Set<Permission> changed = new HashSet<>(permissions.get());
        if (ticked) {
            changed.add(permission);
        } else {
            changed.remove(permission);
        }
        permissions.set(Set.copyOf(changed));
    }

    /** What is ticked. */
    ObjectProperty<Set<Permission>> permissionsProperty() {
        return permissions;
    }

    /** Whether the ticks can only be read. */
    BooleanProperty readOnlyProperty() {
        return readOnly;
    }
}
