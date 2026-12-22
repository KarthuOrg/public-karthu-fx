package org.karthu.fx.chat;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.stage.Window;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Who is typing in the open room, as the chat view shows it. The writers are the people of the room's
 * {@linkplain ChatRoom#getTyping() list} besides the reader, in the list's order, each once; the personal conversation
 * has none, whatever its list holds. In a group they show as a bubble at the end of the conversation
 * ({@link TypingBubble}), whose coming and going keeps the newest message in view for a reader at the end of the
 * conversation and the place of a reader further up; in a direct conversation the header says <i>typing</i> in place of
 * the other person's presence. It owns the dots of both, which pulse in step on the view's clock while the hint shows
 * to the reader: while the bubble shows on the tab <i>Chat</i> or the header says <i>typing</i>, and the view lies in a
 * scene whose window, if it has one, shows. They rest behind the tab <i>Files</i>, once the view leaves its scene or
 * its window closes, and once the hint goes, so that no timer of the toolkit holds on to a view the host let go.
 *
 * <p>It follows the open room's list, the reader, the writers' display names and the texts through weak listeners, so
 * the model never holds on to it.
 */
final class TypingHint {

    /** How long a phase of the dots' pulse lasts. */
    private static final Duration PULSE = Duration.ofMillis(180);
    /** What cancels no timer: the dots rest. */
    private static final Runnable NO_TIMER = () -> { };

    private final ChatView view;
    private final ChatModel model;
    private final ChatTexts texts;
    private final ConversationScroll scroll;
    private final TypingDots bubbleDots = new TypingDots();
    private final TypingBubble bubble = new TypingBubble(bubbleDots);
    /** The dots beside the header's <i>typing</i>, which the view gives the header. */
    private final TypingDots headerDots = new TypingDots();
    /** Whether the view lies in a scene whose window, if it has one, shows; false while it lies in none. */
    private final ObservableValue<Boolean> inShownScene;
    /** Lets the dots pulse or rest when the view's scene or window, or the tab shown, changes. */
    private final ChangeListener<Boolean> showingListener = (observable, before, now) -> pulse();
    /** Watches the open room's list of writers and the reader. */
    private final Watch roomWatch = new Watch(this::rewatch);
    /** Watches what the hint says: the writers' display names and the texts. */
    private final Watch textWatch = new Watch(this::fill);
    /** The open room; null while none is. */
    private ChatRoom room;
    /** Whether the hint shows in the bubble, a group's writers. */
    private boolean inBubble;
    /** Whether the hint shows in the header, the other person of a direct conversation. */
    private boolean inHeader;
    /** The phase of the dots' pulse. */
    private int phase;
    /** Cancels the next phase of the pulse; {@link #NO_TIMER} while the dots rest. */
    private Runnable nextPulse = NO_TIMER;

    TypingHint(ChatView view, ConversationScroll scroll) {
        this.view = view;
        this.model = view.getModel();
        this.texts = model.getTexts();
        this.scroll = scroll;
        inShownScene = view.sceneProperty()
                .flatMap(scene -> scene.windowProperty().flatMap(Window::showingProperty).orElse(true))
                .orElse(false);
        inShownScene.addListener(showingListener);
        view.tabs().filesShownProperty().addListener(showingListener);
    }

    /** The bubble of a group's writers, which the view puts between the conversation and the input. */
    TypingBubble bubble() {
        return bubble;
    }

    /** The dots of the header's <i>typing</i>, which the view gives the header. */
    TypingDots headerDots() {
        return headerDots;
    }

    /** Shows who is typing in another room, or in none. */
    void show(ChatRoom room) {
        roomWatch.clear();
        this.room = room;
        if (room != null) {
            roomWatch.list(room.getTyping());
            roomWatch.values(model.meProperty());
        }
        rewatch();
    }

    /** Watches what the hint says of the writers, after the list or the reader changed, and shows it. */
    private void rewatch() {
        textWatch.clear();
        List<ChatPerson> writers = writers();
        for (ChatPerson writer : writers.subList(0, Math.min(writers.size(), TypingBubble.MOST_AVATARS))) {
            textWatch.values(writer.displayNameProperty());
        }
        textWatch.values(texts.typingOneTextProperty(), texts.typingTwoTextProperty(),
                texts.typingThreeTextProperty(), texts.typingSeveralTextProperty(), texts.typingTextProperty());
        fill();
    }

    /**
     * The people writing in the open room besides the reader, in the list's order, each once by its id, should the host
     * put a person in twice; none in the personal one.
     */
    private List<ChatPerson> writers() {
        if (room == null || room.getKind() == ChatRoomKind.PERSONAL) {
            return List.of();
        }
        Set<String> ids = new HashSet<>();
        return room.getTyping().stream()
                .filter(person -> !model.isReader(person) && ids.add(person.getId()))
                .toList();
    }

    /**
     * Shows the writers where the room's kind puts them, a group's in the bubble, a direct conversation's other person
     * in the header, and lets the dots pulse while they show.
     */
    private void fill() {
        List<ChatPerson> writers = writers();
        inBubble = room != null && room.getKind() == ChatRoomKind.GROUP && !writers.isEmpty();
        inHeader = room != null && room.getKind() == ChatRoomKind.DIRECT && !writers.isEmpty();
        if (inBubble != bubble.isVisible()) {
            scroll.heightChanges();
        }
        bubble.show(inBubble ? writers : List.of(), said(writers));
        view.header().showTyping(inHeader ? texts.getTypingText() : null);
        pulse();
    }

    /** What the bubble says of the writers: their names, up to three, else that several people type. */
    private String said(List<ChatPerson> writers) {
        return switch (writers.size()) {
            case 0 -> null;
            case 1 -> ChatFormat.fill(texts.getTypingOneText(), writers.get(0).getDisplayName());
            case 2 -> ChatFormat.fill(texts.getTypingTwoText(), writers.get(0).getDisplayName(),
                    writers.get(1).getDisplayName());
            case 3 -> ChatFormat.fill(texts.getTypingThreeText(), writers.get(0).getDisplayName(),
                    writers.get(1).getDisplayName(), writers.get(2).getDisplayName());
            default -> texts.getTypingSeveralText();
        };
    }

    /**
     * Lets the dots pulse while the hint shows to the reader, the bubble on the tab <i>Chat</i> or the header's
     * <i>typing</i>, in a scene whose window shows; puts them to rest at their first phase otherwise.
     */
    private void pulse() {
        boolean shows = (inBubble && !view.tabs().filesShown() || inHeader) && inShownScene.getValue();
        if (shows && nextPulse == NO_TIMER) {
            nextPulse = view.clock().after(PULSE, this::nextPhase);
        } else if (!shows && nextPulse != NO_TIMER) {
            nextPulse.run();
            nextPulse = NO_TIMER;
            showPhase(0);
        }
    }

    /** The next phase of the pulse, and the one after it planned. */
    private void nextPhase() {
        showPhase((phase + 1) % TypingDots.PHASES);
        nextPulse = view.clock().after(PULSE, this::nextPhase);
    }

    /** Shows a phase of the pulse in both sets of dots, so that they pulse in step. */
    private void showPhase(int phase) {
        this.phase = phase;
        bubbleDots.pulse(phase);
        headerDots.pulse(phase);
    }
}
