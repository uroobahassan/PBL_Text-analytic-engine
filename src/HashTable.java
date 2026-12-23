/**
 * HashTable - our own hash table from scratch (String key -> value of any type).
 *
 * How it works:
 *  - An array of "buckets". A hash function turns the word into a number, and that
 *    number decides which bucket the word goes to.
 *  - Two different words can land in the same bucket (a collision). We handle this with
 *    "chaining": every bucket is a small linked list of entries.
 *  - When the table gets more than 75% full (load factor), we double the number of
 *    buckets and move the entries over (rehash). This keeps the chains short.
 *
 * Time:  put/get average O(1) (plus O(L) to hash a word of length L).
 *        Worst case O(n) if every key collides into one bucket (very unlikely with a good hash).
 * Space: O(n + number of buckets)
 */
public class HashTable<V> {

    /** One key/value pair. 'next' links to the next entry in the same bucket. */
    public static final class Entry<V> {
        public final String key;
        public V value;
        final int hash;
        Entry<V> next;

        Entry(String key, int hash, V value, Entry<V> next) {
            this.key = key;
            this.hash = hash;
            this.value = value;
            this.next = next;
        }
    }

    private static final int START_BUCKETS = 16;      // always a power of two
    private static final double MAX_LOAD = 0.75;

    private Entry<V>[] buckets;
    private int size;

    @SuppressWarnings({"unchecked", "rawtypes"})
    public HashTable() {
        buckets = (Entry<V>[]) new Entry[START_BUCKETS];
        size = 0;
    }

    /** FNV-1a hash (a simple, well known string hash), written by hand. */
    static int hash(String key) {
        int h = 0x811C9DC5;
        for (int i = 0; i < key.length(); i++) {
            h ^= key.charAt(i);
            h *= 16777619;
        }
        return h ^ (h >>> 16);   // mix the high bits into the low bits (we only use the low bits)
    }

    private static int indexFor(int hash, int bucketCount) {
        return hash & (bucketCount - 1);   // same as hash % bucketCount, because bucketCount is a power of 2
    }

    public Entry<V> getEntry(String key) {
        int h = hash(key);
        Entry<V> e = buckets[indexFor(h, buckets.length)];
        while (e != null) {
            if (e.hash == h && e.key.equals(key)) {
                return e;
            }
            e = e.next;
        }
        return null;
    }

    public V get(String key) {
        Entry<V> e = getEntry(key);
        return e == null ? null : e.value;
    }

    public boolean containsKey(String key) {
        return getEntry(key) != null;
    }

    /** Insert a new key, or replace the value if the key already exists. */
    public void put(String key, V value) {
        Entry<V> existing = getEntry(key);
        if (existing != null) {
            existing.value = value;
            return;
        }
        if (size + 1 > buckets.length * MAX_LOAD) {
            resize();
        }
        int h = hash(key);
        int i = indexFor(h, buckets.length);
        buckets[i] = new Entry<V>(key, h, value, buckets[i]);   // add at the front of the chain
        size++;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void resize() {
        Entry<V>[] old = buckets;
        Entry<V>[] bigger = (Entry<V>[]) new Entry[old.length * 2];
        for (int b = 0; b < old.length; b++) {
            Entry<V> e = old[b];
            while (e != null) {
                Entry<V> next = e.next;                       // remember before we change e.next
                int i = indexFor(e.hash, bigger.length);
                e.next = bigger[i];                           // reuse the same entry object (no copying)
                bigger[i] = e;
                e = next;
            }
        }
        buckets = bigger;
    }

    public int size() {
        return size;
    }

    public int bucketCount() {
        return buckets.length;
    }

    /** Longest chain in the table (a quick way to check the hash function spreads keys well). */
    public int longestChain() {
        int best = 0;
        for (int b = 0; b < buckets.length; b++) {
            int len = 0;
            for (Entry<V> e = buckets[b]; e != null; e = e.next) {
                len++;
            }
            if (len > best) {
                best = len;
            }
        }
        return best;
    }

    /** All entries in one array (order is not meaningful). */
    public DynamicArray<Entry<V>> entries() {
        DynamicArray<Entry<V>> all = new DynamicArray<Entry<V>>(Math.max(16, size));
        for (int b = 0; b < buckets.length; b++) {
            for (Entry<V> e = buckets[b]; e != null; e = e.next) {
                all.add(e);
            }
        }
        return all;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void clear() {
        buckets = (Entry<V>[]) new Entry[START_BUCKETS];
        size = 0;
    }
}
