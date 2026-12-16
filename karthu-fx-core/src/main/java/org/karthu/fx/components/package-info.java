/**
 * Custom controls of karthu-fx: the {@link org.karthu.fx.components.ToggleSwitch}, the
 * {@link org.karthu.fx.components.TwinColumnSelector}, which moves items between two lists, and the
 * {@link org.karthu.fx.components.KeyValueEditor} with its rows ({@link org.karthu.fx.components.KeyValueEntry}).
 * {@link org.karthu.fx.components.BaseComponent} is the base class for reusable components of an application.
 * Two helpers fit JavaFX's own controls to the theme: {@link org.karthu.fx.components.ColumnFit} opens a table's
 * columns as wide as their content and shares the rest of its width, and
 * {@link org.karthu.fx.components.IconButtons} makes a button the theme's icon button, with the action's text as its
 * tooltip and accessible text.
 *
 * <p>Every control takes its look from the theme: apply it to the scene with
 * {@link org.karthu.fx.theme.ThemeManager#apply(javafx.scene.Scene)}. Like all JavaFX controls, they are used on the
 * JavaFX Application Thread only.
 */
package org.karthu.fx.components;
