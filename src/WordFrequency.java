/**
 * WordFrequency - TASK 1: count how many times each word appears.
 *
 * Uses our own HashTable (word -> counter). Reading the book once is enough:
 * for each word we find its counter and add 1.
 *
 * Time:  build O(N) on average (N = number of words in the book)
 *        top-N: O(U log U) where U = number of unique words (we sort all of them with merge sort)
 * Space: O(U)
 */
public class WordFrequency {

    /** A tiny mutable counter, so we can do count++ without putting a new value in the table. */
    private static final class Counter {
        int value = 1;
    }

    private final HashTable<Counter> table = new HashTable<Counter>();
    private int totalWords = 0;

    public void addAll(DynamicArray<String> tokens) {
        for (int i = 0; i < tokens.size(); i++) {
            add(tokens.get(i));
        }
    }

    public void add(String word) {
        totalWords++;
        Counter c = table.get(word);
        if (c == null) {
            table.put(word, new Counter());
        } else {
            c.value++;
        }
    }

    public int totalWords() {
        return totalWords;
    }

    public int uniqueWords() {
        return table.size();
    }

    /** How many times a word appears (0 if it is not in the book). */
    public int countOf(String word) {
        Counter c = table.get(Tokenizer.normalizeWord(word));
        return c == null ? 0 : c.value;
    }

    /** Every unique word with its count, in no particular order. */
    public DynamicArray<WordCount> vocabulary() {
        DynamicArray<HashTable.Entry<Counter>> entries = table.entries();
        DynamicArray<WordCount> list = new DynamicArray<WordCount>(Math.max(16, entries.size()));
        for (int i = 0; i < entries.size(); i++) {
            HashTable.Entry<Counter> e = entries.get(i);
            list.add(new WordCount(e.key, e.value.value));
        }
        return list;
    }

    /** The n most frequent words, most frequent first. If n is too big we return all words; n <= 0 gives an empty list. */
    public DynamicArray<WordCount> topN(int n) {
        DynamicArray<WordCount> all = vocabulary();
        MergeSort.sort(all);                       // highest count first
        DynamicArray<WordCount> top = new DynamicArray<WordCount>(Math.max(16, Math.min(n, all.size())));
        for (int i = 0; i < n && i < all.size(); i++) {
            top.add(all.get(i));
        }
        return top;
    }

    /** Longest chain / bucket info for the report. */
    public HashTable<?> tableForStats() {
        return table;
    }
}
