package org.karthu.fx.showcase.viewmodel;

import java.util.concurrent.CompletionStage;

/**
 * What the form of a user asks the pretended server for.
 */
interface UserServer {

    /** What the server answers. */
    enum Answer {

        /** The user is stored. */
        DONE,
        /** Nothing is stored: another user has the user name. */
        NAME_TAKEN,
        /** Nothing is stored: the password is none the server takes. */
        PASSWORD_REFUSED,
        /** There is no server. */
        NOBODY
    }

    /** Stores a user, and answers on the thread of the form once it did. */
    CompletionStage<Answer> store(User user);
}
