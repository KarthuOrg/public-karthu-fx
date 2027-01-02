package org.karthu.fx.form;

import java.util.concurrent.CompletionStage;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Something the reader wants of the application, such as to save the record: whom the form asks, for which fields, and
 * the words that go with it. The words are asked again whenever they show, since the application may change its texts.
 *
 * @param stores     whether it stores the record
 * @param handler    the application's handler
 * @param needs      the fields that have to be right before the application is asked
 * @param running    what the status says while the application is asked
 * @param checkFirst what stands before the fields that have to be put right first
 * @param failed     what stands before the reason when the application says that it failed
 * @param done       what to say once it is done and the application says nothing itself, empty for nothing
 */
record FormRequest(boolean stores, Supplier<CompletionStage<FormAnswer>> handler, Predicate<FormEntry<?>> needs,
                   Supplier<String> running, Supplier<String> checkFirst, Supplier<String> failed,
                   Supplier<String> done) {

    /** Returns the request to store the record, which needs every field. That it is done shows in the status. */
    static FormRequest save(FormTexts texts, Supplier<CompletionStage<FormAnswer>> handler) {
        return new FormRequest(true, handler, entry -> true,
                () -> FormTexts.filled(texts.getSavingText()),
                () -> FormTexts.filled(texts.getPleaseCheckText()),
                () -> FormTexts.filled(texts.getSaveFailedText()),
                () -> "");
    }

    /**
     * Returns the request to run an action.
     *
     * @param texts   the form's texts
     * @param name    names the action in them
     * @param handler the application's handler
     * @param needs   the fields that have to be right first
     */
    static FormRequest action(FormTexts texts, Supplier<String> name, Supplier<CompletionStage<FormAnswer>> handler,
                              Predicate<FormEntry<?>> needs) {
        return new FormRequest(false, handler, needs,
                () -> FormTexts.filled(texts.getActionRunningText(), name.get()),
                () -> FormTexts.filled(texts.getActionCheckText(), name.get()),
                () -> FormTexts.filled(texts.getActionFailedText(), name.get()),
                () -> FormTexts.filled(texts.getActionDoneText(), name.get()));
    }
}
