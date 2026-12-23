/**
 * RawSearch - the "slow way" to answer the same question as the inverted index.
 * Only used to compare speed (Task 5) and to check that the index gives the right answer (tests).
 *
 * Both versions answer: how many times does the word appear between page 'start' and page 'end'?
 * Neither has an index, so both must read from the beginning of the book, counting words
 * to know which page they are on. They stop after the end page.
 *
 *  - countInTokens: walks the already-cleaned word list.            O(N)
 *  - countInText:   walks the raw book text, cleaning on the fly,   O(length of text)
 *                   without building any Strings. This is the real "raw text search".
 */
public final class RawSearch {
    private RawSearch() { }

    public static int countInTokens(DynamicArray<String> tokens, String word, int startPage, int endPage) {
        String w = Tokenizer.normalizeWord(word);
        if (w.length() == 0 || startPage > endPage) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < tokens.size(); i++) {
            int page = InvertedIndex.pageOf(i);
            if (page > endPage) {
                break;
            }
            if (page >= startPage && tokens.get(i).equals(w)) {
                count++;
            }
        }
        return count;
    }

    public static int countInText(String text, String word, int startPage, int endPage) {
        String w = Tokenizer.normalizeWord(word);
        if (w.length() == 0 || startPage > endPage) {
            return 0;
        }
        int count = 0;
        int wordIndex = 0;       // how many words we have finished so far
        int len = 0;             // length of the word we are reading now
        boolean matches = true;  // does the word we are reading still equal the search word?
        for (int i = 0; i <= text.length(); i++) {
            boolean endOfText = (i == text.length());
            char c = endOfText ? ' ' : text.charAt(i);
            char letter = 0;
            if (!endOfText && Tokenizer.isLetter(c)) {
                letter = Tokenizer.toLower(c);
            } else if (!endOfText && Tokenizer.isInnerApostrophe(text, i, len)) {
                letter = '\'';
            }
            if (letter != 0) {
                if (matches && !(len < w.length() && w.charAt(len) == letter)) {
                    matches = false;
                }
                len++;
            } else if (len > 0) {                      // a word just ended
                int page = InvertedIndex.pageOf(wordIndex);
                if (matches && len == w.length() && page >= startPage && page <= endPage) {
                    count++;
                }
                wordIndex++;
                len = 0;
                matches = true;
                if (page > endPage) {
                    break;
                }
            }
        }
        return count;
    }
}
