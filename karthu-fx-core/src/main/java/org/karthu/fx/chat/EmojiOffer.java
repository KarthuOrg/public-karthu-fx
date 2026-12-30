package org.karthu.fx.chat;

import org.karthu.fx.markdown.emoji.Emoji;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The emojis the emoji picker offers, in its order, and how many of them on top are recently used ones: what the list
 * shows when it opens, and what the search narrows it to. The thin line stands under the last recently used emoji
 * while others follow. Besides, the rules of the recently used emojis that need no list on the screen: their order on
 * top, the search's matching, and the model's list after an insert; and an emoji's name in colons, as it is typed.
 *
 * @param emojis the emojis, in the list's order, the recently used first
 * @param recent how many of the emojis on top are recently used ones
 */
record EmojiOffer(List<Emoji> emojis, int recent) {

    /** How many recently used emojis stand on top of the list at most, and the model's list keeps. */
    static final int RECENT = 8;

    /** An offer of no emoji, before the list first opens. */
    static final EmojiOffer NONE = new EmojiOffer(List.of(), 0);

    EmojiOffer {
        emojis = List.copyOf(emojis);
    }

    /**
     * The offer of an emoji set: the emojis of the recently used characters that the set holds, in their order, each
     * once, at most {@value #RECENT}, then the set's others in the set's order. A character the set does not hold
     * offers nothing.
     *
     * @param set          the emoji set, in its order
     * @param recentlyUsed the characters of the recently used emojis, the latest first
     * @return the offer
     */
    static EmojiOffer of(List<Emoji> set, List<String> recentlyUsed) {
        Map<String, Emoji> byCharacter = new HashMap<>();
        for (Emoji emoji : set) {
            byCharacter.put(emoji.character(), emoji);
        }
        List<Emoji> order = new ArrayList<>(set.size());
        for (String character : recentlyUsed) {
            Emoji emoji = byCharacter.get(character);
            if (emoji != null && !order.contains(emoji)) {
                order.add(emoji);
                if (order.size() == RECENT) {
                    break;
                }
            }
        }
        int recent = order.size();
        for (Emoji emoji : set) {
            if (!order.subList(0, recent).contains(emoji)) {
                order.add(emoji);
            }
        }
        return new EmojiOffer(order, recent);
    }

    /**
     * The emojis of this offer a search finds, in their order, the recently used among them still on top: those one of
     * whose names, or one of whose smileys, contains the search's trimmed text, case ignored. A name counts with its
     * colons, so that {@code :roc} and {@code rocket:} find <i>rocket</i>. An empty search finds all.
     *
     * @param search the search field's text
     * @return the hits
     */
    EmojiOffer narrowedTo(String search) {
        String searched = search.strip().toLowerCase(Locale.ROOT);
        List<Emoji> hits = new ArrayList<>();
        int recentHits = 0;
        for (int i = 0; i < emojis.size(); i++) {
            if (matches(emojis.get(i), searched)) {
                hits.add(emojis.get(i));
                if (i < recent) {
                    recentHits++;
                }
            }
        }
        return new EmojiOffer(hits, recentHits);
    }

    /**
     * Whether the offer has a thin line under its recently used emojis: while there are some and others follow.
     *
     * @return true while it has the line
     */
    boolean hasLine() {
        return recent > 0 && recent < emojis.size();
    }

    /**
     * Whether the thin line stands under the emoji of an index: the last recently used one while others follow.
     *
     * @param index the index of an emoji of the offer
     * @return true for the emoji with the line under it
     */
    boolean lineUnder(int index) {
        return hasLine() && index == recent - 1;
    }

    /**
     * The recently used characters after the reader inserted an emoji: its character in front, out of its places
     * further back, at most {@value #RECENT}. For the one in front already that is the list itself, cut to its first
     * {@value #RECENT}. A character the set does not hold keeps its place among the others.
     *
     * @param character    the inserted emoji's character
     * @param recentlyUsed the characters of the recently used emojis before, the latest first
     * @return the characters after
     */
    static List<String> remembered(String character, List<String> recentlyUsed) {
        List<String> remembered = new ArrayList<>(RECENT);
        remembered.add(character);
        for (String used : recentlyUsed) {
            if (remembered.size() == RECENT) {
                break;
            }
            if (!used.equals(character)) {
                remembered.add(used);
            }
        }
        return remembered;
    }

    /**
     * An emoji's name in colons, as it is typed in a message and as the picker's rows and its search take it:
     * {@code :rocket:}.
     *
     * @param name the name
     * @return the name in colons
     */
    static String colonForm(String name) {
        return ":" + name + ":";
    }

    /**
     * Whether one of an emoji's names in colons, or one of its smileys, contains the search, in lower case.
     */
    private static boolean matches(Emoji emoji, String searched) {
        for (String name : emoji.names()) {
            if (colonForm(name).toLowerCase(Locale.ROOT).contains(searched)) {
                return true;
            }
        }
        for (String smiley : emoji.typedForms()) {
            if (smiley.toLowerCase(Locale.ROOT).contains(searched)) {
                return true;
            }
        }
        return false;
    }
}
