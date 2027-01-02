package org.karthu.fx.showcase.viewmodel;

import java.util.concurrent.CompletionStage;

/**
 * What the form of a connection asks the pretended server for.
 *
 * @param <C> the kind of the connections
 */
interface ConnectionServer<C> {

    /** Stores a record, and answers on the thread of the form once it did. */
    CompletionStage<ServerAnswer> store(C connection);

    /** Tries out what the form holds without storing it, and answers on the thread of the form once it did. */
    CompletionStage<ServerAnswer> tryOut();
}
