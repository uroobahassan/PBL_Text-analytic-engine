/**
 * Tokenizer - cleans the raw book text and cuts it into words ("tokens").
 *
 * Cleaning rules (same everywhere in the project):
 *  1. Only the letters a-z are kept, and everything is made lower case.
 *  2. An apostrophe is kept ONLY inside a word (don't, husband's). Quotes at the
 *     start or end of a word are thrown away. The curly apostrophe is treated like a normal one.
 *  3. Everything else (spaces, digits, punctuation, hy5phens, other symbols) separates words.
 *     So "side-saddle" becomes two words: "side" and "saddle".
 *  4. Empty text, or text with no letters, gives zero words (no crash).
 *
 * Time: O(length of the text), one pass.
 */
public final class Tokenizer {
    private Tokenizer() { }

    public static boolean isLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    public static char toLower(char c) {
        return (c >= 'A' && c <= 'Z') ? (char) (c + 32) : c;
    }

    public static boolean isApostrophe(char c) {
        return c == '\'' || c == '’' || c == '‘';
    }

    /**
     * True if the apostrophe at position i is inside a word: there must be letters
     * before it (tokenLength > 0) and a letter right after it.
     */
    public static boolean isInnerApostrophe(String text, int i, int tokenLength) {
        return isApostrophe(text.charAt(i))
                && tokenLength > 0
                && i + 1 < text.length()
                && isLetter(text.charAt(i + 1));
    }

    /** Split the whole text into clean lower-case words, in the order they appear. */
    public static DynamicArray<String> tokenize(String text) {
        DynamicArray<String> tokens = new DynamicArray<String>(Math.max(16, text.length() / 6));
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (isLetter(c)) {
                current.append(toLower(c));
            } else if (isInnerApostrophe(text, i, current.length())) {
                current.append('\'');
            } else if (current.length() > 0) {
                tokens.add(current.toString());
                current.setLength(0);
            }
        }
        if (current.length() > 0) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    /**
     * Clean one search word typed by the user ("Horse!" -> "horse").
     * If the user typed several words we use the first one. Returns "" if nothing is left.
     */
    public static String normalizeWord(String query) {
        if (query == null) {
            return "";
        }
        DynamicArray<String> t = tokenize(query);
        return t.isEmpty() ? "" : t.get(0);
    }

    /**
     * Clean a prefix typed by the user. Like normalizeWord, but a trailing apostrophe
     * is kept (the user may be in the middle of typing "dog'").
     */
    public static String normalizePrefix(String query) {
        if (query == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < query.length(); i++) {
            char c = query.charAt(i);
            if (isLetter(c)) {
                sb.append(toLower(c));
            } else if (isApostrophe(c) && sb.length() > 0) {
                sb.append('\'');
            } else if (sb.length() > 0) {
                break;   // stop at the first space or symbol after the prefix started
            }
        }
        return sb.toString();
    }
}
