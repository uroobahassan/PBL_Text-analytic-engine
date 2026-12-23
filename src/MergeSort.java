/**
 * MergeSort - our own sorting routine (we do not use Arrays.sort / Collections.sort).
 *
 * Split the list in two halves, sort each half, then merge the two sorted halves.
 * It is stable (equal items keep their order) and has no bad worst case.
 *
 * Time:  O(n log n) in best, average and worst case
 * Space: O(n) extra for the temporary array
 */
public final class MergeSort {
    private MergeSort() { }

    @SuppressWarnings("unchecked")
    public static <T extends Orderable<T>> void sort(DynamicArray<T> list) {
        int n = list.size();
        if (n < 2) {
            return;
        }
        Object[] a = new Object[n];
        for (int i = 0; i < n; i++) {
            a[i] = list.get(i);
        }
        Object[] tmp = new Object[n];
        sortRange(a, tmp, 0, n);
        for (int i = 0; i < n; i++) {
            list.set(i, (T) a[i]);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Orderable<T>> void sortRange(Object[] a, Object[] tmp, int lo, int hi) {
        if (hi - lo < 2) {
            return;
        }
        int mid = lo + (hi - lo) / 2;
        MergeSort.<T>sortRange(a, tmp, lo, mid);
        MergeSort.<T>sortRange(a, tmp, mid, hi);

        int i = lo, j = mid, k = lo;
        while (i < mid && j < hi) {
            // "<= 0" takes from the left half on ties, which keeps the sort stable
            if (((T) a[i]).compareRank((T) a[j]) <= 0) {
                tmp[k++] = a[i++];
            } else {
                tmp[k++] = a[j++];
            }
        }
        while (i < mid) {
            tmp[k++] = a[i++];
        }
        while (j < hi) {
            tmp[k++] = a[j++];
        }
        for (int x = lo; x < hi; x++) {
            a[x] = tmp[x];
        }
    }
}
