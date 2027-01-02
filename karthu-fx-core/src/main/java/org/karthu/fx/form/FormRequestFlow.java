package org.karthu.fx.form;

import org.karthu.fx.form.FormEntry.Held;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * The way of a request of the reader, from the press to the answer: first the fields it needs have to be right, then
 * the application is asked, and then the reader sees what it answered. It decides where each part of an answer stands,
 * at a field or above the buttons.
 */
final class FormRequestFlow {

    private final FormTexts texts;
    private final FormRecord record;
    private final FormCheck check;
    private final FormProblems problems;
    private final ApplicationCall call;
    private final FormFocus focus;
    private final Runnable refresh;
    private final Consumer<List<FormEntry<?>>> goToFirst;
    private final BiConsumer<RequestSnapshot, FormAnswer> answered;

    /**
     * Creates the way of the requests of a form.
     *
     * @param texts     the form's texts
     * @param record    the record the form shows
     * @param check     what is wrong with the fields
     * @param problems  what stands above the buttons
     * @param call      asks the application
     * @param focus     knows where the reader is
     * @param refresh   has the fields show what is wrong with them now
     * @param goToFirst takes the reader to the first of some fields
     * @param answered  gets how the form was as the application was asked, and its answer, once the reader sees it
     */
    FormRequestFlow(FormTexts texts, FormRecord record, FormCheck check, FormProblems problems, ApplicationCall call,
                    FormFocus focus, Runnable refresh, Consumer<List<FormEntry<?>>> goToFirst,
                    BiConsumer<RequestSnapshot, FormAnswer> answered) {
        this.texts = texts;
        this.record = record;
        this.check = check;
        this.problems = problems;
        this.call = call;
        this.focus = focus;
        this.refresh = refresh;
        this.goToFirst = goToFirst;
        this.answered = answered;
    }

    /**
     * Asks the application, or shows the reader what has to be put right first. Does nothing while an answer is
     * awaited.
     *
     * @param request what the reader wants
     * @param done    gets how the form was as the application was asked, and its answer, if that says that it is done
     */
    void ask(FormRequest request, BiConsumer<RequestSnapshot, FormAnswer> done) {
        if (call.isRunning()) {
            return;
        }
        problems.forget();
        check.reveal(request.needs());
        refresh.run();
        List<FormEntry<?>> wrong = check.wrong(request.needs());
        if (!wrong.isEmpty()) {
            problems.list(request.checkFirst(), wrong, request.needs());
            goToFirst.accept(wrong);
            return;
        }
        int shown = record.getNumber();
        call.ask(request, () -> new RequestSnapshot(focus, shown, record.snapshot()), (asked, answer) -> {
            if (answer.isDone()) {
                call.within(() -> {
                    done.accept(asked, answer);
                    return null;
                });
                succeeded(request, answer);
            } else if (!answer.isCancelled()) {
                failed(request, asked, answer);
            }
            answered.accept(asked, answer);
        });
    }

    private void succeeded(FormRequest request, FormAnswer answer) {
        if (!answer.getTexts().isEmpty()) {
            problems.say(FormNotice.Kind.SUCCESS, () -> String.join("\n", answer.getTexts()), List.of());
        } else if (!request.done().get().isBlank()) {
            problems.say(FormNotice.Kind.SUCCESS, request.done(), List.of());
        }
    }

    /**
     * A message stands at its field as long as the field holds what the application was asked about. Where it cannot,
     * the reader still learns of it, among what there is to say about the whole. They are taken to the first field
     * only while they wait, and otherwise find it in what stands above the buttons.
     */
    private void failed(FormRequest request, RequestSnapshot asked, FormAnswer answer) {
        Map<FormEntry<?>, Held> held = asked.getHeld();
        List<String> whole = new ArrayList<>(answer.getTexts());
        List<FormEntry<?>> atTheirFields = new ArrayList<>();
        answer.getMessages().forEach((entry, words) -> {
            String message = words.isEmpty() ? FormTexts.filled(texts.getNotAcceptedText()) : words;
            if (held.containsKey(entry) && entry.isShown() && entry.isSame(held.get(entry))) {
                entry.getMessages().setAnswer(message);
                atTheirFields.add(entry);
            } else {
                whole.add(entry.getLabel() + " " + message);
            }
        });
        refresh.run();
        List<FormEntry<?>> wrong = check.inOrder(atTheirFields);
        if (whole.isEmpty() && !wrong.isEmpty()) {
            problems.list(request.failed(), wrong, atTheirFields::contains);
        } else {
            problems.say(FormNotice.Kind.ERROR, () -> request.failed().get() + " " + reason(whole), wrong);
        }
        if (!wrong.isEmpty() && asked.isReaderWaiting()) {
            goToFirst.accept(wrong);
        }
    }

    /** What is said about the whole, one thing to a line. What has no words, or nothing at all, is said once. */
    private String reason(List<String> whole) {
        String general = FormTexts.filled(texts.getUnexpectedText());
        return whole.isEmpty() ? general : whole.stream().map(line -> line.isEmpty() ? general : line).distinct()
                .collect(Collectors.joining("\n"));
    }
}
