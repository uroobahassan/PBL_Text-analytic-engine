/** A "did you mean" answer: a word from the book, how far it is from what the user typed, and how common it is. */
public class Suggestion implements Orderable<Suggestion> {
    public final String word;
    public final int distance;
    public final int frequency;

    public Suggestion(String word, int distance, int frequency) {
        this.word = word;
        this.distance = distance;
        this.frequency = frequency;
    }

    /** Closest first; if the same distance, the more common word first; then alphabetical. */
    @Override
    public int compareRank(Suggestion o) {
        if (distance != o.distance) {
            return distance < o.distance ? -1 : 1;
        }
        if (frequency != o.frequency) {
            return frequency > o.frequency ? -1 : 1;
        }
        return word.compareTo(o.word);
    }
}
