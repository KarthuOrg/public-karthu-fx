package org.karthu.fx.chat;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * A row of the chat view's list: a message of the room, a line of its history between the messages, a file another
 * device uploads into it, an arriving file, a file the reader sends into it, an upload, or the messages and uploads of
 * a group of files sent together; the list shows the lines, the arriving files and the uploads among the messages
 * by their times. Two rows are equal when they hold the same message, line or file, or the same group.
 */
sealed interface ConversationRow {

    /**
     * A row that may belong to a group of files sent together, a message or an upload, with what a group asks of
     * its members: the file, who sends it, its time and when it was deleted.
     */
    sealed interface Member extends ConversationRow {

        /** The member's file: its message's, null for a message without a file, or the upload. */
        ChatFile file();

        /** Who sends the member: its message's author, or the sender of an upload, the reader. */
        ChatPerson sender();

        /** The member's own time: its message's, or the time the reader sent the upload. */
        Instant time();

        /** When the member's message was deleted; null while it is not, and for an upload, which never is. */
        Instant deletedAt();

        /** Whether the member is a message that is deleted. */
        default boolean deleted() {
            return deletedAt() != null;
        }
    }

    /** The row of a message of the room. */
    record Message(ChatMessage message) implements Member {

        @Override
        public ChatFile file() {
            return message.getFile();
        }

        @Override
        public ChatPerson sender() {
            return message.getAuthor();
        }

        @Override
        public Instant time() {
            return message.getSentAt();
        }

        @Override
        public Instant deletedAt() {
            return message.getDeletedAt();
        }
    }

    /** The row of a line of the room's history, among the messages by its time. */
    record Line(ChatLine line) implements ConversationRow {
    }

    /**
     * The row of a file another device uploads into the room, which is no message yet, among the messages by the time
     * its upload was announced.
     */
    record Arriving(ChatArrivingFile file) implements ConversationRow {
    }

    /** The row of a file the reader sends into the room, which is no message yet, among the messages by its time. */
    record Upload(ChatFile file) implements Member {

        @Override
        public ChatPerson sender() {
            return file.getSender();
        }

        @Override
        public Instant time() {
            return file.getSharedAt();
        }

        @Override
        public Instant deletedAt() {
            return null;
        }
    }

    /**
     * The row of a group of files sent together: every message and upload of the room whose file has a group of
     * this id, in one row where the group's earliest member stands. Two rows of a group are equal when they hold the
     * same group id, whatever members they show, so that the row stays the same row while its members come and go.
     *
     * @param group     the group of the earliest member, whose count the card shows
     * @param sender    who sends the group: the earliest member's author, or the reader for an upload
     * @param time      the earliest member's time: its message's, or for an upload, and a message at its upload's
     *                  place, the time the reader sent it
     * @param members   the group's messages and uploads: the messages the view did not see as uploads first, in the
     *                  room's order, then the uploads and the messages at their uploads' places, by those places
     */
    record Group(ChatFileGroup group, ChatPerson sender, Instant time, List<Member> members)
            implements ConversationRow {

        /**
         * The members that are not deleted, in the members' order: a deleted member keeps the group's place among the
         * rows, but shows no tile and counts for nothing.
         */
        List<Member> present() {
            return members.stream().filter(member -> !member.deleted()).toList();
        }

        /**
         * What the group's files add up to now, for its header. Deleted members count for nothing, but a deleted
         * message was sent.
         *
         * @param own whether the group is the reader's, whose messages count as done for the overall bar
         */
        Totals totals(boolean own) {
            List<Member> present = present();
            int sent = 0;
            boolean sending = false;
            boolean moving = false;
            double done = 0;
            int counted = 0;
            int unsent = 0;
            for (Member member : present) {
                ChatTransfer transfer = member.file().getTransfer();
                boolean upload = member instanceof Upload;
                boolean underWay = TransferStates.underWay(transfer);
                sending |= upload && underWay;
                moving |= underWay;
                if (upload && TransferStates.notSent(transfer)) {
                    unsent++;
                }
                boolean sentFile = !upload || TransferStates.done(transfer);
                if (sentFile) {
                    sent++;
                }
                if (underWay) {
                    done += Math.max(0, TransferStates.moved(transfer));
                    counted++;
                } else if (own && sentFile || TransferStates.done(transfer)) {
                    done++;
                    counted++;
                }
            }
            return new Totals(present, sent, sending, moving, counted == 0 ? 0 : done / counted, unsent,
                    unsent == members.size());
        }

        /**
         * The upload of the group that goes now: the one that moves or waits for the connection, else the one first in
         * the queue; null while none waits or moves.
         */
        ChatFile currentUpload() {
            ChatFile next = null;
            int place = Integer.MAX_VALUE;
            for (Member member : members) {
                if (member instanceof Upload(ChatFile file)) {
                    ChatTransfer transfer = file.getTransfer();
                    if (TransferStates.started(transfer)) {
                        return file;
                    }
                    if (transfer instanceof ChatTransfer.Waiting waiting && waiting.place() < place) {
                        next = file;
                        place = waiting.place();
                    }
                }
            }
            return next;
        }

        /** When the last of the group's deleted messages was deleted; null while none is. */
        Instant lastDeletion() {
            return members.stream().map(Member::deletedAt).filter(Objects::nonNull).max(Comparator.naturalOrder())
                    .orElse(null);
        }

        /** Whether the group holds a message that is not deleted, of an author that passes the test. */
        boolean holdsMessageBy(Predicate<ChatPerson> author) {
            return members.stream().anyMatch(member -> member instanceof Message && !member.deleted()
                    && author.test(member.sender()));
        }

        /** The messages of the group that are not deleted, by their numbers, the first first. */
        List<ChatMessage> messages() {
            return members.stream()
                    .filter(member -> member instanceof Message && !member.deleted())
                    .map(member -> ((Message) member).message())
                    .sorted(Comparator.comparingLong(ChatMessage::getNumber))
                    .toList();
        }

        /**
         * The importance of the group, which one message of it carries for the whole: the first's of its messages that
         * are not deleted that has one, null for none.
         */
        ChatImportance importance() {
            return messages().stream().map(ChatMessage::getImportance).filter(Objects::nonNull).findFirst()
                    .orElse(null);
        }

        /** Whether the other row is of the same group and shows the same, its members among it. */
        boolean showsSame(Group other) {
            return group.equals(other.group) && sender == other.sender && time.equals(other.time)
                    && members.equals(other.members);
        }

        /** Equal to a row of a group of the same id. */
        @Override
        public boolean equals(Object other) {
            return other instanceof Group row && group.id().equals(row.group.id());
        }

        @Override
        public int hashCode() {
            return group.id().hashCode();
        }

        /**
         * What a group's files add up to at one moment, which its header shows.
         *
         * @param present     the members that are not deleted, in the members' order
         * @param sent        the files sent: the messages not deleted and the uploads that are done
         * @param sending     whether an upload of the group waits or moves
         * @param moving      whether a file of the group waits or moves, an upload or a save
         * @param progress    the overall bar, 0 to 1: the files done among those that move, wait or are done, the one
         *                    that moves counting with the part it has done; 0 while none counts
         * @param unsent      the uploads not sent, failed or cancelled
         * @param nothingSent whether every member is an upload not sent, a deleted message counting as sent
         */
        record Totals(List<Member> present, int sent, boolean sending, boolean moving, double progress, int unsent,
                boolean nothingSent) {
        }
    }
}
