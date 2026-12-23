/**
 * NeighborGraph - TASK 2: which words come right before and right after a word?
 *
 * This is an "adjacency list" graph:
 *   - every unique word is a node (stored in our HashTable, so we can find it fast)
 *   - each node has TWO linked lists of edges:
 *        "after"  list: words that directly follow it, with a count
 *        "before" list: words that directly come before it, with a count
 *
 * Example: for "dark night" appearing 12 times, the node for "dark" has the edge
 * night -> 12 in its "after" list, and the node for "night" has dark -> 12 in its "before" list.
 *
 * Building: for every pair of neighbouring words (a, b) we add 1 to a's "after" edge to b
 * and to b's "before" edge to a. To update an edge we walk the list of that word.
 *
 * Time:  build O(N * d) where d = how many different neighbours the word has (the list we walk).
 *        d is small for most words, but big for words like "the" (worst case O(N * U)).
 *        getNeighbors: O(L + d log d) (find the word, then sort its edges).
 * Space: O(E) where E = number of different word pairs (at most N)
 *
 * Note: we treat the book as one long stream of words, so the last word of a sentence
 * counts as a neighbour of the first word of the next one (punctuation is removed).
 */
public class NeighborGraph {

    /** One edge in a linked list: a neighbour word and how many times the pair was seen. */
    private static final class Edge {
        final String word;
        int count;
        Edge next;

        Edge(String word, Edge next) {
            this.word = word;
            this.count = 1;
            this.next = next;
        }
    }

    /** The two edge lists of one word. */
    private static final class Node {
        Edge afterHead;
        Edge beforeHead;
    }

    /** What getNeighbors() returns. */
    public static final class Result {
        public final boolean found;                  // false if the word is not in the book
        public final DynamicArray<WordCount> before; // words that come right before, most common first
        public final DynamicArray<WordCount> after;  // words that come right after, most common first

        Result(boolean found, DynamicArray<WordCount> before, DynamicArray<WordCount> after) {
            this.found = found;
            this.before = before;
            this.after = after;
        }
    }

    private final HashTable<Node> nodes = new HashTable<Node>();
    private int edgeCount = 0;

    public void build(DynamicArray<String> tokens) {
        for (int i = 0; i < tokens.size(); i++) {
            String current = tokens.get(i);
            Node n = nodeFor(current);                 // makes sure every word has a node, even a single-word book
            if (i + 1 < tokens.size()) {
                String next = tokens.get(i + 1);
                n.afterHead = addOrIncrease(n.afterHead, next);
                Node m = nodeFor(next);
                m.beforeHead = addOrIncrease(m.beforeHead, current);
            }
        }
    }

    private Node nodeFor(String word) {
        Node n = nodes.get(word);
        if (n == null) {
            n = new Node();
            nodes.put(word, n);
        }
        return n;
    }

    /** Walk the list; if the word is there add 1, otherwise add a new edge at the front. Returns the (maybe new) head. */
    private Edge addOrIncrease(Edge head, String word) {
        for (Edge e = head; e != null; e = e.next) {
            if (e.word.equals(word)) {
                e.count++;
                return head;
            }
        }
        edgeCount++;
        return new Edge(word, head);
    }

    public Result getNeighbors(String word) {
        Node n = nodes.get(Tokenizer.normalizeWord(word));
        if (n == null) {
            return new Result(false, new DynamicArray<WordCount>(1), new DynamicArray<WordCount>(1));
        }
        return new Result(true, toSortedList(n.beforeHead), toSortedList(n.afterHead));
    }

    private DynamicArray<WordCount> toSortedList(Edge head) {
        DynamicArray<WordCount> list = new DynamicArray<WordCount>();
        for (Edge e = head; e != null; e = e.next) {
            list.add(new WordCount(e.word, e.count));
        }
        MergeSort.sort(list);
        return list;
    }

    /** Number of different (word, next word) pairs. Each pair is stored twice (once as "after", once as "before"). */
    public int pairCount() {
        return edgeCount / 2;
    }

    public int wordCount() {
        return nodes.size();
    }
}
