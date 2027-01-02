package org.karthu.fx.showcase.viewmodel;

import org.karthu.fx.form.FormEntry;
import org.karthu.fx.form.FormVariable;
import org.karthu.fx.form.FormVariableType;

import java.util.List;

/**
 * The variables of the form's page, as an application has them for each environment it runs in. The values are made
 * up, and a secret has none.
 */
final class SampleVariables {

    /** All of them, in the order a field offers them. */
    static final List<FormVariable> ALL = List.of(
            new FormVariable("archive.host", FormVariableType.TEXT, "archive.example.org"),
            new FormVariable("north.host", FormVariableType.TEXT, "sftp.supplier-north.example"),
            // No host but an address, as somebody types it by mistake.
            new FormVariable("test.host", FormVariableType.TEXT, "sftp://test.example.org"),
            new FormVariable("mail.host", FormVariableType.TEXT, "smtp.example.org"),
            new FormVariable("job.user", FormVariableType.TEXT, "karthu-import"),
            new FormVariable("data.folder", FormVariableType.TEXT, "data/in"),
            new FormVariable("sftp.port", FormVariableType.NUMBER, "22"),
            new FormVariable("test.port", FormVariableType.NUMBER, "2222"),
            new FormVariable("job.timeout", FormVariableType.NUMBER, "60"),
            new FormVariable("archive.password", FormVariableType.SECRET),
            new FormVariable("north.password", FormVariableType.SECRET),
            new FormVariable("mail.password", FormVariableType.SECRET),
            new FormVariable("every.night", FormVariableType.SCHEDULE, "0 2 * * *"),
            new FormVariable("working.days", FormVariableType.SCHEDULE, "0 6 * * 1-5"));

    private SampleVariables() {
    }

    /** Returns what a field comes to when it is used now: what was typed, or else what its variable holds. */
    static String currentValueOf(FormEntry<String> entry) {
        return ALL.stream().filter(variable -> variable.name().equals(entry.getVariable())).findFirst()
                .map(FormVariable::value).orElseGet(entry::getValue);
    }
}
