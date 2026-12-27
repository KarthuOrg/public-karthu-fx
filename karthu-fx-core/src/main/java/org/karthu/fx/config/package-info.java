/**
 * The configuration an application keeps between runs: {@link org.karthu.fx.config.ConfigService} reads and writes
 * it through the Java Preferences API, {@link org.karthu.fx.config.AppConfig} and
 * {@link org.karthu.fx.config.WindowState} are its immutable records.
 *
 * <p>A {@link org.karthu.fx.config.WindowState} opens a window wholly on a screen: a kept one on the screen that holds
 * most of it, moved in where it reaches past the edges, maximized where it is larger than the screen, and centred on
 * the primary screen where its screen is gone; a new one at the size of its content in the middle of the primary
 * screen, or maximized where that does not fit ({@link org.karthu.fx.config.WindowState#forContent(double, double)}).
 * A {@link org.karthu.fx.config.WindowStateTracker} follows the stage from there and gives its state to keep, the size
 * before maximizing among it.
 */
package org.karthu.fx.config;
