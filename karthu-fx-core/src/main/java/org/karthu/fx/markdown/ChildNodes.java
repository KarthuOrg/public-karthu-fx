package org.karthu.fx.markdown;

import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Children of a parent made into a new list of nodes, of which some may be its children already.
 *
 * <p>A node taken out of the scene graph and put back goes through CSS again, its children with it. So a child that
 * is among the new nodes stays where it is, and keeps its style: only the others are removed, and the new nodes are put
 * between them, a node in the place of a removed one where both meet. That needs the children kept in their order
 * among the new nodes, as a new version of a document keeps its blocks; else all children are replaced at once.
 *
 * <p>JavaFX's children list gives the first and the last child their structural pseudo-classes, {@code first-child},
 * {@code last-child} and {@code only-child}, after each change, and takes them from a child it removes. A child that
 * stays while a node is put before it keeps them, though it is no longer the first: so they are taken from the old
 * first and last child here, as a list of new children would never have them.
 */
final class ChildNodes {

    private static final PseudoClass FIRST_CHILD = PseudoClass.getPseudoClass("first-child");
    private static final PseudoClass LAST_CHILD = PseudoClass.getPseudoClass("last-child");
    private static final PseudoClass ONLY_CHILD = PseudoClass.getPseudoClass("only-child");

    private ChildNodes() {
    }

    /**
     * Makes the children from an index on the given nodes, changing only the children that are not among them.
     *
     * @param children the children of a parent
     * @param from     the index of the first child to replace; the ones before it stay
     * @param nodes    the nodes the children from that index on are to be; a node among them may be one of the
     *                 children from that index on, but none of the children before it
     */
    static void replace(ObservableList<Node> children, int from, List<Node> nodes) {
        if (children.size() - from == nodes.size() && same(children, from, nodes)) {
            return;
        }
        Map<Node, Integer> old = new IdentityHashMap<>();
        for (int i = from; i < children.size(); i++) {
            old.put(children.get(i), i);
        }
        if (!keptInOrder(old, nodes)) {
            List<Node> all = new ArrayList<>(children.subList(0, from));
            all.addAll(nodes);
            children.setAll(all);
            return;
        }
        Set<Node> wanted = Collections.newSetFromMap(new IdentityHashMap<>());
        wanted.addAll(nodes);
        Node oldFirst = children.isEmpty() ? null : children.getFirst();
        Node oldLast = children.isEmpty() ? null : children.getLast();
        merge(children, from, nodes, old.keySet(), wanted);
        if (oldFirst != null && (children.isEmpty() || children.getFirst() != oldFirst)) {
            oldFirst.pseudoClassStateChanged(FIRST_CHILD, false);
            oldFirst.pseudoClassStateChanged(ONLY_CHILD, false);
        }
        if (oldLast != null && (children.isEmpty() || children.getLast() != oldLast)) {
            oldLast.pseudoClassStateChanged(LAST_CHILD, false);
            oldLast.pseudoClassStateChanged(ONLY_CHILD, false);
        }
    }

    /**
     * Goes along the children and the nodes together. Where they differ, the children that are not wanted meet the
     * nodes that are no children yet: as many of the one as of the other change places, the rest of the children is
     * removed or the rest of the nodes added.
     *
     * @param old    the children from the index on, before the change
     * @param wanted the nodes
     */
    private static void merge(ObservableList<Node> children, int from, List<Node> nodes, Set<Node> old,
                              Set<Node> wanted) {
        int child = from;
        int node = 0;
        while (child < children.size() || node < nodes.size()) {
            if (child < children.size() && node < nodes.size() && children.get(child) == nodes.get(node)) {
                child++;
                node++;
                continue;
            }
            int removed = child;
            while (removed < children.size() && !wanted.contains(children.get(removed))) {
                removed++;
            }
            int added = node;
            while (added < nodes.size() && !old.contains(nodes.get(added))) {
                added++;
            }
            int pairs = Math.min(removed - child, added - node);
            for (int i = 0; i < pairs; i++) {
                children.set(child + i, nodes.get(node + i));
            }
            child += pairs;
            node += pairs;
            if (removed > child) {
                children.remove(child, removed);
            } else if (added > node) {
                children.addAll(child, nodes.subList(node, added));
                child += added - node;
                node = added;
            }
        }
    }

    /**
     * Whether the children from the index on are the nodes.
     */
    private static boolean same(List<Node> children, int from, List<Node> nodes) {
        for (int i = 0; i < nodes.size(); i++) {
            if (children.get(from + i) != nodes.get(i)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether the children among the nodes come in the nodes in the order they have as children.
     *
     * @param old the children from the index on, by their index
     */
    private static boolean keptInOrder(Map<Node, Integer> old, List<Node> nodes) {
        int last = -1;
        for (Node node : nodes) {
            Integer index = old.get(node);
            if (index != null) {
                if (index < last) {
                    return false;
                }
                last = index;
            }
        }
        return true;
    }
}
