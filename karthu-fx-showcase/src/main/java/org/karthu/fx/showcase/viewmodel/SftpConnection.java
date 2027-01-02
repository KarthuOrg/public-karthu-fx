package org.karthu.fx.showcase.viewmodel;

import java.util.Map;

/**
 * An SFTP connection's record of the form's page: what an application would store of a job that fetches files from a
 * server. A text that is empty says nothing, and so does a number that is null.
 *
 * @param name      how the connection is called in lists and logs
 * @param server    where the files are
 * @param signIn    who the job is on the server
 * @param advanced  what is right for most servers as it is
 * @param files     what is fetched
 * @param schedule  when it is fetched
 * @param variables the names of the variables that stand in for values, by the labels of their fields
 */
public record SftpConnection(String name, Server server, SignIn signIn, Advanced advanced, Files files,
                             Schedule schedule, Map<String, String> variables) implements NamedRecord {

    /**
     * Where the files are.
     *
     * @param host the server's name or IP address
     * @param port the port
     */
    public record Server(String host, Integer port) {
    }

    /**
     * Who the job is on the server.
     *
     * @param user        the user name
     * @param method      what it signs in with, a password or a private key
     * @param password    the password, empty with a key
     * @param key         the file of the private key, empty with a password
     * @param passphrase  the passphrase of the key, empty for a key without one
     * @param fingerprint the fingerprint of the server's key, empty where nobody checks it
     */
    public record SignIn(String user, String method, String password, String key, String passphrase,
                         String fingerprint) {

        @Override
        public String toString() {
            // Without the secrets, as an application's record would be written to a log.
            return user + " with " + method;
        }
    }

    /**
     * What is right for most servers as it is.
     *
     * @param timeout      how many seconds the job waits for the server
     * @param retries      how often it tries again
     * @param encoding     the encoding of the files' names
     * @param throughProxy whether it goes through a proxy
     * @param proxyHost    the proxy's name or IP address, empty without one
     * @param proxyPort    the proxy's port, null without one
     */
    public record Advanced(Integer timeout, Integer retries, String encoding, boolean throughProxy, String proxyHost,
                           Integer proxyPort) {
    }

    /**
     * What is fetched, and what becomes of it on the server.
     *
     * @param remoteFolder     the folder on the server
     * @param localFolder      the folder the files go to
     * @param afterwards       what becomes of files that were fetched, one of the choices of the form
     * @param moveTo           the folder on the server they are moved to, empty if they are not
     * @param names            the pattern of the files' names
     * @param olderThan        how many minutes old a file has to be
     * @param withFoldersBelow whether the folders below count too
     */
    public record Files(String remoteFolder, String localFolder, String afterwards, String moveTo, String names,
                        Integer olderThan, boolean withFoldersBelow) {
    }

    /**
     * When the files are fetched, and what happens when they cannot be.
     *
     * @param automatic whether the job starts by itself
     * @param times     when it does, as a cron expression, empty if it does not
     * @param nextTry   after how many minutes it tries again
     * @param sendMail  whether somebody gets a mail
     * @param mailTo    who gets it, empty for nobody
     */
    public record Schedule(boolean automatic, String times, Integer nextTry, boolean sendMail, String mailTo) {
    }
}
