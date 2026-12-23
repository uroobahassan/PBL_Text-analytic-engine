import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Locale;

/**
 * Benchmark - TASK 5: measures time (ms) and memory (MB) of everything.
 *
 * Run:  java -cp out Benchmark data\horsewoman.txt
 * Output: printed on screen and saved to benchmark_results.txt and benchmark_results.csv
 *
 * How we measure:
 *  - Time: System.nanoTime(). Each build is run 3 times first to warm up the JVM (so the
 *    JIT compiler has finished), then 7 timed runs, and we report the MEDIAN.
 *    Fast queries are repeated many times and we report the average per query.
 *  - Memory: heap in use after a garbage collection, before and after building the structure
 *    (while we still hold on to it). This is an estimate - the JVM does not give exact numbers.
 */
public class Benchmark {

    interface Job {
        Object run();
    }

    static volatile long sink;                       // we store results here so the JIT cannot skip the work
    static StringBuilder text = new StringBuilder();
    static StringBuilder csv = new StringBuilder("section,name,column,value\n");

    // ----------------------------------------------------------------- helpers

    static void say(String s) {
        System.out.println(s);
        text.append(s).append('\n');
    }

    static String f(double v, int decimals) {
        return String.format(Locale.US, "%." + decimals + "f", v);
    }

    static void record(String section, String name, String column, double value) {
        csv.append(section).append(',').append(name).append(',').append(column).append(',').append(value).append('\n');
    }

    /** Median time (ms) of one run of the job, after warm-up runs. */
    static double medianMs(Job job, int warmups, int runs) {
        for (int i = 0; i < warmups; i++) {
            sink += System.identityHashCode(job.run());
        }
        double[] times = new double[runs];
        for (int i = 0; i < runs; i++) {
            long t0 = System.nanoTime();
            Object o = job.run();
            times[i] = (System.nanoTime() - t0) / 1e6;
            sink += System.identityHashCode(o);
        }
        Arrays.sort(times);
        return times[runs / 2];
    }

    /** Average time (ms) of one call, running the job 'reps' times in a loop. */
    static double perCallMs(Job job, int reps) {
        for (int i = 0; i < Math.min(reps, 20); i++) {
            sink += System.identityHashCode(job.run());
        }
        long t0 = System.nanoTime();
        for (int i = 0; i < reps; i++) {
            sink += System.identityHashCode(job.run());
        }
        return (System.nanoTime() - t0) / 1e6 / reps;
    }

    static long usedHeap() {
        for (int i = 0; i < 3; i++) {
            System.gc();
            try { Thread.sleep(30); } catch (InterruptedException e) { }
        }
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }

    /** Memory (MB) still in use after building the object. Median of 3 tries. */
    static double retainedMB(Job job) {
        double[] r = new double[3];
        for (int i = 0; i < 3; i++) {
            long before = usedHeap();
            Object o = job.run();
            long after = usedHeap();
            sink += System.identityHashCode(o);
            r[i] = Math.max(0, after - before) / 1048576.0;
        }
        Arrays.sort(r);
        return r[1];
    }

