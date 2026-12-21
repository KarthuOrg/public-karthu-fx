package org.karthu.fx.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The group of files the reader dropped together, as an application makes it: an id it chooses and the number of
 * files, checked when it is made, and a value.
 */
class ChatFileGroupTest {

    @Test
    @DisplayName("a group holds the application's id and the number of files dropped together")
    void idAndCount() {
        ChatFileGroup group = new ChatFileGroup("7f3a", 22);

        assertEquals("7f3a", group.id());
        assertEquals(22, group.count());
    }

    @Test
    @DisplayName("a null id is refused with a NullPointerException, a blank id and fewer than two files with an"
            + " IllegalArgumentException")
    void refused() {
        assertThrows(NullPointerException.class, () -> new ChatFileGroup(null, 3));
        assertThrows(IllegalArgumentException.class, () -> new ChatFileGroup("", 3));
        assertThrows(IllegalArgumentException.class, () -> new ChatFileGroup("  ", 3));
        assertThrows(IllegalArgumentException.class, () -> new ChatFileGroup("7f3a", 1));
        assertThrows(IllegalArgumentException.class, () -> new ChatFileGroup("7f3a", 0));
        assertEquals(2, new ChatFileGroup("7f3a", 2).count());
    }

    @Test
    @DisplayName("a group is a value: two groups of the same id and count are equal")
    void value() {
        assertEquals(new ChatFileGroup("7f3a", 3), new ChatFileGroup("7f3a", 3));
        assertEquals(new ChatFileGroup("7f3a", 3).hashCode(), new ChatFileGroup("7f3a", 3).hashCode());
        assertNotEquals(new ChatFileGroup("7f3a", 3), new ChatFileGroup("8e21", 3));
    }
}
