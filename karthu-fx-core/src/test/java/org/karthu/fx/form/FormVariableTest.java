package org.karthu.fx.form;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A variable an application gives to a form: its name, what it holds and its current value, which a secret never has.
 */
class FormVariableTest {

    @Test
    @DisplayName("a variable has a name, a type and a current value, or none where nobody knows it")
    void variable() {
        FormVariable host = new FormVariable("mail.host", FormVariableType.TEXT, "smtp.example.org");
        assertEquals("mail.host", host.name());
        assertEquals(FormVariableType.TEXT, host.type());
        assertEquals("smtp.example.org", host.value());
        assertNull(new FormVariable("run.id", FormVariableType.NUMBER).value());
        assertEquals("", new FormVariable("mail.footer", FormVariableType.TEXT, "").value(), "empty is known");
    }

    @Test
    @DisplayName("a secret with a value is refused, an empty one too, and nobody reads the value in the refusal")
    void secret() {
        assertNull(new FormVariable("mail.password", FormVariableType.SECRET).value());
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                () -> new FormVariable("mail.password", FormVariableType.SECRET, "hunter2"));
        assertTrue(refused.getMessage().contains("mail.password"), refused.getMessage());
        assertFalse(refused.toString().contains("hunter2"), refused.toString());
        assertNull(refused.getCause());
        assertThrows(IllegalArgumentException.class, () -> new FormVariable("empty", FormVariableType.SECRET, ""));
    }

    @Test
    @DisplayName("a variable without a name or a type is refused")
    void incomplete() {
        assertThrows(NullPointerException.class, () -> new FormVariable(null, FormVariableType.TEXT));
        assertThrows(NullPointerException.class, () -> new FormVariable("mail.host", null));
        assertThrows(IllegalArgumentException.class, () -> new FormVariable(" ", FormVariableType.TEXT));
    }
}
