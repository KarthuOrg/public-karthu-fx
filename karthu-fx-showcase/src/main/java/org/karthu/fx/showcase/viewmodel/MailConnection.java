package org.karthu.fx.showcase.viewmodel;

import java.util.Map;

/**
 * A mail server's record of the form's page: what an application would store of it. Its fields have the types an
 * application works with, and a text that is empty says nothing.
 *
 * @param name         how the connection is called in lists
 * @param host         the server's name or IP address
 * @param port         the port, null for none
 * @param encryption   how the connection is encrypted
 * @param signInNeeded whether the server asks for a sign-in
 * @param user         the user name of the sign-in
 * @param password     the password of the sign-in
 * @param senderName   the sender's name the recipients see
 * @param senderMail   the sender's address
 * @param replyTo      the address answers go to, empty for the sender's
 * @param variables    the names of the variables that stand in for values, by the labels of their fields
 */
public record MailConnection(String name, String host, Integer port, String encryption, boolean signInNeeded,
                             String user, String password, String senderName, String senderMail, String replyTo,
                             Map<String, String> variables)
        implements NamedRecord {

    @Override
    public String toString() {
        // Without the password, as an application's record would be written to a log.
        return name + " (" + host + ":" + port + ")";
    }
}
