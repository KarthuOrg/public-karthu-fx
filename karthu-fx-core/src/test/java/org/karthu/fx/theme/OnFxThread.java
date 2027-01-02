package org.karthu.fx.theme;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;

import java.lang.reflect.Method;

/**
 * Runs the tests of a class, and what runs after each, on the JavaFX Application Thread. A change of the interface's
 * scale reaches every themed scene, also those other test classes of the same run left behind, some of whose controls
 * accept no other thread.
 */
final class OnFxThread implements InvocationInterceptor {

    @Override
    public void interceptTestMethod(Invocation<Void> test, ReflectiveInvocationContext<Method> method,
                                    ExtensionContext context) throws Throwable {
        proceed(test);
    }

    @Override
    public void interceptAfterEachMethod(Invocation<Void> after, ReflectiveInvocationContext<Method> method,
                                         ExtensionContext context) throws Throwable {
        proceed(after);
    }

    /**
     * Runs a step without a result on the JavaFX Application Thread and waits for it, for a test that runs on JUnit's.
     *
     * @param step the step
     */
    static void run(Runnable step) {
        ShownWindow.onFxThread(() -> {
            step.run();
            return null;
        });
    }

    private static void proceed(Invocation<Void> invocation) throws Throwable {
        Throwable failure = ShownWindow.onFxThread(() -> {
            try {
                invocation.proceed();
                return null;
            } catch (Throwable thrown) {
                return thrown;
            }
        });
        if (failure != null) {
            throw failure;
        }
    }
}
