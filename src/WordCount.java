/** A word together with a number (how many times it appears). Sorts by count, highest first. */
public class WordCount implements Orderable<WordCount> {
    public final String word;
    public final int count;

    public WordCount(String word, int count) {
        this.word = word;
        this.count = count;
    }

    /** Higher count first; if the counts are equal, alphabetical order. */
    @Override
    public int compareRank(WordCount other) {
        if (count != other.count) {
            return count > other.count ? -1 : 1;
        }
        return word.compareTo(other.word);
    }
}
