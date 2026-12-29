package org.karthu.fx.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The sounds the chat offers and the player that plays them, through their public interface: what an application
 * gets from the library, that every shipped sound is really in the jar, and what a sound refuses to be.
 *
 * <p>No test here produces audio: the files are read as bytes, and the standard player is only asked for.
 */
class ChatSoundTest {

    /** The four bytes every RIFF WAVE file begins with, by the format's own definition. */
    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);

    @Test
    @DisplayName("the library offers eight sounds, each short one followed by its long version, named by the texts")
    void standardSounds() {
        ChatTexts texts = new ChatTexts();

        List<ChatSound> sounds = ChatSound.standard(texts);

        assertEquals(List.of("ping", "ping-long", "bell", "bell-long", "knock", "knock-long", "drop", "drop-long"),
                sounds.stream().map(ChatSound::id).toList());
        assertEquals(List.of(texts.getPingSoundText(), texts.getPingLongSoundText(), texts.getBellSoundText(),
                texts.getBellLongSoundText(), texts.getKnockSoundText(), texts.getKnockLongSoundText(),
                texts.getDropSoundText(), texts.getDropLongSoundText()), sounds.stream().map(ChatSound::name).toList());
        assertEquals(List.of("Ping", "Ping (long)", "Bell", "Bell (long)", "Knock", "Knock (long)", "Drop",
                "Drop (long)"), sounds.stream().map(ChatSound::name).toList());
    }

    @Test
    @DisplayName("a sound takes the name the texts hold when the list is built, not a later one")
    void standardSoundsTakeTheTextsAsTheyAre() {
        ChatTexts texts = new ChatTexts();
        texts.setPingSoundText("Klingeln");

        ChatSound ping = ChatSound.standard(texts).getFirst();

        assertEquals("Klingeln", ping.name());
    }

    @Test
    @DisplayName("every shipped sound is in the jar and is a WAV file of a size that fits a notification")
    void shippedSoundsAreThere() throws IOException {
        for (ChatSound sound : ChatSound.standard(new ChatTexts())) {
            byte[] bytes = bytes(sound);
            int largest = sound.id().endsWith("-long") ? 150_000 : 50_000;
            assertTrue(bytes.length > 1000, sound.id() + " is suspiciously small: " + bytes.length + " bytes");
            assertTrue(bytes.length < largest, sound.id() + " is too large for the jar: " + bytes.length + " bytes");
            assertArrayBegins(RIFF, bytes, sound.id() + " is no RIFF WAVE file");
        }
    }

    @Test
    @DisplayName("a long version plays for about two and a half seconds, several times as long as its short sound")
    void longVersionsPlayLonger() throws IOException {
        List<ChatSound> sounds = ChatSound.standard(new ChatTexts());
        for (int index = 0; index < sounds.size(); index += 2) {
            ChatSound shortSound = sounds.get(index);
            ChatSound longSound = sounds.get(index + 1);
            assertEquals(shortSound.id() + "-long", longSound.id());
            double shortSeconds = seconds(bytes(shortSound));
            double longSeconds = seconds(bytes(longSound));
            assertTrue(shortSeconds < 1.0, shortSound.id() + " plays " + shortSeconds + " s");
            assertTrue(longSeconds > 2.0 && longSeconds < 3.5, longSound.id() + " plays " + longSeconds + " s");
            assertTrue(longSeconds > 3 * shortSeconds, longSound.id() + " is no long version of " + shortSound.id());
        }
    }

    @Test
    @DisplayName("the shipped ring is a WAV file in the jar of about a second, named by the texts, and none of the"
            + " standard sounds")
    void theShippedRing() throws IOException {
        ChatTexts texts = new ChatTexts();

        ChatSound ring = ChatSound.ring(texts);

        assertEquals("ring", ring.id());
        assertEquals("Ring", ring.name());
        texts.setRingSoundText("Telefon");
        assertEquals("Telefon", ChatSound.ring(texts).name());
        byte[] bytes = bytes(ring);
        assertArrayBegins(RIFF, bytes, "the ring is no RIFF WAVE file");
        double seconds = seconds(bytes);
        assertTrue(seconds > 0.8 && seconds < 1.3, "the ring plays " + seconds + " s");
        assertTrue(bytes.length < 80_000, "the ring is too large for the jar: " + bytes.length + " bytes");
        assertFalse(ChatSound.standard(texts).stream().anyMatch(sound -> sound.id().equals("ring")),
                "the ring is a standard sound");
    }

    @Test
    @DisplayName("a player of one method plays a repeated sound once and has nothing to stop")
    void aPlayerOfOneMethodRingsOnce() {
        List<String> played = new ArrayList<>();
        ChatSoundPlayer player = (sound, volume) -> played.add(sound.id() + " at " + volume);
        ChatSound ring = ChatSound.ring(new ChatTexts());

        player.repeat(ring, 0.7, Duration.ofMillis(1500));
        player.stopRepeating();

        assertEquals(List.of("ring at 0.7"), played);
    }

    @Test
    @DisplayName("silence is a choice of its own and is never one of the sounds offered")
    void silenceIsNotOffered() {
        assertEquals("none", ChatSound.NONE.id());
        assertFalse(ChatSound.standard(new ChatTexts()).contains(ChatSound.NONE));
    }

    @Test
    @DisplayName("a sound needs an id, a name and a source, and the id may not be blank")
    void soundRefusesWhatItCannotBe() {
        assertThrows(NullPointerException.class, () -> new ChatSound(null, "Ping", "file:/ping.wav"));
        assertThrows(NullPointerException.class, () -> new ChatSound("ping", null, "file:/ping.wav"));
        assertThrows(NullPointerException.class, () -> new ChatSound("ping", "Ping", null));
        assertThrows(IllegalArgumentException.class, () -> new ChatSound("  ", "Ping", "file:/ping.wav"));
    }

    @Test
    @DisplayName("the library has a standard player, the same one every time")
    void standardPlayer() {
        assertNotNull(ChatSoundPlayer.standard());
        assertSame(ChatSoundPlayer.standard(), ChatSoundPlayer.standard());
    }

    /** The bytes of a shipped sound's file. */
    private static byte[] bytes(ChatSound sound) throws IOException {
        try (InputStream in = URI.create(sound.source()).toURL().openStream()) {
            return in.readAllBytes();
        }
    }

    /**
     * How long a WAV file of the library plays: its data chunk's bytes divided by the bytes a second, both as the
     * header holds them, the byte rate at offset 28 and the data chunk's size at offset 40, little endian.
     */
    private static double seconds(byte[] wav) {
        ByteBuffer header = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        return (double) header.getInt(40) / header.getInt(28);
    }

    /** Asserts that the bytes begin with the expected ones. */
    private static void assertArrayBegins(byte[] expected, byte[] actual, String message) {
        assertTrue(actual.length >= expected.length, message);
        for (int index = 0; index < expected.length; index++) {
            assertEquals(expected[index], actual[index], message);
        }
    }
}
