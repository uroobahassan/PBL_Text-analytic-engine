import java.io.File;
import java.io.IOException;

/**
 * Tests - simple self-checking tests (no JUnit needed).
 *
 * Run:  java -cp out Tests data\horsewoman.txt
 *
 * Part 1 checks each structure on tiny texts where we know the right answer by hand,
 * including edge cases (empty input, punctuation, words that do not exist, bad page ranges).
 * Part 2 checks the structures on the real book by comparing them with slow, obviously
 * correct methods (linear scans), so any bug in the trie / index / tree would show up.
 */
public class Tests {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean ok, String name) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("  FAILED: " + name);
        }
    }

    public static void main(String[] args) throws IOException {
        tokenizerTests();
        arrayAndHashTests();
        frequencyTests();
        neighborTests();
        trieTests();
        avlTests();
        indexTests();
        emptyBookTests();
        editDistanceTests();

        String path = args.length > 0 ? args[0] : "data/horsewoman.txt";
        if (new File(path).exists()) {
            realBookTests(path);
        } else {
            System.out.println("(book file not found, skipping Part 2)");
        }

        System.out.println();
        System.out.println("Passed: " + passed + "   Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ------------------------------------------------------------ Part 1

    private static String join(DynamicArray<String> a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.size(); i++) {
            sb.append(i == 0 ? "" : ",").append(a.get(i));
        }
        return sb.toString();
    }

    private static void tokenizerTests() {
        System.out.println("Tokenizer...");
        check(join(Tokenizer.tokenize("Hello, World! Don't stop--now.")).equals("hello,world,don't,stop,now"), "punctuation and case");
        check(join(Tokenizer.tokenize("husband’s horse’")).equals("husband's,horse"), "curly apostrophe inside / at end");
        check(Tokenizer.tokenize("").size() == 0, "empty string");
        check(Tokenizer.tokenize("  \n\t ").size() == 0, "only spaces");
        check(Tokenizer.tokenize("123 !!! ?? 45.6").size() == 0, "only digits and symbols");
        check(join(Tokenizer.tokenize("side-saddle")).equals("side,saddle"), "hyphen splits");
        check(join(Tokenizer.tokenize("abc123def")).equals("abc,def"), "digits split words");
        check(Tokenizer.normalizeWord("  Horse! ").equals("horse"), "normalizeWord");
        check(Tokenizer.normalizeWord(null).equals(""), "normalizeWord null");
        check(Tokenizer.normalizePrefix("Dog'").equals("dog'"), "normalizePrefix keeps trailing apostrophe");
    }

    private static void arrayAndHashTests() {
        System.out.println("DynamicArray / IntList / HashTable...");
        DynamicArray<Integer> a = new DynamicArray<Integer>();
        for (int i = 0; i < 1000; i++) a.add(i);
        check(a.size() == 1000 && a.get(0) == 0 && a.get(999) == 999, "array grows");
        boolean threw = false;
        try { a.get(1000); } catch (IndexOutOfBoundsException e) { threw = true; }
        check(threw, "array bounds check");

        IntList l = new IntList();
        int[] vals = {1, 1, 3, 3, 3, 7, 9};
        for (int v : vals) l.add(v);
        check(l.lowerBound(3) == 2 && l.upperBound(3) == 5, "lowerBound/upperBound of 3");
        check(l.lowerBound(0) == 0 && l.upperBound(100) == 7, "bounds outside list");
        check(l.lowerBound(4) == 5 && l.upperBound(4) == 5, "bounds for missing value");
        check(new IntList().lowerBound(5) == 0, "empty IntList");

        HashTable<Integer> h = new HashTable<Integer>();
        for (int i = 0; i < 20000; i++) h.put("key" + i, i);
        boolean allFound = true;
        for (int i = 0; i < 20000; i++) {
            Integer v = h.get("key" + i);
            if (v == null || v != i) allFound = false;
        }
        check(h.size() == 20000 && allFound, "20000 keys after many resizes");
        check(h.get("missing") == null && !h.containsKey("missing"), "missing key");
        h.put("key5", 555);
        check(h.get("key5") == 555 && h.size() == 20000, "replace keeps size");
        h.put("", 1);
        check(h.get("") != null, "empty-string key");
        check(h.entries().size() == h.size(), "entries() returns everything");
        check(h.longestChain() < 12, "hash spreads keys (longest chain " + h.longestChain() + ")");
    }

    private static void frequencyTests() {
        System.out.println("WordFrequency...");
        WordFrequency f = new WordFrequency();
        f.addAll(Tokenizer.tokenize("The cat and the hat and the bat."));
        check(f.totalWords() == 8 && f.uniqueWords() == 5, "totals");
        check(f.countOf("THE") == 3 && f.countOf("and") == 2 && f.countOf("dog") == 0, "countOf (case-insensitive, missing = 0)");
        DynamicArray<WordCount> top = f.topN(2);
        check(top.size() == 2 && top.get(0).word.equals("the") && top.get(0).count == 3 && top.get(1).word.equals("and"), "top 2");
        check(f.topN(100).size() == 5, "topN bigger than vocabulary");
        check(f.topN(0).size() == 0 && f.topN(-3).size() == 0, "topN zero / negative");
        check(f.topN(5).get(4).word.equals("hat"), "ties sorted alphabetically (bat, cat, hat -> last is hat)");
    }

    private static void neighborTests() {
        System.out.println("NeighborGraph...");
        NeighborGraph g = new NeighborGraph();
        g.build(Tokenizer.tokenize("the dark night the dark day"));
        NeighborGraph.Result dark = g.getNeighbors("dark");
        check(dark.found && dark.before.size() == 1 && dark.before.get(0).word.equals("the") && dark.before.get(0).count == 2, "dark: before = the x2");
        check(dark.after.size() == 2 && dark.after.get(0).count == 1, "dark: after = night, day");
        NeighborGraph.Result the = g.getNeighbors("The");
        check(the.after.size() == 1 && the.after.get(0).word.equals("dark") && the.after.get(0).count == 2, "the: after = dark x2");
        check(the.before.size() == 1 && the.before.get(0).word.equals("night"), "the: before = night");
        check(g.getNeighbors("day").after.size() == 0, "last word has no 'after'");
        check(g.getNeighbors("the").found && g.getNeighbors("the").before.get(0).count == 1, "first word has no 'before' from nothing");
        check(!g.getNeighbors("zebra").found, "word that does not exist");
        check(!g.getNeighbors("").found && !g.getNeighbors(null).found, "empty / null query");
        NeighborGraph one = new NeighborGraph();
        one.build(Tokenizer.tokenize("alone"));
        check(one.getNeighbors("alone").found && one.getNeighbors("alone").after.size() == 0, "single-word book");
    }

    private static void trieTests() {
        System.out.println("Trie...");
        Trie t = new Trie();
        String[] words = {"cat", "car", "card", "care", "dog", "dog's", "do"};
        for (String w : words) t.insert(w, 1);
        check(join(t.getWordsWithPrefix("car", 0)).equals("car,card,care"), "prefix car");
        check(join(t.getWordsWithPrefix("do", 0)).equals("do,dog,dog's"), "prefix do (word that is also a prefix)");
        check(join(t.getWordsWithPrefix("CA", 0)).equals("car,card,care,cat"), "case-insensitive prefix");
        check(t.getWordsWithPrefix("x", 0).size() == 0, "prefix with no match");
        check(t.getWordsWithPrefix("", 0).size() == 0 && t.getWordsWithPrefix(null, 0).size() == 0, "empty / null prefix");
        check(t.getWordsWithPrefix("cards", 0).size() == 0, "prefix longer than any word");
        check(t.getWordsWithPrefix("ca", 2).size() == 2, "maxResults limit");
        check(t.contains("card") && !t.contains("ca") && !t.contains(""), "contains");
        check(t.wordCount() == 7, "word count");
        t.insert("cat", 4);
        check(t.wordCount() == 7, "inserting a duplicate does not add a word");
        boolean threw = false;
        try { t.insert("bad!", 1); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "illegal character rejected");
        DynamicArray<Suggestion> s = t.suggest("cot", 1);
        check(s.size() == 1 && s.get(0).word.equals("cat") && s.get(0).frequency == 5, "suggest cot -> cat (frequency 5)");
        check(t.suggest("", 1).size() == 0, "suggest empty");
    }

    private static void avlTests() {
        System.out.println("AvlTree...");
        AvlTree<Integer> tree = new AvlTree<Integer>();
        int n = 10000;
        for (int i = 0; i < n; i++) {          // sorted order = worst case for a plain BST
            AvlTree.Node<Integer> node = tree.getOrCreate(String.format("w%06d", i));
            node.value = i;
        }
        double limit = 1.45 * (Math.log(n + 2) / Math.log(2));
        check(tree.size() == n, "size");
        check(tree.isValid(), "sorted and balanced after sorted inserts");
        check(tree.height() <= limit, "height " + tree.height() + " <= " + String.format("%.1f", limit));
        check(tree.find("w000123").value == 123 && tree.find("nope") == null, "find");
        tree.getOrCreate("w000123");
        check(tree.size() == n, "duplicate key does not grow the tree");
        DynamicArray<String> keys = tree.keysInOrder();
        boolean sorted = true;
        for (int i = 1; i < keys.size(); i++) if (keys.get(i - 1).compareTo(keys.get(i)) >= 0) sorted = false;
        check(sorted && keys.size() == n, "in-order walk is sorted");
        AvlTree<Integer> reverse = new AvlTree<Integer>();
        for (int i = n; i > 0; i--) reverse.getOrCreate(String.format("w%06d", i));
        check(reverse.isValid(), "balanced after reverse inserts");
    }

    private static void indexTests() {
        System.out.println("InvertedIndex...");
        // build a text of 100 words: "x" at word numbers 0, 31, 32, 63, 99 and filler elsewhere
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            boolean isX = (i == 0 || i == 31 || i == 32 || i == 63 || i == 99);
            sb.append(isX ? "x " : "pad ");
        }
        String text = sb.toString();
        InvertedIndex idx = new InvertedIndex();
        idx.build(Tokenizer.tokenize(text));
        check(idx.totalPages() == 4, "100 words = 4 pages");
        check(InvertedIndex.pageOf(31) == 1 && InvertedIndex.pageOf(32) == 2 && InvertedIndex.pageOf(95) == 3 && InvertedIndex.pageOf(96) == 4, "page boundaries");
        IntList pages = idx.getPages("x");
        check(pages.size() == 5 && pages.get(0) == 1 && pages.get(1) == 1 && pages.get(2) == 2 && pages.get(3) == 2 && pages.get(4) == 4, "pages of x = 1,1,2,2,4");

        InvertedIndex.RangeResult r = idx.searchInPageRange("x", 1, 1);
        check(r.occurrences == 2 && r.pages.size() == 1, "x on page 1");
        r = idx.searchInPageRange("x", 2, 3);
        check(r.occurrences == 2 && r.pages.size() == 1 && r.pages.get(0) == 2, "x on pages 2-3");
        r = idx.searchInPageRange("X", 1, 4);
        check(r.occurrences == 5 && r.pages.size() == 3, "x on all pages (upper case query)");
        r = idx.searchInPageRange("x", 3, 3);
        check(r.wordFound && r.occurrences == 0 && r.pages.size() == 0, "word exists but not in that range");
        r = idx.searchInPageRange("x", -5, 1000);
        check(r.occurrences == 5 && r.startPage == 1 && r.endPage == 4, "out-of-range numbers are clamped");
        r = idx.searchInPageRange("x", 9, 12);
        check(r.wordFound && r.occurrences == 0, "range completely after the book");
        r = idx.searchInPageRange("x", 4, 2);
        check(!r.validRange && r.occurrences == 0, "start > end");
        r = idx.searchInPageRange("zebra", 1, 4);
        check(!r.wordFound && r.occurrences == 0, "word that does not exist");
        r = idx.searchInPageRange("", 1, 4);
        check(!r.wordFound, "empty word");
        r = idx.searchInPageRange(null, 1, 4);
        check(!r.wordFound, "null word");
        check(idx.isTreeValid(), "tree valid");

        // the slow methods must agree with the index
        DynamicArray<String> tokens = Tokenizer.tokenize(text);
        boolean agree = true;
        for (int s = 0; s <= 5; s++) {
            for (int e = s; e <= 5; e++) {
                int fast = idx.searchInPageRange("x", s, e).occurrences;
                if (fast != RawSearch.countInTokens(tokens, "x", s, e)) agree = false;
                if (fast != RawSearch.countInText(text, "x", s, e)) agree = false;
            }
        }
        check(agree, "index = token scan = raw text scan for all ranges");
    }

    private static void emptyBookTests() {
        System.out.println("Empty and strange input...");
        String[] inputs = {"", "   ", "!!! ... ???", null};
        for (String in : inputs) {
            BookEngine e = new BookEngine(in);
            check(e.frequency.totalWords() == 0 && e.frequency.uniqueWords() == 0, "empty: counts");
            check(e.frequency.topN(5).size() == 0, "empty: top words");
            check(!e.neighbors.getNeighbors("a").found, "empty: neighbors");
            check(e.trie.getWordsWithPrefix("a", 0).size() == 0, "empty: prefix");
            check(!e.index.searchInPageRange("a", 1, 10).wordFound, "empty: index");
            check(e.index.totalPages() == 0, "empty: pages");
            e.release();
        }
    }

    private static void editDistanceTests() {
        System.out.println("EditDistance...");
        check(EditDistance.distance("kitten", "sitting") == 3, "kitten/sitting");
        check(EditDistance.distance("horse", "house") == 1, "horse/house");
        check(EditDistance.distance("", "abc") == 3 && EditDistance.distance("abc", "") == 3, "empty word");
        check(EditDistance.distance("same", "same") == 0, "same word");
        check(EditDistance.distance("flaw", "lawn") == 2, "flaw/lawn");
    }

    // ------------------------------------------------------------ Part 2

    private static void realBookTests(String path) throws IOException {
        System.out.println("Real book: comparing fast structures with slow scans (this takes a few seconds)...");
        String text = BookEngine.readFile(path);
        BookEngine e = new BookEngine(text);
        DynamicArray<String> vocab = e.vocabulary;

        check(e.frequency.uniqueWords() == vocab.size(), "unique words: hash table = AVL tree");
        check(e.trie.wordCount() == vocab.size(), "unique words: trie = AVL tree");
        check(e.index.isTreeValid(), "book AVL tree valid");
        check(e.index.treeHeight() <= 1.45 * Math.log(vocab.size() + 2) / Math.log(2), "book AVL height small");

        // total of all counts must be the number of tokens
        DynamicArray<WordCount> all = e.frequency.vocabulary();
        long sum = 0;
        for (int i = 0; i < all.size(); i++) sum += all.get(i).count;
        check(sum == e.tokens.size() && sum == e.frequency.totalWords(), "sum of counts = number of words");

        // trie prefix search against linear scan, for every 2- and 3-letter prefix of every 25th word
        boolean prefixOk = true;
        int prefixesTried = 0;
        for (int i = 0; i < vocab.size(); i += 25) {
            String w = vocab.get(i);
            for (int len = 1; len <= Math.min(4, w.length()); len++) {
                String p = w.substring(0, len);
                String fast = join(e.trie.getWordsWithPrefix(p, 0));
                String slow = join(linearPrefix(vocab, p));
                if (!fast.equals(slow)) prefixOk = false;
                prefixesTried++;
            }
        }
        check(prefixOk, "trie prefix search = linear scan (" + prefixesTried + " prefixes)");

        // similar words: pruned trie search against checking every word
        boolean similarOk = true;
        String[] probes = {"horze", "gallup", "bridel", "saddel", "stirup", "hand", "rein", "xyz", "a", "sidesaddle"};
        for (String p : probes) {
            for (int d = 1; d <= 2; d++) {
                DynamicArray<Suggestion> fast = e.trie.suggest(p, d);
                int slowCount = 0;
                for (int i = 0; i < vocab.size(); i++) {
                    if (EditDistance.distance(p, vocab.get(i)) <= d) slowCount++;
                }
                if (fast.size() != slowCount) similarOk = false;
                for (int i = 0; i < fast.size(); i++) {
                    if (EditDistance.distance(p, fast.get(i).word) != fast.get(i).distance) similarOk = false;
                }
            }
        }
        check(similarOk, "trie similar-word search = checking every word");

        // inverted index against both slow searches, every 10th word, four page ranges
        int total = e.index.totalPages();
        int[][] ranges = {{1, total}, {1, 50}, {total / 2, total / 2 + 100}, {total - 30, total + 500}, {7, 7}};
        boolean indexOk = true;
        int queries = 0;
        for (int i = 0; i < vocab.size(); i += 10) {
            String w = vocab.get(i);
            for (int[] rg : ranges) {
                int fast = e.index.searchInPageRange(w, rg[0], rg[1]).occurrences;
                int slowTokens = RawSearch.countInTokens(e.tokens, w, rg[0], rg[1]);
                int end = Math.min(rg[1], total);
                if (fast != slowTokens) indexOk = false;
                if (i % 50 == 0 && fast != RawSearch.countInText(text, w, rg[0], end)) indexOk = false;
                queries++;
            }
        }
        check(indexOk, "inverted index = token scan = raw text scan (" + queries + " queries)");

        // the most common word, over the whole book, must equal its total count
        check(e.index.searchInPageRange("the", 1, total).occurrences == e.frequency.countOf("the"), "'the': index total = frequency count");
        e.release();
    }

    private static DynamicArray<String> linearPrefix(DynamicArray<String> vocab, String prefix) {
        DynamicArray<String> out = new DynamicArray<String>();
        for (int i = 0; i < vocab.size(); i++) {
            String w = vocab.get(i);
            if (w.length() >= prefix.length() && w.substring(0, prefix.length()).equals(prefix)) {
                out.add(w);
            }
        }
        return out;
    }
}
