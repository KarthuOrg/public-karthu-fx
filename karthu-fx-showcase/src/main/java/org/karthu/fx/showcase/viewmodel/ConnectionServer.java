package org.karthu.fx.showcase.viewmodel;

import java.util.concurrent.CompletionStage;

/**
 * What a form of the page asks the pretended server for.
 *
 * @param <C> the kind of the records
 */
interface ConnectionServer<C extends Connection> {

    /** Stores a record, and answers on the thread of the form once it did. */
    CompletionStage<ServerAnswer> store(C connection);

    /** Uses a record without storing it, as for a test, and answers on the thread of the form once it did. */
    CompletionStage<ServerAnswer> tryOut(C connection);
}
