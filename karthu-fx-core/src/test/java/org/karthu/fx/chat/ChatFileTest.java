package org.karthu.fx.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A file of the chat as the host makes it: alone, or one of a group of files dropped together. */
class ChatFileTest {

    private static final ChatPerson LENA = new ChatPerson("lena", "Lena");
    private static final Instant DROPPED = Instant.parse("2026-12-08T14:00:00Z");

    @Test
    @DisplayName("a file made with a group keeps it; the constructor without one makes a file without a group")
    void group() {
        ChatFileGroup group = new ChatFileGroup("7f3a", 3);

        ChatFile grouped = new ChatFile("Plan.pdf", 1_000, "application/pdf", LENA, DROPPED, group);
        ChatFile alone = new ChatFile("Plan.pdf", 1_000, "application/pdf", LENA, DROPPED);

        assertSame(group, grouped.getGroup());
        assertEquals("Plan.pdf", grouped.getName());
        assertEquals(DROPPED, grouped.getSharedAt());
        assertNull(alone.getGroup());
        assertNull(new ChatFile("Plan.pdf", 1_000, null, LENA, DROPPED, null).getGroup());
    }

    @Test
    @DisplayName("the constructor with a group checks the name, the size, the sender and the time as the one without")
    void checked() {
        ChatFileGroup group = new ChatFileGroup("7f3a", 3);

        assertThrows(NullPointerException.class, () -> new ChatFile(null, 1, null, LENA, DROPPED, group));
        assertThrows(IllegalArgumentException.class, () -> new ChatFile(" ", 1, null, LENA, DROPPED, group));
        assertThrows(IllegalArgumentException.class, () -> new ChatFile("a", -1, null, LENA, DROPPED, group));
        assertThrows(NullPointerException.class, () -> new ChatFile("a", 1, null, null, DROPPED, group));
        assertThrows(NullPointerException.class, () -> new ChatFile("a", 1, null, LENA, null, group));
    }

    @Test
    @DisplayName("the text for logs and tests names the group of a file that has one")
    void text() {
        ChatFile grouped = new ChatFile("Plan.pdf", 1_000, null, LENA, DROPPED, new ChatFileGroup("7f3a", 3));

        assertEquals("ChatFile[Plan.pdf, 1000 bytes, lena, group 7f3a of 3]", grouped.toString());
        assertEquals("ChatFile[Plan.pdf, 1000 bytes, lena]", new ChatFile("Plan.pdf", 1_000, null, LENA,
                DROPPED).toString());
    }
}
