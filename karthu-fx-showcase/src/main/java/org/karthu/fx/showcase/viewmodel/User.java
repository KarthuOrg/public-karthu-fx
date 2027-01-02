package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.showcase.viewmodel.Permission.Area;
import org.karthu.fx.showcase.viewmodel.Permission.Right;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A user's record of the form's page: who the person is, how they sign in and what they may do. A text that is empty
 * says nothing, and so does a day that is null.
 *
 * @param person        who it is
 * @param account       how the person signs in
 * @param role          what the permissions come from
 * @param permissions   what the person may do
 * @param groups        whose records the person sees, those of the first at the start
 * @param notifications what the person hears by mail
 */
public record User(Person person, Account account, Role role, Set<Permission> permissions, List<String> groups,
                   Notifications notifications) implements NamedRecord {

    /**
     * Who it is.
     *
     * @param firstName the first name
     * @param lastName  the last name
     * @param mail      the e-mail address
     * @param language  the language of the program
     */
    public record Person(String firstName, String lastName, String mail, String language) {
    }

    /**
     * How the person signs in.
     *
     * @param userName  the name the person signs in with, which no other user has
     * @param password  a password the server is to take, empty to leave it as it is; the server never gives it out
     * @param maySignIn whether the person gets in at all
     * @param from      the first day, null for at once
     * @param until     the last day, null for without an end
     */
    public record Account(String userName, String password, boolean maySignIn, LocalDate from, LocalDate until) {

        /** Returns the account as the server gives it out. */
        Account withoutPassword() {
            return new Account(userName, "", maySignIn, from, until);
        }

        @Override
        public String toString() {
            // Without the password, as an application's record would be written to a log.
            return userName;
        }
    }

    /**
     * What the person hears by mail.
     *
     * @param failedTransfers of every transfer that failed
     * @param weeklyReport    a report every Monday
     * @param otherMail       the address for it, empty for the person's own
     */
    public record Notifications(boolean failedTransfers, boolean weeklyReport, String otherMail) {
    }

    /** A usual set of permissions with a name. */
    public enum Role {

        /** Sees everything but the users. */
        VIEWER("Viewer", permission -> permission.right() == Right.READ && permission.area() != Area.USERS),
        /** Does everything but what is about the users. */
        EDITOR("Editor", permission -> permission.right() != Right.ADMINISTER && permission.area() != Area.USERS),
        /** Does everything. */
        ADMINISTRATOR("Administrator", permission -> true),
        /** Whatever was ticked one by one. */
        CUSTOM("Custom", permission -> false);

        private final String label;
        private final Set<Permission> permissions;

        Role(String label, Predicate<Permission> permits) {
            this.label = label;
            permissions = Arrays.stream(Area.values())
                    .flatMap(area -> Arrays.stream(Right.values()).map(right -> new Permission(area, right)))
                    .filter(permits)
                    .collect(Collectors.toUnmodifiableSet());
        }

        /** Returns what the role permits; nothing for {@link #CUSTOM}, which says nothing about it. */
        Set<Permission> getPermissions() {
            return permissions;
        }

        /** Returns the role that permits exactly this, {@link #CUSTOM} where none does. */
        static Role of(Set<Permission> permissions) {
            return Stream.of(VIEWER, EDITOR, ADMINISTRATOR)
                    .filter(role -> role.permissions.equals(permissions))
                    .findFirst().orElse(CUSTOM);
        }

        /** The name of the role as a reader sees it. */
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * Returns how the person is called in lists.
     *
     * @return the first and the last name
     */
    @Override
    public String name() {
        return person.firstName() + " " + person.lastName();
    }

    /** Returns the user as the server gives it out, without the password. */
    User withoutPassword() {
        return new User(person, account.withoutPassword(), role, permissions, groups, notifications);
    }
}
