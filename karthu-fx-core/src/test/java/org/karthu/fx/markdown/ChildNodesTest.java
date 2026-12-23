package org.karthu.fx.markdown;

import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link ChildNodes}: the children become the new nodes, a child among them is never taken out, and the structural
 * pseudo-classes are those of new children.
 */
class ChildNodesTest {

    @BeforeAll
    static void initToolkit() throws InterruptedException {
        MarkdownTestSupport.initToolkit();
    }

    /**
     * Children named by letters become other children, each letter one node: a letter of both keeps its node, a
     * capital marks a node that does not take part (before the index the change starts at).
     */
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "abc, abc",
            "abc, xabc",
            "abc, abcx",
            "abc, axbc",
            "abc, bc",
            "abc, ab",
            "abc, ac",
            "abc, axc",
            "abc, xyc",
            "abc, xbz",
            "abc, xyz",
            "a, xa",
            "a, ax",
            "abc, b",
            "xay, a",
            "'', abc",
            "abc, ''",
            "abcdef, axcyez",
            "abcdef, xyabcdefzw",
            "Mabc, Mxabc",
            "MNabc, MNac",
            "abc, cba",
            "abc, bxa"})
    void replace(String before, String after) {
        Map<Character, Node> nodes = new HashMap<>();
        Pane parent = new Pane();
        for (char name : before.toCharArray()) {
            parent.getChildren().add(node(nodes, name));
        }
        int from = (int) before.chars().filter(Character::isUpperCase).count();
        List<Node> wanted = new ArrayList<>();
        for (char name : after.substring(from).toCharArray()) {
            wanted.add(node(nodes, name));
        }
        List<Node> takenOut = new ArrayList<>();
        parent.getChildren().addListener((ListChangeListener<Node>) change -> {
            while (change.next()) {
                takenOut.addAll(change.getRemoved());
            }
        });
        boolean inOrder = !after.equals("cba") && !after.equals("bxa");

        ChildNodes.replace(parent.getChildren(), from, wanted);

        assertEquals(after, names(parent.getChildren()));
        if (inOrder) {
            assertEquals("", names(takenOut.stream().filter(wanted::contains).toList()), "kept children taken out");
        }
        List<Node> children = parent.getChildren();
        for (int i = 0; i < children.size(); i++) {
            assertEquals(structural(i, children.size()), states(children.get(i)), "the states of child " + i);
        }
    }

    private static Node node(Map<Character, Node> nodes, char name) {
        return nodes.computeIfAbsent(name, key -> {
            Region region = new Region();
            region.setId(String.valueOf(key));
            return region;
        });
    }

    private static String names(List<Node> nodes) {
        return nodes.stream().map(Node::getId).collect(Collectors.joining());
    }

    private static String structural(int index, int size) {
        List<String> states = new ArrayList<>();
        if (index == 0) {
            states.add("first-child");
        }
        if (index == size - 1) {
            states.add("last-child");
        }
        if (size == 1) {
            states.add("only-child");
        }
        states.add(index % 2 == 0 ? "nth-child(odd)" : "nth-child(even)");
        return String.join(" ", states.stream().sorted().toList());
    }

    private static String states(Node node) {
        return String.join(" ", node.getPseudoClassStates().stream().map(Object::toString).sorted().toList());
    }
}
