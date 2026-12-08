package org.karthu.fx.showcase.controller.showcase;

import javafx.scene.Scene;
import org.karthu.fx.command.CommandRegistry;

/**
 * The command registry of the showcase's window, which the pages that register commands share: a scene holds one
 * registry, as an application's window does, so the first page that needs it creates it and the others find it. Each
 * page adds its own groups and commands and leaves the others' alone.
 */
final class WindowRegistry {

    /** The key of the registry in the scene's properties. */
    private static final Object KEY = new Object();

    private WindowRegistry() {
    }

    /**
     * The registry of a scene, created the first time it is asked for.
     *
     * @param scene the window's scene
     * @return the scene's registry
     */
    static CommandRegistry of(Scene scene) {
        // Not computeIfAbsent: the registry puts a key of its own into the same properties while it is created.
        if (scene.getProperties().get(KEY) instanceof CommandRegistry registry) {
            return registry;
        }
        CommandRegistry registry = new CommandRegistry(scene);
        scene.getProperties().put(KEY, registry);
        return registry;
    }
}