    static String pad(String s, int width) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < width) sb.append(' ');
        return sb.toString();
    }

    static DynamicArray<String> linearPrefix(DynamicArray<String> vocab, String prefix) {
        DynamicArray<String> out = new DynamicArray<String>();
        int p = prefix.length();
        for (int i = 0; i < vocab.size(); i++) {
            String w = vocab.get(i);
            boolean ok = w.length() >= p;
            for (int k = 0; ok && k < p; k++) {
                if (w.charAt(k) != prefix.charAt(k)) ok = false;
            }
            if (ok) out.add(w);
        }
        return out;
    }

    static DynamicArray<String> linearSimilar(DynamicArray<String> vocab, String target, int maxDist) {
        DynamicArray<String> out = new DynamicArray<String>();
        for (int i = 0; i < vocab.size(); i++) {
            if (EditDistance.distance(target, vocab.get(i)) <= maxDist) out.add(vocab.get(i));
        }
        return out;
    }

    // ----------------------------------------------------------------- main

    public static void main(String[] args) throws IOException {
        String path = args.length > 0 ? args[0] : "data/horsewoman.txt";

        final String raw = BookEngine.readFile(path);
        final BookEngine engine = new BookEngine(raw);
        final DynamicArray<String> tokens = engine.tokens;
        final DynamicArray<String> vocab = engine.vocabulary;
        final DynamicArray<WordCount> vocabCounts = engine.frequency.vocabulary();
        final int totalPages = engine.index.totalPages();

        say("==================== BENCHMARK REPORT ====================");
        say("Java " + System.getProperty("java.version") + " | " + System.getProperty("os.name") + " | "
                + Runtime.getRuntime().availableProcessors() + " CPU threads | max heap "
                + Runtime.getRuntime().maxMemory() / 1048576 + " MB");
        say("Book file: " + path + " (" + raw.length() + " characters)");
        say("Words: " + tokens.size() + " | unique words: " + vocab.size() + " | pages (" + InvertedIndex.WORDS_PER_PAGE
                + " words each): " + totalPages);
        say("");

        part1Build(raw, tokens, vocabCounts);
        part2Prefix(engine, vocab);
        part3Similar(engine, vocab);
        part4Index(engine, raw, tokens, vocab, totalPages);
        part5Growth(raw, tokens);
        part6Structure(engine);
        part7Release(path);

        try (PrintWriter w = new PrintWriter(new FileWriter("benchmark_results.txt"))) {
            w.print(text);
        }
        try (PrintWriter w = new PrintWriter(new FileWriter("benchmark_results.csv"))) {
            w.print(csv);
        }
        say("");
        say("Saved: benchmark_results.txt and benchmark_results.csv");
        if (sink == 42) System.out.println();   // keeps 'sink' alive
    }

    // ----------------------------------------------------------------- 1. building (Tasks 1-4)

    static void part1Build(final String raw, final DynamicArray<String> tokens, final DynamicArray<WordCount> vocabCounts) {
        say("------ 1. Parsing and building the structures (median of 7 runs, 3 warm-ups) ------");
        say(pad("Step", 46) + pad("Time (ms)", 12) + "Memory (MB)");

        Job tokenize = new Job() { public Object run() { return Tokenizer.tokenize(raw); } };
        Job freq = new Job() { public Object run() { WordFrequency w = new WordFrequency(); w.addAll(tokens); return w; } };
        Job graph = new Job() { public Object run() { NeighborGraph g = new NeighborGraph(); g.build(tokens); return g; } };
        Job trie = new Job() {
            public Object run() {
                Trie t = new Trie();
                for (int i = 0; i < vocabCounts.size(); i++) t.insert(vocabCounts.get(i).word, vocabCounts.get(i).count);
                return t;
            }
        };
        Job index = new Job() { public Object run() { InvertedIndex x = new InvertedIndex(); x.build(tokens); return x; } };

        Object[][] rows = {
            {"Cleaning + tokenizing the text (word list)", tokenize},
            {"Task 1: word frequency (hash table)", freq},
            {"Task 2: neighbor graph (adjacency lists)", graph},
            {"Task 3: trie (from the unique words)", trie},
            {"Task 4: inverted index (AVL tree + page lists)", index},
        };
        String[] keys = {"tokenize", "task1_hash", "task2_graph", "task3_trie", "task4_index"};
        for (int i = 0; i < rows.length; i++) {
            Job j = (Job) rows[i][1];
            double ms = medianMs(j, 3, 7);
            double mb = retainedMB(j);
            say(pad((String) rows[i][0], 46) + pad(f(ms, 2), 12) + f(mb, 2));
            record("build", keys[i], "ms", ms);
            record("build", keys[i], "mb", mb);
        }

        // Task 1 query: top-N
        final WordFrequency wf = new WordFrequency();
        wf.addAll(tokens);
        double top = perCallMs(new Job() { public Object run() { return wf.topN(10); } }, 200);
        say(pad("Task 1: top-10 query (sorts all unique words)", 46) + pad(f(top, 3), 12) + "-");
        record("build", "task1_top10", "ms", top);

        // Task 2 query
        final NeighborGraph g = new NeighborGraph();
        g.build(tokens);
        double nq = perCallMs(new Job() { public Object run() { return g.getNeighbors("saddle"); } }, 2000);
        double nqThe = perCallMs(new Job() { public Object run() { return g.getNeighbors("the"); } }, 500);
        say(pad("Task 2: getNeighbors(\"saddle\") query", 46) + pad(f(nq, 4), 12) + "-");
        say(pad("Task 2: getNeighbors(\"the\") query (most neighbours)", 46) + pad(f(nqThe, 4), 12) + "-");
        record("build", "task2_query_saddle", "ms", nq);
        record("build", "task2_query_the", "ms", nqThe);
        say("");
    }

    // ----------------------------------------------------------------- 2. trie vs linear scan

    static void part2Prefix(BookEngine engine, final DynamicArray<String> vocab) {
        say("------ 2. Task 3: Trie prefix search vs linear scan over the word list ------");
        say("(average time of ONE query in ms; 3000 repetitions for the trie, 1000 for the scan)");
        say(pad("Prefix", 10) + pad("Matches", 10) + pad("Trie (ms)", 14) + pad("Linear (ms)", 14) + "Speed-up");
        final Trie trie = engine.trie;
        String[] prefixes = {"a", "th", "ho", "hors", "sad", "bri", "stir", "gall", "jump", "con", "unde", "xyz"};
        double sumTrie = 0, sumLin = 0;
        for (int i = 0; i < prefixes.length; i++) {
            final String p = prefixes[i];
            int matches = trie.getWordsWithPrefix(p, 0).size();
            double tTrie = perCallMs(new Job() { public Object run() { return trie.getWordsWithPrefix(p, 0); } }, 3000);
            double tLin = perCallMs(new Job() { public Object run() { return linearPrefix(vocab, p); } }, 1000);
            sumTrie += tTrie;
            sumLin += tLin;
            say(pad(p, 10) + pad(String.valueOf(matches), 10) + pad(f(tTrie, 5), 14) + pad(f(tLin, 5), 14) + f(tLin / tTrie, 1) + "x");
            record("prefix", p, "trie_ms", tTrie);
            record("prefix", p, "linear_ms", tLin);
            record("prefix", p, "matches", matches);
        }
        say(pad("AVERAGE", 20) + pad(f(sumTrie / prefixes.length, 5), 14) + pad(f(sumLin / prefixes.length, 5), 14)
                + f(sumLin / sumTrie, 1) + "x");
        record("prefix", "average", "trie_ms", sumTrie / prefixes.length);
        record("prefix", "average", "linear_ms", sumLin / prefixes.length);
        say("");
    }

    static void part3Similar(BookEngine engine, final DynamicArray<String> vocab) {
        say("------ 3. Bonus: similar words (edit distance <= 2), pruned trie vs checking every word ------");
        say(pad("Typed word", 12) + pad("Found", 8) + pad("Trie (ms)", 14) + pad("Every word (ms)", 18) + "Speed-up");
        final Trie trie = engine.trie;
        String[] probes = {"horze", "gallup", "bridel", "saddel", "stirup", "rein", "sidesaddle"};
        double sumTrie = 0, sumLin = 0;
        for (int i = 0; i < probes.length; i++) {
            final String p = probes[i];
            int found = trie.suggest(p, 2).size();
            double tTrie = perCallMs(new Job() { public Object run() { return trie.suggest(p, 2); } }, 100);
            double tLin = perCallMs(new Job() { public Object run() { return linearSimilar(vocab, p, 2); } }, 20);
            sumTrie += tTrie;
            sumLin += tLin;
            say(pad(p, 12) + pad(String.valueOf(found), 8) + pad(f(tTrie, 4), 14) + pad(f(tLin, 4), 18) + f(tLin / tTrie, 1) + "x");
            record("similar", p, "trie_ms", tTrie);
            record("similar", p, "linear_ms", tLin);
        }
        say(pad("AVERAGE", 20) + pad(f(sumTrie / probes.length, 4), 14) + pad(f(sumLin / probes.length, 4), 18)
                + f(sumLin / sumTrie, 1) + "x");
        record("similar", "average", "trie_ms", sumTrie / probes.length);
        record("similar", "average", "linear_ms", sumLin / probes.length);
        say("");
    }

    // ----------------------------------------------------------------- 4. index vs raw search

    static void part4Index(BookEngine engine, final String raw, final DynamicArray<String> tokens,
                           DynamicArray<String> vocab, int totalPages) {
        say("------ 4. Task 4: inverted index vs raw search (page range queries) ------");
        say("(average time of ONE query in ms; index 20000 reps, token scan 100 reps, raw text scan 20 reps)");
        say("Token scan = walk the cleaned word list. Raw text scan = clean the book text again on every query.");
        final InvertedIndex idx = engine.index;
        String[] words = {"the", "horse", "saddle", "rein", "gallop", "buckjumpers", "zebracorn"};
        final int[][] ranges = {{1, totalPages}, {1, totalPages / 10}, {totalPages / 2, totalPages / 2 + 50}};
        String[] rangeNames = {"all pages", "first 10%", "50 pages mid-book"};
        say(pad("Word", 13) + pad("Range", 20) + pad("Hits", 7) + pad("Index (ms)", 13) + pad("Token scan", 13)
                + pad("Raw text", 13) + "Raw/Index");
        double sumIdx = 0, sumTok = 0, sumRaw = 0;
        int count = 0;
        for (int w = 0; w < words.length; w++) {
            for (int r = 0; r < ranges.length; r++) {
                final String word = words[w];
                final int s = ranges[r][0], e = ranges[r][1];
                int hits = idx.searchInPageRange(word, s, e).occurrences;
                double tIdx = perCallMs(new Job() { public Object run() { return idx.searchInPageRange(word, s, e); } }, 20000);
                double tTok = perCallMs(new Job() { public Object run() { return RawSearch.countInTokens(tokens, word, s, e); } }, 100);
                double tRaw = perCallMs(new Job() { public Object run() { return RawSearch.countInText(raw, word, s, e); } }, 20);
                sumIdx += tIdx;
                sumTok += tTok;
                sumRaw += tRaw;
                count++;
                say(pad(word, 13) + pad(rangeNames[r], 20) + pad(String.valueOf(hits), 7) + pad(f(tIdx, 5), 13)
                        + pad(f(tTok, 4), 13) + pad(f(tRaw, 4), 13) + f(tRaw / tIdx, 0) + "x");
                record("index", word + "|" + rangeNames[r], "index_ms", tIdx);
                record("index", word + "|" + rangeNames[r], "token_ms", tTok);
                record("index", word + "|" + rangeNames[r], "raw_ms", tRaw);
            }
        }
        say(pad("AVERAGE", 40) + pad(f(sumIdx / count, 5), 13) + pad(f(sumTok / count, 4), 13) + pad(f(sumRaw / count, 4), 13)
                + f(sumRaw / sumIdx, 0) + "x");
        record("index", "average", "index_ms", sumIdx / count);
        record("index", "average", "token_ms", sumTok / count);
        record("index", "average", "raw_ms", sumRaw / count);
        say("");
    }

    // ----------------------------------------------------------------- 5. growth with book size

    static void part5Growth(final String raw, final DynamicArray<String> tokens) {
        say("------ 5. Does the time grow like the theory says? (build time for 25%, 50%, 75%, 100% of the book) ------");
        say(pad("Part of book", 14) + pad("Words", 9) + pad("Tokenize", 11) + pad("Task 1", 11) + pad("Task 2", 11)
                + pad("Task 3 (trie)", 15) + "Task 4 (ms)");
        double[] fractions = {0.25, 0.5, 0.75, 1.0};
        for (int i = 0; i < fractions.length; i++) {
            double fr = fractions[i];
            final String partText = raw.substring(0, (int) (raw.length() * fr));
            final DynamicArray<String> partTokens = tokens.firstItems((int) (tokens.size() * fr));
            final WordFrequency wf = new WordFrequency();
            wf.addAll(partTokens);
            final DynamicArray<WordCount> vc = wf.vocabulary();

            double tTok = medianMs(new Job() { public Object run() { return Tokenizer.tokenize(partText); } }, 3, 7);
            double t1 = medianMs(new Job() { public Object run() { WordFrequency w = new WordFrequency(); w.addAll(partTokens); return w; } }, 3, 7);
            double t2 = medianMs(new Job() { public Object run() { NeighborGraph g = new NeighborGraph(); g.build(partTokens); return g; } }, 3, 7);
            double t3 = medianMs(new Job() {
                public Object run() {
                    Trie t = new Trie();
                    for (int k = 0; k < vc.size(); k++) t.insert(vc.get(k).word, vc.get(k).count);
                    return t;
                }
            }, 3, 7);
            double t4 = medianMs(new Job() { public Object run() { InvertedIndex x = new InvertedIndex(); x.build(partTokens); return x; } }, 3, 7);
            say(pad((int) (fr * 100) + "%", 14) + pad(String.valueOf(partTokens.size()), 9) + pad(f(tTok, 2), 11) + pad(f(t1, 2), 11)
                    + pad(f(t2, 2), 11) + pad(f(t3, 2), 15) + f(t4, 2));
            String name = (int) (fr * 100) + "pct";
            record("growth", name, "words", partTokens.size());
            record("growth", name, "tokenize_ms", tTok);
            record("growth", name, "task1_ms", t1);
            record("growth", name, "task2_ms", t2);
            record("growth", name, "task3_ms", t3);
            record("growth", name, "task4_ms", t4);
        }
        say("");
    }

    // ----------------------------------------------------------------- 6. structure facts

    static void part6Structure(BookEngine engine) {
        say("------ 6. Facts about the structures built on this book ------");
        HashTable<?> ht = engine.frequency.tableForStats();
        double load = (double) ht.size() / ht.bucketCount();
        double log2 = Math.log(engine.index.uniqueWords()) / Math.log(2);
        say("Hash table : " + ht.size() + " words in " + ht.bucketCount() + " buckets (load " + f(load, 2)
                + "), longest chain = " + ht.longestChain());
        say("AVL tree   : " + engine.index.uniqueWords() + " words, height " + engine.index.treeHeight()
                + " (log2 of size = " + f(log2, 1) + ", AVL limit about " + f(1.44 * log2, 1) + ")");
        say("Trie       : " + engine.trie.nodeCount() + " nodes for " + engine.trie.wordCount() + " words ("
                + f((double) engine.trie.nodeCount() / engine.trie.wordCount(), 1) + " nodes per word)");
        say("Graph      : " + engine.neighbors.wordCount() + " words, " + engine.neighbors.pairCount() + " different word pairs");
        record("facts", "hash", "buckets", ht.bucketCount());
        record("facts", "hash", "longest_chain", ht.longestChain());
        record("facts", "avl", "height", engine.index.treeHeight());
        record("facts", "trie", "nodes", engine.trie.nodeCount());
        record("facts", "graph", "pairs", engine.neighbors.pairCount());
        say("");
    }

    // ----------------------------------------------------------------- 7. memory release

    static void part7Release(String path) throws IOException {
        say("------ 7. Memory leak check: does the heap go back down after we let go of the book? ------");
        long baseline = usedHeap();
        BookEngine e = new BookEngine(BookEngine.readFile(path));
        long during = usedHeap();
        sink += e.tokens.size();
        e.release();
        e = null;
        long after = usedHeap();
        say("Heap before loading : " + f(baseline / 1048576.0, 2) + " MB");
        say("Heap with the book  : " + f(during / 1048576.0, 2) + " MB   (all structures together use about "
                + f((during - baseline) / 1048576.0, 2) + " MB)");
        say("Heap after release(): " + f(after / 1048576.0, 2) + " MB   (difference to start: "
                + f((after - baseline) / 1048576.0, 2) + " MB)");
        record("release", "heap", "before_mb", baseline / 1048576.0);
        record("release", "heap", "during_mb", during / 1048576.0);
        record("release", "heap", "after_mb", after / 1048576.0);
    }
}
