/** Small helper interface so our own MergeSort can sort any kind of item. */
public interface Orderable<T> {
    /** Negative if this item should come BEFORE other, positive if AFTER, 0 if equal. */
    int compareRank(T other);
}
