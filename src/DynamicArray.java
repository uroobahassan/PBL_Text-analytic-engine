/**
 * DynamicArray - our own growable array (like ArrayList, but written from scratch).
 *
 * Idea: keep a normal array inside. When it becomes full, make a new array that is
 * twice as big and copy everything across. Doubling means the copying cost is spread
 * over many add() calls, so add() is O(1) on average (amortized).
 *
 * Time:  get/set O(1), add O(1) amortized (O(n) on the single call that resizes)
 * Space: O(n)
 */
public class DynamicArray<T> {
    private Object[] data;
    private int size;

    public DynamicArray() {
        data = new Object[16];
        size = 0;
    }

    public DynamicArray(int startCapacity) {
        data = new Object[Math.max(1, startCapacity)];
        size = 0;
    }

    public void add(T item) {
        if (size == data.length) {
            grow();
        }
        data[size] = item;
        size++;
    }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        checkIndex(index);
        return (T) data[index];
    }

    public void set(int index, T item) {
        checkIndex(index);
        data[index] = item;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** Remove everything and let the garbage collector reclaim the old items. */
    public void clear() {
        for (int i = 0; i < size; i++) {
            data[i] = null;   // drop references so nothing is kept alive by accident
        }
        size = 0;
    }

    /** Copy of the first 'count' items as a new DynamicArray (used by the growth benchmark). */
    public DynamicArray<T> firstItems(int count) {
        int n = Math.min(count, size);
        DynamicArray<T> copy = new DynamicArray<T>(Math.max(16, n));
        for (int i = 0; i < n; i++) {
            copy.add(get(i));
        }
        return copy;
    }

    private void grow() {
        Object[] bigger = new Object[data.length * 2];
        for (int i = 0; i < size; i++) {
            bigger[i] = data[i];
        }
        data = bigger;
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("index " + index + ", size " + size);
        }
    }
}
