import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * BookEngine - ties everything together. Give it the text of a book and it builds
 * all the structures (Tasks 1-4). Main.java and Tests.java use this class.
 */
public class BookEngine {
    public String text;
    public DynamicArray<String> tokens;
    public WordFrequency frequency;      // Task 1
    public NeighborGraph neighbors;      // Task 2
    public Trie trie;                    // Task 3
    public InvertedIndex index;          // Task 4
    public DynamicArray<String> vocabulary;   // all unique words, alphabetical (used for the linear-scan comparison)

    /** Read a whole text file as UTF-8. Bad bytes (from the scan) never crash it - they become a replacement symbol. */
    public static String readFile(String path) throws IOException {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    public BookEngine(String text) {
        this.text = (text == null) ? "" : text;
        tokens = Tokenizer.tokenize(this.text);

        frequency = new WordFrequency();
        frequency.addAll(tokens);

        neighbors = new NeighborGraph();
        neighbors.build(tokens);

        trie = new Trie();
        DynamicArray<WordCount> vocab = frequency.vocabulary();
        for (int i = 0; i < vocab.size(); i++) {
            trie.insert(vocab.get(i).word, vocab.get(i).count);
        }

        index = new InvertedIndex();
        index.build(tokens);
        vocabulary = index.sortedWords();
    }

    /**
     * Let go of everything. Java has a garbage collector, so there is no free()/delete.
     * Memory is given back when nothing points to an object any more - so we remove the references.
     */
    public void release() {
        text = null;
        if (tokens != null) {
            tokens.clear();
        }
        tokens = null;
        frequency = null;
        neighbors = null;
        trie = null;
        index = null;
        vocabulary = null;
    }
}
