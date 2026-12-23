package org.karthu.fx.chat;

import java.net.URL;
import java.util.List;
import java.util.Objects;

/**
 * A sound the chat plays when a message arrives: an id the host stores, a name the reader picks it by, and the source
 * a {@link ChatSoundPlayer} plays. The library ships eight of them ({@link #standard(ChatTexts)}), and a host that
 * has a sound of its own builds one from its own file:
 * <pre>{@code
 * new ChatSound("fanfare", "Fanfare", getClass().getResource("fanfare.wav").toExternalForm());
 * }</pre>
 *
 * <p>The source is whatever the player understands, a URL as text for the standard player. The id is what a host
 * writes into its settings and reads back: it stays while a name is translated, so keep it as it is once a reader
 * could have chosen the sound.
 *
 * <p>{@link #NONE} is the reader's own choice that a room stays silent, which no list of sounds holds.
 *
 * @param id     what the host stores the choice as, such as {@code "ping"}, not blank
 * @param name   what the reader reads in the dialog of a room's settings, such as <i>Ping</i>
 * @param source what the player plays, the file's URL as text for the standard player
 * @since 1.1.0-RC3
 */
public record ChatSound(String id, String name, String source) {

    /**
     * The reader's choice that a room stays silent, which no list of sounds holds. Its name is empty: the dialog of a
     * room's settings shows it under a text of its own, never under a name of this sound.
     *
     * @since 1.1.0-RC3
     */
    public static final ChatSound NONE = new ChatSound("none", "", "");

    /**
     * Creates a sound.
     *
     * @param id     what the host stores the choice as, such as {@code "ping"}, not blank
     * @param name   what the reader reads in the dialog of a room's settings, such as <i>Ping</i>
     * @param source what the player plays, the file's URL as text for the standard player
     * @throws NullPointerException     if the id, the name or the source is null
     * @throws IllegalArgumentException if the id is blank
     * @since 1.1.0-RC3
     */
    public ChatSound {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(source, "source");
        if (id.isBlank()) {
            throw new IllegalArgumentException("The id of a sound may not be blank.");
        }
    }

    /**
     * The eight sounds the library ships, in the order a reader sees them: <i>ping</i>, <i>bell</i>, <i>knock</i> and
     * <i>drop</i>, each followed by its long version, whose id ends in {@code -long}. A short sound is a WAV file of a
     * few kilobytes that rings for well under a second. Its long version rings it twice in a row, three times a second
     * apart, for about two and a half seconds, like a telephone, for a reader who would miss one short sound. All of
     * them lie in the library's own jar. <i>Ping</i> comes first, so it rings for a room whose reader chose no sound.
     * Each takes its name from the texts as they stand now, so build the list again when the reader's language
     * changes.
     *
     * @param texts the texts the names come from
     * @return the eight sounds, in their order, as a list that cannot be changed
     * @throws NullPointerException if the texts are null
     * @throws IllegalStateException if a sound is missing from the library's own jar
     * @since 1.1.0-RC3
     */
    public static List<ChatSound> standard(ChatTexts texts) {
        Objects.requireNonNull(texts, "texts");
        return List.of(shipped("ping", texts.getPingSoundText()), shipped("ping-long", texts.getPingLongSoundText()),
                shipped("bell", texts.getBellSoundText()), shipped("bell-long", texts.getBellLongSoundText()),
                shipped("knock", texts.getKnockSoundText()), shipped("knock-long", texts.getKnockLongSoundText()),
                shipped("drop", texts.getDropSoundText()), shipped("drop-long", texts.getDropLongSoundText()));
    }

    /** Builds a sound of the library's own jar, whose file is {@code sounds/<id>.wav} beside this class. */
    private static ChatSound shipped(String id, String name) {
        URL file = ChatSound.class.getResource("sounds/" + id + ".wav");
        if (file == null) {
            throw new IllegalStateException("The sound " + id + " is missing from the library.");
        }
        return new ChatSound(id, name, file.toExternalForm());
    }
}
