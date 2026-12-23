/**
 * Trie (prefix tree) - TASK 3: auto-complete and similar words.
 *
 * Every node stands for one letter. The path from the root down to a node spells a
 * prefix. A node marked as "end of word" means that the path is a complete word.
 *
 *         root
 *        /    \
 *       c      h
 *       |      |
 *       a      o - r - s - e *      (* = end of a word)
 *       |
 *       t *
 *
 * To find all words that start with "ho" we walk down h -> o (2 steps) and then
 * collect every word in the part of the tree below that node. We never look at words
 * that do not start with "ho", which is why it beats scanning the whole word list.
 *
 * Each node has 27 child slots: slot 0 is the apostrophe ('), slots 1..26 are a..z.
 * That order is the same as normal alphabetical order of Strings, so results come out sorted.
 *
 * Time:  insert O(L), search by prefix O(L + size of the part of the tree we visit)
 *        (L = length of the word). It does not depend on how many words are in the book.
 * Space: O(number of nodes * 27) - a trie is fast but uses a lot of memory.
 */
public class Trie {
    private static final int SLOTS = 27;

    private static final class Node {
        final Node[] children = new Node[SLOTS];
        boolean endOfWord;
        int frequency;           // how many times this word appears in the book (only used if endOfWord)
    }

    private final Node root = new Node();
    private int nodeCount = 1;
    private int wordCount = 0;

    /** Slot number for a character, or -1 if the character cannot be stored. */
    private static int slot(char c) {
        if (c == '\'') {
            return 0;
        }
        if (c >= 'a' && c <= 'z') {
            return c - 'a' + 1;
        }
        return -1;
    }

    private static char letterOf(int slot) {
        return slot == 0 ? '\'' : (char) ('a' + slot - 1);
    }

    /** Add a word (adds 'frequency' to its count if it is already there). */
    public void insert(String word, int frequency) {
        if (word == null || word.length() == 0) {
            return;
        }
        Node node = root;
        for (int i = 0; i < word.length(); i++) {
            int s = slot(word.charAt(i));
            if (s < 0) {
                throw new IllegalArgumentException("only a-z and ' are allowed: " + word);
            }
            if (node.children[s] == null) {
                node.children[s] = new Node();
                nodeCount++;
            }
            node = node.children[s];
        }
        if (!node.endOfWord) {
            node.endOfWord = true;
            wordCount++;
        }
        node.frequency += frequency;
    }

    /** Walk down the tree following the prefix. Returns null if the prefix is not in the tree. */
    private Node walk(String prefix) {
        Node node = root;
        for (int i = 0; i < prefix.length(); i++) {
            int s = slot(prefix.charAt(i));
            if (s < 0 || node.children[s] == null) {
                return null;
            }
            node = node.children[s];
        }
        return node;
    }

    public boolean contains(String word) {
        String w = Tokenizer.normalizeWord(word);
        if (w.length() == 0) {
            return false;
        }
        Node n = walk(w);
        return n != null && n.endOfWord;
    }

    /**
     * All words that start with the prefix, in alphabetical order.
     * maxResults <= 0 means "give me all of them".
     * An empty (or all-symbol) prefix returns nothing - auto-complete needs at least one letter.
     */
    public DynamicArray<String> getWordsWithPrefix(String prefix, int maxResults) {
        DynamicArray<String> out = new DynamicArray<String>();
        String p = Tokenizer.normalizePrefix(prefix);
        if (p.length() == 0) {
            return out;
        }
        Node start = walk(p);
        if (start == null) {
            return out;
        }
        collect(start, new StringBuilder(p), out, maxResults);
        return out;
    }

    /** Depth-first walk below a node; children are visited in alphabetical order. */
    private void collect(Node node, StringBuilder path, DynamicArray<String> out, int maxResults) {
        if (maxResults > 0 && out.size() >= maxResults) {
            return;
        }
        if (node.endOfWord) {
            out.add(path.toString());
        }
        for (int s = 0; s < SLOTS; s++) {
            if (node.children[s] != null) {
                path.append(letterOf(s));
                collect(node.children[s], path, out, maxResults);
                path.setLength(path.length() - 1);   // go back up one letter
            }
        }
    }

    /**
     * Similar words (BONUS): every word in the trie whose edit distance to 'target' is at most maxDistance.
     *
     * We walk the trie and keep one row of the edit-distance table per level. As soon as
     * every number in a row is bigger than maxDistance, no word below this node can be
     * close enough, so we skip that whole branch. Results are sorted: closest first, then most common.
     */
    public DynamicArray<Suggestion> suggest(String target, int maxDistance) {
        DynamicArray<Suggestion> out = new DynamicArray<Suggestion>();
        String t = Tokenizer.normalizeWord(target);
        if (t.length() == 0 || maxDistance < 0) {
            return out;
        }
        int[] firstRow = new int[t.length() + 1];
        for (int j = 0; j < firstRow.length; j++) {
            firstRow[j] = j;
        }
        for (int s = 0; s < SLOTS; s++) {
            if (root.children[s] != null) {
                searchSimilar(root.children[s], letterOf(s), new StringBuilder(), t, firstRow, maxDistance, out);
            }
        }
        MergeSort.sort(out);
        return out;
    }

    private void searchSimilar(Node node, char letter, StringBuilder path, String target,
                               int[] prevRow, int maxDistance, DynamicArray<Suggestion> out) {
        path.append(letter);
        int n = target.length();
        int[] row = new int[n + 1];
        row[0] = prevRow[0] + 1;
        int smallest = row[0];
        for (int j = 1; j <= n; j++) {
            int replaceCost = target.charAt(j - 1) == letter ? 0 : 1;
            int best = prevRow[j - 1] + replaceCost;
            if (prevRow[j] + 1 < best) best = prevRow[j] + 1;
            if (row[j - 1] + 1 < best) best = row[j - 1] + 1;
            row[j] = best;
            if (best < smallest) smallest = best;
        }
        if (node.endOfWord && row[n] <= maxDistance) {
            out.add(new Suggestion(path.toString(), row[n], node.frequency));
        }
        if (smallest <= maxDistance) {                 // otherwise: prune this whole branch
            for (int s = 0; s < SLOTS; s++) {
                if (node.children[s] != null) {
                    searchSimilar(node.children[s], letterOf(s), path, target, row, maxDistance, out);
                }
            }
        }
        path.setLength(path.length() - 1);
    }

    public int nodeCount() {
        return nodeCount;
    }

    public int wordCount() {
        return wordCount;
    }
}
