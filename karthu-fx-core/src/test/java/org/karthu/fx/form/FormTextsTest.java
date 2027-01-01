package org.karthu.fx.form;

import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The texts of a form: one object translates every form that shares it, also while they show.
 */
class FormTextsTest {

    private final FormTexts texts = new FormTexts();

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        FormTestSupport.initToolkit();
    }

    @Test
    @DisplayName("a change shows at once in every form that shares the texts")
    void sharedTexts() {
        Form one = new Form(texts);
        Form other = new Form(texts);
        FormEntry<String> host = other.addSection("Server").add("Host", 6, new TextInput());
        FormReader reader = new FormReader(one);
        FormReader otherReader = new FormReader(other);
        assertSame(texts, one.getTexts());

        texts.setSaveText("Speichern");
        texts.setDiscardText("Verwerfen");
        texts.setRequiredLegendText("* Pflichtfeld");
        texts.setNoChangesText("Keine Änderungen");
        texts.setChangedText("Geändert: {0}");
        texts.setNotSavedYetText("Noch nicht gespeichert");

        assertEquals("Speichern", reader.saveButton().getText());
        assertEquals("Verwerfen", reader.discardButton().getText());
        assertEquals("* Pflichtfeld", ((Label) reader.node("form-legend")).getText());
        assertEquals("Keine Änderungen", reader.status());
        host.setValue("one");
        assertEquals("Geändert: Host", otherReader.status());
        one.openNew(() -> { });
        assertEquals("Noch nicht gespeichert", reader.status());
        assertThrows(NullPointerException.class, () -> new Form(null));
    }

    @Test
    @DisplayName("the texts while and after saving, with a time format of the application's; a wrong one is not taken")
    void savingTexts() {
        Form form = new Form(texts);
        FormReader reader = new FormReader(form);
        ZoneId zone = ZoneId.systemDefault();
        Instant time = LocalDateTime.parse("2026-12-24T14:02").atZone(zone).toInstant();
        form.setClock(Clock.fixed(time, zone));
        CompletableFuture<FormAnswer> answer = new CompletableFuture<>();
        form.setOnSave(() -> answer);
        form.openNew(() -> { });

        form.save();
        texts.setSavingText("Wird gespeichert ...");
        assertEquals("Wird gespeichert ...", reader.status());
        assertEquals("Wird gespeichert ...", reader.node("form-progress").getAccessibleText());

        answer.complete(FormAnswer.done());
        texts.setSavedText("Um {0} gespeichert");
        assertEquals("Um 14:02 gespeichert", reader.status());
        texts.setTimeFormatText("HH.mm 'Uhr'");
        assertEquals("Um 14.02 Uhr gespeichert", reader.status());
        texts.setTimeFormatText("no pattern {");
        assertEquals("Um 14:02 gespeichert", reader.status());
    }
}
