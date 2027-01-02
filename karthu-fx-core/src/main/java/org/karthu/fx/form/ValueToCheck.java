package org.karthu.fx.form;

import java.util.List;

/**
 * What the rules of an entry are asked about: what its input holds, or what it would hold with the value its variable
 * has now.
 *
 * @param value      the typed value, null for nothing in a type of its own and for what cannot be read
 * @param unreadable why it cannot be read as the entry's type, null where it can
 * @param missing    whether the input still has to be filled in where that is asked for
 * @param errors     what the input itself finds wrong with it
 * @param warnings   what the input itself finds unusual about it
 * @param <T>        the type of the entry's value
 */
record ValueToCheck<T>(T value, IllegalArgumentException unreadable, boolean missing, List<String> errors,
                       List<String> warnings) {

    /** Something that cannot be read as the entry's type. */
    static <T> ValueToCheck<T> unreadable(IllegalArgumentException why) {
        return new ValueToCheck<>(null, why, false, List.of(), List.of());
    }
}
