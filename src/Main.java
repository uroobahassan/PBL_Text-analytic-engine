import java.io.IOException;
import java.util.Scanner;

/**
 * Main - menu program for the Text Analytics Engine.
 *
 * Run:  java -cp out Main data\horsewoman.txt          (interactive menu)
 *       java -cp out Main data\horsewoman.txt --demo   (prints an example of every task)
 */
public class Main {

    public static void main(String[] args) throws IOException {
        String path = args.length > 0 ? args[0] : "data/horsewoman.txt";
        boolean demo = args.length > 1 && args[1].equals("--demo");

        System.out.println("Loading " + path + " ...");
        long t0 = System.nanoTime();
        BookEngine engine = new BookEngine(BookEngine.readFile(path));
        double ms = (System.nanoTime() - t0) / 1e6;
        System.out.println("Done in " + String.format("%.1f", ms) + " ms.");
        System.out.println();

        if (demo) {
            runDemo(engine);
        } else {
            runMenu(engine);
        }
    }

    // ---------------------------------------------------------------- menu

    private static void runMenu(BookEngine engine) {
        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.println("=========== Text Analytics Engine - The Horsewoman ===========");
            System.out.println(" 1. Book statistics and most frequent words");
            System.out.println(" 2. Neighbors of a word (what comes before / after)");
            System.out.println(" 3. Auto-complete (words that start with ...)");
            System.out.println(" 4. Search a word inside a page range");
            System.out.println(" 5. Did you mean...? (similar words by edit distance)");
            System.out.println(" 0. Exit");
            System.out.print("Choose: ");
            if (!in.hasNextLine()) {
                return;
            }
            String choice = in.nextLine().trim();
            System.out.println();
            if (choice.equals("0")) {
                System.out.println("Bye!");
                return;
            } else if (choice.equals("1")) {
                int n = askInt(in, "How many top words? ", 10);
                showStats(engine, n);
            } else if (choice.equals("2")) {
                showNeighbors(engine, ask(in, "Word: "), 10);
            } else if (choice.equals("3")) {
                showPrefix(engine, ask(in, "Prefix: "), 20);
            } else if (choice.equals("4")) {
                String w = ask(in, "Word: ");
                int s = askInt(in, "Start page: ", 1);
                int e = askInt(in, "End page: ", engine.index.totalPages());
                showRange(engine, w, s, e);
            } else if (choice.equals("5")) {
                String w = ask(in, "Word: ");
                int d = askInt(in, "Max edit distance (1-3): ", 2);
                showSimilar(engine, w, d, 10);
            } else {
                System.out.println("Please type a number from 0 to 5.");
            }
            System.out.println();
        }
    }

    private static String ask(Scanner in, String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine() : "";
    }

    /** Read a number; if the user types nothing or something wrong we use the default. */
    private static int askInt(Scanner in, String prompt, int fallback) {
        String s = ask(in, prompt).trim();
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException ex) {
            System.out.println("(using " + fallback + ")");
            return fallback;
        }
    }

    // ---------------------------------------------------------------- the five screens

    static void showStats(BookEngine engine, int n) {
        System.out.println("Total words  : " + engine.frequency.totalWords());
        System.out.println("Unique words : " + engine.frequency.uniqueWords());
        System.out.println("Pages (" + InvertedIndex.WORDS_PER_PAGE + " words each): " + engine.index.totalPages());
        DynamicArray<WordCount> top = engine.frequency.topN(n);
        System.out.println("Top " + top.size() + " words:");
        for (int i = 0; i < top.size(); i++) {
            System.out.println(String.format("  %2d. %-12s %d", i + 1, top.get(i).word, top.get(i).count));
        }
    }

    static void showNeighbors(BookEngine engine, String word, int limit) {
        NeighborGraph.Result r = engine.neighbors.getNeighbors(word);
        if (!r.found) {
            System.out.println("\"" + word.trim() + "\" is not in the book.");
            return;
        }
        System.out.println("Words that come BEFORE \"" + Tokenizer.normalizeWord(word) + "\":");
        printWordCounts(r.before, limit, " -> " + Tokenizer.normalizeWord(word));
        System.out.println("Words that come AFTER \"" + Tokenizer.normalizeWord(word) + "\":");
        printWordCounts(r.after, limit, null);
    }

    private static void printWordCounts(DynamicArray<WordCount> list, int limit, String suffix) {
        if (list.isEmpty()) {
            System.out.println("  (none)");
        }
        for (int i = 0; i < list.size() && i < limit; i++) {
            System.out.println("  " + list.get(i).word + (suffix == null ? "" : suffix) + " : " + list.get(i).count);
        }
        if (list.size() > limit) {
            System.out.println("  ... and " + (list.size() - limit) + " more");
        }
    }

    static void showPrefix(BookEngine engine, String prefix, int limit) {
        DynamicArray<String> words = engine.trie.getWordsWithPrefix(prefix, 0);
        if (words.isEmpty()) {
            System.out.println("No words start with \"" + prefix.trim() + "\" (or the prefix was empty).");
            return;
        }
        System.out.println(words.size() + " words start with \"" + Tokenizer.normalizePrefix(prefix) + "\". First " + Math.min(limit, words.size()) + ":");
        for (int i = 0; i < words.size() && i < limit; i++) {
            System.out.println("  " + words.get(i));
        }
    }

    static void showRange(BookEngine engine, String word, int start, int end) {
        InvertedIndex.RangeResult r = engine.index.searchInPageRange(word, start, end);
        if (!r.validRange) {
            System.out.println("The start page (" + start + ") is bigger than the end page (" + end + ").");
            return;
        }
        if (!r.wordFound) {
            System.out.println("\"" + word.trim() + "\" is not in the book.");
            return;
        }
        System.out.println("\"" + Tokenizer.normalizeWord(word) + "\" appears " + r.occurrences + " time(s) on pages "
                + r.startPage + " to " + r.endPage + " (book has " + engine.index.totalPages() + " pages).");
        if (r.occurrences == 0) {
            return;
        }
        StringBuilder sb = new StringBuilder("  Pages: ");
        for (int i = 0; i < r.pages.size() && i < 30; i++) {
            sb.append(i == 0 ? "" : ", ").append(r.pages.get(i));
        }
        if (r.pages.size() > 30) {
            sb.append(", ... (").append(r.pages.size()).append(" pages in total)");
        }
        System.out.println(sb);
    }

    static void showSimilar(BookEngine engine, String word, int maxDistance, int limit) {
        DynamicArray<Suggestion> list = engine.trie.suggest(word, maxDistance);
        if (list.isEmpty()) {
            System.out.println("No words within edit distance " + maxDistance + " of \"" + word.trim() + "\".");
            return;
        }
        System.out.println("Words close to \"" + Tokenizer.normalizeWord(word) + "\" (distance, times in book):");
        for (int i = 0; i < list.size() && i < limit; i++) {
            Suggestion s = list.get(i);
            System.out.println(String.format("  %-14s distance %d   appears %d", s.word, s.distance, s.frequency));
        }
    }

    // ---------------------------------------------------------------- demo

    private static void runDemo(BookEngine engine) {
        System.out.println("---- TASK 1: statistics ----");
        showStats(engine, 10);
        System.out.println("\n---- TASK 2: neighbors of \"saddle\" ----");
        showNeighbors(engine, "saddle", 6);
        System.out.println("\n---- TASK 3: words starting with \"gall\" ----");
        showPrefix(engine, "gall", 10);
        System.out.println("\n---- TASK 4: \"horse\" on pages 100 to 200 ----");
        showRange(engine, "horse", 100, 200);
        System.out.println("\n---- Edge cases ----");
        showNeighbors(engine, "zebracorn", 5);
        showPrefix(engine, "", 5);
        showRange(engine, "horse", 200, 100);
        showRange(engine, "horse", -5, 3);
        System.out.println("\n---- BONUS: did you mean \"gallup\"? ----");
        showSimilar(engine, "gallup", 2, 6);
    }
}
