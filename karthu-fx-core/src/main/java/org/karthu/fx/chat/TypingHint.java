package org.karthu.fx.chat;

import java.time.Duration;
import java.util.List;

/**
 * Who is typing in the open room, as the chat view shows it. The writers are the people of the room's
 * {@linkplain ChatRoom#getTyping() list} besides the reader, in the list's order; the personal conversation has none,
 * whatever its list holds. In a group they show as a bubble at the end of the conversation ({@link TypingBubble}),
 * whose coming and going keeps the newest message in view for a reader at the end of the conversation and the place of
 * a reader further up; in a direct conversation the header says <i>typing</i> in place of the other person's presence.
 * The dots of both pulse in step on the view's clock while the hint shows, and stop when it goes.
 *
 * <p>It follows the open room's list, the reader, the writers' display names and the texts through weak listeners, so
 * the model never holds on to it.
 */
final class TypingHint {

    /** How long a phase of the dots' pulse lasts. */
    private static final Duration PULSE = Duration.ofMillis(180);

    private final ChatView view;
    private final ChatModel model;
    private final ChatTexts texts;
    private final ConversationScroll scroll;
    private final ChatHeader header;
    private final TypingDots bubbleDots = new TypingDots();
    private final TypingBubble bubble = new TypingBubble(bubbleDots);
    /** Watches the open room's list of writers and the reader. */
    private final Watch roomWatch = new Watch(this::rewatch);
    /** Watches what the hint says: the writers' display names and the texts. */
    private final Watch textWatch = new Watch(this::fill);
    /** The open room; null while none is. */
    private ChatRoom room;
    /** The phase of the dots' pulse. */
    private int phase;
    /** Cancels the next phase of the pulse; null while the dots rest. */
    private Runnable nextPulse;

    TypingHint(ChatView view, ConversationScroll scroll, ChatHeader header) {
        this.view = view;
        this.model = view.getModel();
        this.texts = model.getTexts();
        this.scroll = scroll;
        this.header = header;
    }

    /** The bubble of a group's writers, which the view puts between the conversation and the input. */
    TypingBubble bubble() {
        return bubble;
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

    /** The people writing in the open room besides the reader, in the list's order; none in the personal one. */
    private List<ChatPerson> writers() {
        if (room == null || room.getKind() == ChatRoomKind.PERSONAL) {
            return List.of();
        }
        return room.getTyping().stream().filter(person -> !model.isReader(person)).toList();
    }

    /**
     * Shows the writers where the room's kind puts them, a group's in the bubble, a direct conversation's other person
     * in the header, and lets the dots pulse while they show.
     */
    private void fill() {
        List<ChatPerson> writers = writers();
        boolean inBubble = room != null && room.getKind() == ChatRoomKind.GROUP && !writers.isEmpty();
        boolean inHeader = room != null && room.getKind() == ChatRoomKind.DIRECT && !writers.isEmpty();
        if (inBubble != bubble.isVisible()) {
            scroll.heightChanges();
        }
        bubble.show(inBubble ? writers : List.of(), said(writers));
        header.showTyping(inHeader ? texts.getTypingText() : null);
        pulse(inBubble || inHeader);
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

    /** Lets the dots pulse while the hint shows, and puts them to rest when it goes. */
    private void pulse(boolean shows) {
        if (shows && nextPulse == null) {
            nextPulse = view.clock().after(PULSE, this::nextPhase);
        } else if (!shows && nextPulse != null) {
            nextPulse.run();
            nextPulse = null;
            phase = 0;
            bubbleDots.pulse(phase);
            header.typingDots().pulse(phase);
        }
    }

    /** The next phase of the pulse, and the one after it planned. */
    private void nextPhase() {
        phase = (phase + 1) % TypingDots.PHASES;
        bubbleDots.pulse(phase);
        header.typingDots().pulse(phase);
        nextPulse = view.clock().after(PULSE, this::nextPhase);
    }
}
