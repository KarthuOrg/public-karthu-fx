package org.karthu.fx.showcase.viewmodel;

/**
 * One thing a user may do: a right in an area of the program.
 *
 * @param area  where
 * @param right what
 */
public record Permission(Area area, Right right) {

    /** An area of the program. */
    public enum Area {

        /** The connections to servers. */
        CONNECTIONS("Connections"),
        /** The texts of the mails. */
        MAIL_TEMPLATES("Mail templates"),
        /** The users, among them what each of them may do. */
        USERS("Users"),
        /** The reports. */
        REPORTS("Reports");

        private final String label;

        Area(String label) {
            this.label = label;
        }

        /** The name of the area as a reader sees it. */
        @Override
        public String toString() {
            return label;
        }
    }

    /** What somebody may do in an area. */
    public enum Right {

        /** See what is there. */
        READ("Read"),
        /** Change it and add to it. */
        WRITE("Write"),
        /** Delete it. */
        DELETE("Delete"),
        /** Decide who may do what there. */
        ADMINISTER("Administer");

        private final String label;

        Right(String label) {
            this.label = label;
        }

        /** The name of the right as a reader sees it. */
        @Override
        public String toString() {
            return label;
        }
    }
}
