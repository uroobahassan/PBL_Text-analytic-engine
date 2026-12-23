/**
 * InvertedIndex - TASK 4: for every word, remember the pages where it appears.
 *
 * Page rule (our choice, allowed by the instructor): 1 page = 32 words.
 *      word number 0..31 -> page 1,  32..63 -> page 2, and so on.
 *
 * Structure: an AVL tree (our own) with the word as key. The value of each word is an
 * IntList with one page number for every time the word appears. Because we read the book
 * from the start to the end, each list is already sorted.
 *
 * searchInPageRange(word, start, end):
 *   1. find the word in the AVL tree                      -> O(L log U)
 *   2. binary search for the first page >= start          -> O(log k)
 *   3. binary search for the first page > end             -> O(log k)
 *   The number of matches is just the difference of the two positions, so we never read the book again.
 *   (k = how many times the word appears)
 *
 * Time:  build O(N log U) - N words, each needs one AVL lookup
 *        query O(L log U + log k) to count; O(L log U + log k + r) if we also list the r matching entries
 * Space: O(U + N) - the tree plus one int per word occurrence
 */
public class InvertedIndex {
    public static final int WORDS_PER_PAGE = 32;

    /** Answer of a page-range search. */
    public static final class RangeResult {
        public final boolean wordFound;        // is the word in the book at all?
        public final boolean validRange;       // false if start > end
        public final int startPage;            // the range actually used (after fixing out-of-range numbers)
        public final int endPage;
        public final int occurrences;          // how many times the word appears inside the range
        public final IntList pages;            // the different pages inside the range where it appears

        RangeResult(boolean wordFound, boolean validRange, int startPage, int endPage, int occurrences, IntList pages) {
            this.wordFound = wordFound;
            this.validRange = validRange;
            this.startPage = startPage;
            this.endPage = endPage;
            this.occurrences = occurrences;
            this.pages = pages;
        }
    }

    private final AvlTree<IntList> tree = new AvlTree<IntList>();
    private int totalWords = 0;

    /** Page number of the word at position wordIndex (0-based) in the book. Pages start at 1. */
    public static int pageOf(int wordIndex) {
        return wordIndex / WORDS_PER_PAGE + 1;
    }

    public void build(DynamicArray<String> tokens) {
        totalWords = tokens.size();
        for (int i = 0; i < tokens.size(); i++) {
            AvlTree.Node<IntList> node = tree.getOrCreate(tokens.get(i));
            if (node.value == null) {
                node.value = new IntList();
            }
            node.value.add(pageOf(i));
        }
    }

    public int totalPages() {
        return totalWords == 0 ? 0 : pageOf(totalWords - 1);
    }

    public int uniqueWords() {
        return tree.size();
    }

    public int treeHeight() {
        return tree.height();
    }

    /** All unique words, alphabetical (comes straight out of the tree). */
    public DynamicArray<String> sortedWords() {
        return tree.keysInOrder();
    }

    /** The page of every occurrence of the word (sorted), or null if the word is not in the book. */
    public IntList getPages(String word) {
        String w = Tokenizer.normalizeWord(word);
        if (w.length() == 0) {
            return null;
        }
        AvlTree.Node<IntList> node = tree.find(w);
        return node == null ? null : node.value;
    }

    public boolean isTreeValid() {
        return tree.isValid();
    }

    public RangeResult searchInPageRange(String word, int startPage, int endPage) {
        IntList empty = new IntList();
        if (startPage > endPage) {
            return new RangeResult(false, false, startPage, endPage, 0, empty);   // nonsense range
        }
        IntList all = getPages(word);
        // fix numbers outside the book: page 0 or -5 becomes 1, a page after the last becomes the last page
        int start = Math.max(startPage, 1);
        int end = Math.min(endPage, totalPages());
        if (all == null) {
            return new RangeResult(false, true, start, end, 0, empty);
        }
        if (start > end) {   // the whole range is outside the book
            return new RangeResult(true, true, start, end, 0, empty);
        }
        int from = all.lowerBound(start);      // first occurrence on page >= start
        int to = all.upperBound(end);          // first occurrence on page > end
        IntList distinctPages = new IntList();
        int last = -1;
        for (int i = from; i < to; i++) {
            int p = all.get(i);
            if (p != last) {
                distinctPages.add(p);
                last = p;
            }
        }
        return new RangeResult(true, true, start, end, to - from, distinctPages);
    }
}
