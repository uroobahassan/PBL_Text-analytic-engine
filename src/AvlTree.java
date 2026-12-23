/**
 * AvlTree - a self-balancing binary search tree, written from scratch (String key -> value).
 *
 * In a normal binary search tree, inserting words in alphabetical order makes a long
 * "stick" and searching becomes slow (O(n)). An AVL tree fixes this: after each insert
 * it checks that the left and right side of every node differ in height by at most 1.
 * If not, it "rotates" the nodes to bring the tree back in balance. So the height is
 * always about log2(n).
 *
 * Time:  insert / find O(log n) comparisons in the WORST case too (each comparison costs O(L) for a word of length L)
 * Space: O(n)
 */
public class AvlTree<V> {

    public static final class Node<V> {
        public final String key;
        public V value;
        Node<V> left;
        Node<V> right;
        int height = 1;

        Node(String key) {
            this.key = key;
        }
    }

    private Node<V> root;
    private int size;
    private Node<V> lastTouched;   // the node that the latest getOrCreate() found or made

    public int size() {
        return size;
    }

    public int height() {
        return heightOf(root);
    }

    private static int heightOf(Node<?> n) {
        return n == null ? 0 : n.height;
    }

    private static <V> void updateHeight(Node<V> n) {
        n.height = 1 + Math.max(heightOf(n.left), heightOf(n.right));
    }

    private static int balanceOf(Node<?> n) {
        return n == null ? 0 : heightOf(n.left) - heightOf(n.right);
    }

    /** Find a key. Returns null if it is not in the tree. Loop, no recursion. */
    public Node<V> find(String key) {
        Node<V> n = root;
        while (n != null) {
            int cmp = key.compareTo(n.key);
            if (cmp == 0) {
                return n;
            }
            n = cmp < 0 ? n.left : n.right;
        }
        return null;
    }

    /**
     * Return the node for this key. If the key is new, a node is created (its value is null,
     * the caller fills it in). One walk down the tree does both the search and the insert.
     */
    public Node<V> getOrCreate(String key) {
        root = insert(root, key);
        return lastTouched;
    }

    private Node<V> insert(Node<V> n, String key) {
        if (n == null) {
            size++;
            lastTouched = new Node<V>(key);
            return lastTouched;
        }
        int cmp = key.compareTo(n.key);
        if (cmp < 0) {
            n.left = insert(n.left, key);
        } else if (cmp > 0) {
            n.right = insert(n.right, key);
        } else {
            lastTouched = n;       // already there, nothing changes
            return n;
        }
        updateHeight(n);
        return rebalance(n);
    }

    private Node<V> rebalance(Node<V> n) {
        int balance = balanceOf(n);
        if (balance > 1) {                                  // left side too tall
            if (balanceOf(n.left) < 0) {
                n.left = rotateLeft(n.left);                // left-right case
            }
            return rotateRight(n);
        }
        if (balance < -1) {                                 // right side too tall
            if (balanceOf(n.right) > 0) {
                n.right = rotateRight(n.right);             // right-left case
            }
            return rotateLeft(n);
        }
        return n;
    }

    /**
     *     y                x
     *    / \              / \
     *   x   C    ==>     A   y
     *  / \                  / \
     * A   B                B   C
     */
    private Node<V> rotateRight(Node<V> y) {
        Node<V> x = y.left;
        y.left = x.right;
        x.right = y;
        updateHeight(y);
        updateHeight(x);
        return x;
    }

    /** Mirror image of rotateRight. */
    private Node<V> rotateLeft(Node<V> x) {
        Node<V> y = x.right;
        x.right = y.left;
        y.left = x;
        updateHeight(x);
        updateHeight(y);
        return y;
    }

    /** All keys in alphabetical order (in-order walk). */
    public DynamicArray<String> keysInOrder() {
        DynamicArray<String> keys = new DynamicArray<String>(Math.max(16, size));
        inOrder(root, keys);
        return keys;
    }

    private void inOrder(Node<V> n, DynamicArray<String> keys) {
        if (n == null) {
            return;
        }
        inOrder(n.left, keys);
        keys.add(n.key);
        inOrder(n.right, keys);
    }

    /** Self-check used by the tests: is it sorted and is every node balanced? */
    public boolean isValid() {
        return check(root, null, null) >= 0;
    }

    /** Returns the height, or -1 if something is wrong. */
    private int check(Node<V> n, String low, String high) {
        if (n == null) {
            return 0;
        }
        if (low != null && n.key.compareTo(low) <= 0) return -1;
        if (high != null && n.key.compareTo(high) >= 0) return -1;
        int l = check(n.left, low, n.key);
        int r = check(n.right, n.key, high);
        if (l < 0 || r < 0 || Math.abs(l - r) > 1) return -1;
        if (n.height != 1 + Math.max(l, r)) return -1;
        return 1 + Math.max(l, r);
    }
}
