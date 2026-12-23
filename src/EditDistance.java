/**
 * EditDistance - BONUS: how different are two words?
 *
 * The edit (Levenshtein) distance is the smallest number of single-letter changes
 * (insert a letter, delete a letter, or replace a letter) that turns one word into the other.
 *   horse -> house  = 1 (replace r with u)
 *   kitten -> sitting = 3
 *
 * Dynamic programming: row[j] = distance between the first i letters of a and the first j letters of b.
 * We only keep two rows, not the whole table.
 *
 * Time:  O(m * n) for words of length m and n
 * Space: O(n)
 */
public final class EditDistance {
    private EditDistance() { }

    public static int distance(String a, String b) {
        int n = b.length();
        int[] prev = new int[n + 1];
        int[] cur = new int[n + 1];
        for (int j = 0; j <= n; j++) {
            prev[j] = j;                       // turning "" into the first j letters of b = j inserts
        }
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;                        // turning i letters of a into "" = i deletes
            for (int j = 1; j <= n; j++) {
                int replaceCost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int best = prev[j - 1] + replaceCost;      // replace (or keep)
                if (prev[j] + 1 < best) best = prev[j] + 1;   // delete
                if (cur[j - 1] + 1 < best) best = cur[j - 1] + 1; // insert
                cur[j] = best;
            }
            int[] t = prev; prev = cur; cur = t;   // reuse the two arrays
        }
        return prev[n];
    }
}
