package org.karthu.fx.form;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The way of a request of the reader, from the press to the answer: first the fields it needs have to be right, then
 * the application is asked, and then the reader sees what it answered. It decides where each part of an answer stands,
 * at a field or above the buttons.
 */
final class FormAsking {

    private final FormTexts texts;
    private final FormRecord record;
    private final FormCheck check;
    private final FormProblems problems;
    private final FormCall call;
    private final Runnable refresh;
    private final Consumer<List<FormEntry<?>>> goToFirst;
    private final Consumer<Boolean> answered;

    /**
     * Creates the way of the requests of a form.
     *
     * @param texts    the form's texts
     * @param record   the record the form shows
     * @param check    what is wrong with the fields
     * @param problems what stands above the buttons
     * @param call     asks the application
     * @param refresh  has the fields show what is wrong with them now
     * @param goToFirst takes the reader to the first of some fields
     * @param answered hears whether the application did what it was asked for, once the reader sees its answer
     */
    FormAsking(FormTexts texts, FormRecord record, FormCheck check, FormProblems problems, FormCall call,
               Runnable refresh, Consumer<List<FormEntry<?>>> goToFirst, Consumer<Boolean> answered) {
        this.texts = texts;
        this.record = record;
        this.check = check;
        this.problems = problems;
        this.call = call;
        this.refresh = refresh;
        this.goToFirst = goToFirst;
        this.answered = answered;
    }

    /**
     * Asks the application, or shows the reader what has to be put right first. Does nothing while an answer is
     * awaited.
     *
     * @param request what the reader wants
     * @param done    gets what every entry held as the application was asked, once it answered that it is done
     */
    void ask(FormRequest request, Consumer<Map<FormEntry<?>, Object>> done) {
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
        Map<FormEntry<?>, Object> asked = record.snapshot();
        call.ask(request, answer -> {
            if (answer.isDone()) {
                done.accept(asked);
                succeeded(request, answer);
            } else {
                failed(request, asked, answer);
            }
            answered.accept(answer.isDone());
        });
    }

    private void succeeded(FormRequest request, FormAnswer answer) {
        if (!answer.getText().isBlank()) {
            problems.say(FormNotice.Kind.SUCCESS, answer::getText, List.of());
        } else if (!request.done().get().isBlank()) {
            problems.say(FormNotice.Kind.SUCCESS, request.done(), List.of());
        }
    }

    /**
     * A message stands at its field as long as the field holds what the application was asked about. Where it cannot,
     * the reader still learns of it, among what there is to say about the whole.
     */
    private void failed(FormRequest request, Map<FormEntry<?>, Object> asked, FormAnswer answer) {
        List<String> whole = new ArrayList<>();
        if (!answer.getText().isBlank()) {
            whole.add(answer.getText());
        }
        List<FormEntry<?>> atTheirFields = new ArrayList<>();
        answer.getMessages().forEach((entry, message) -> {
            if (asked.containsKey(entry) && entry.isShown() && entry.isSame(asked.get(entry))) {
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
            Supplier<String> reason = () -> whole.isEmpty()
                    ? FormTexts.filled(texts.getUnexpectedText()) : String.join("\n", whole);
            problems.say(FormNotice.Kind.ERROR, () -> request.failed().get() + " " + reason.get(), wrong);
        }
        if (!wrong.isEmpty()) {
            goToFirst.accept(wrong);
        }
    }
}
