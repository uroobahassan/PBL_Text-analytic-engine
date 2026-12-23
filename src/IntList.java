/**
 * IntList - a growable array of plain ints (no boxing, so it uses much less memory
 * than a list of Integer objects). Used for the page numbers in the inverted index.
 *
 * The page numbers are added while we read the book from start to end, so the list
 * is always sorted. That lets us use binary search on it (lowerBound / upperBound).
 */
public class IntList {
    private int[] data;
    private int size;

    public IntList() {
        data = new int[4];   // most words are rare, so start small to save memory
        size = 0;
    }

    public void add(int value) {
        if (size == data.length) {
            int[] bigger = new int[data.length * 2];
            for (int i = 0; i < size; i++) {
                bigger[i] = data[i];
            }
            data = bigger;
        }
        data[size] = value;
        size++;
    }

    public int get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("index " + index + ", size " + size);
        }
        return data[index];
    }

    public int size() {
        return size;
    }

    /** Index of the FIRST element that is >= value (size if there is none). Binary search, O(log n). */
    public int lowerBound(int value) {
        int lo = 0;
        int hi = size;                 // search in [lo, hi)
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (data[mid] < value) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    /** Index of the FIRST element that is > value (size if there is none). Binary search, O(log n). */
    public int upperBound(int value) {
        int lo = 0;
        int hi = size;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (data[mid] <= value) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }
}
