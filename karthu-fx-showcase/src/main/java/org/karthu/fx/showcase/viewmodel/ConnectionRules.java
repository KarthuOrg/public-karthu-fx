package org.karthu.fx.showcase.viewmodel;

import java.util.regex.Pattern;

/**
 * What can be wrong with the fields of a connection. Each rule gives words that follow the field's label and say what
 * to type instead, or null where nothing is wrong.
 */
final class ConnectionRules {

    private static final Pattern HOST = Pattern.compile("[A-Za-z0-9.:-]+");
    private static final Pattern MAIL_ADDRESS = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private ConnectionRules() {
    }

    static String hostProblem(String host) {
        if (host.contains("://")) {
            return "takes the name only: " + host.substring(host.indexOf("://") + 3).replaceFirst("/.*", "");
        }
        if (host.contains("/")) {
            return "takes no folder: " + host.substring(0, host.indexOf('/'));
        }
        return HOST.matcher(host).matches() ? null : "holds a character no host name has";
    }

    static String portProblem(int port) {
        return rangeProblem(port, 1, 65535);
    }

    static String rangeProblem(int number, int from, int to) {
        return number < from || number > to ? "must be a whole number from " + from + " to " + to : null;
    }

    static String mailProblem(String address) {
        return MAIL_ADDRESS.matcher(address).matches() ? null : "is no e-mail address";
    }

    static String remoteFolderProblem(String folder) {
        return folder.startsWith("/") ? null : "must start with /";
    }
}
