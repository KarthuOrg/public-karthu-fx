/**
 * Form inputs that look and behave alike.
 *
 * <p>Every input implements one contract, {@link org.karthu.fx.form.FormInput}: its node, its value, its
 * {@linkplain org.karthu.fx.form.FieldBinding binding} to a variable, read-only, its
 * {@linkplain org.karthu.fx.form.FieldState state} and the messages it reports itself. Every input but the switch and
 * a control of the application's own sits in the same shell, {@link org.karthu.fx.form.FieldShell}, one border around
 * its content, or in the shell's single-line form, {@link org.karthu.fx.form.FieldFrame}.
 *
 * <p>The inputs: {@link org.karthu.fx.form.TextInput}, {@link org.karthu.fx.form.PasswordInput},
 * {@link org.karthu.fx.form.NumberInput}, {@link org.karthu.fx.form.ComboInput},
 * {@link org.karthu.fx.form.EditableComboInput}, {@link org.karthu.fx.form.TextAreaInput},
 * {@link org.karthu.fx.form.PathInput}, {@link org.karthu.fx.form.DateInput},
 * {@link org.karthu.fx.form.CronInput} and {@link org.karthu.fx.form.SwitchInput}. A
 * {@link org.karthu.fx.form.NodeInput} makes an input of any other control. A
 * {@link org.karthu.fx.form.FormField} is the row of a form: the label, the input and the
 * {@linkplain org.karthu.fx.form.FieldMessage messages} under it. In the same shell there are a search field,
 * {@link org.karthu.fx.form.SearchInput}, and one with a popup of suggestions,
 * {@link org.karthu.fx.form.SuggestionInput}.
 *
 * <p>A {@link org.karthu.fx.form.Form} is a whole form for one record: {@linkplain org.karthu.fx.form.FormSection
 * sections} of fields, each an {@linkplain org.karthu.fx.form.FormEntry entry} with a typed value, what of them was
 * changed and what is wrong, and a footer that saves and discards. A field can take its value from a
 * {@linkplain org.karthu.fx.form.FormVariable variable} of the application. Where one page does not take them all, the
 * sections stand on {@linkplain org.karthu.fx.form.FormTab tabs}. A {@link org.karthu.fx.form.FormDialog} shows a form
 * in a window of its own.
 *
 * <p>The style classes and pseudo-classes each type documents are a public contract. Like all JavaFX controls, the
 * inputs are used on the JavaFX Application Thread only.
 */
package org.karthu.fx.form;
