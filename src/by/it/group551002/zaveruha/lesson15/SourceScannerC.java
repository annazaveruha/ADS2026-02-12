
package by.it.group551002.zaveruha.lesson15;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CodingErrorAction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class SourceScannerC {

    private static final int LIMIT = 9;
    private static final int INF = 10;

    static class FileInfo {
        String path;
        String text;
        long[] grams;
        int index;

        FileInfo(String path, String text, int index) {
            this.path = path;
            this.text = text;
            this.index = index;
            this.grams = makeGrams(text);
        }
    }

    private static String readFile(Path path) throws IOException {
        byte[] bytes = Files.readAllBytes(path);

        return StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE)
                .decode(ByteBuffer.wrap(bytes))
                .toString();
    }

    private static boolean isDeclaration(String line) {
        int i = 0;

        while (i < line.length() && line.charAt(i) < 33) {
            i++;
        }

        String s = line.substring(i);

        return (s.startsWith("package") &&
                s.length() > 7 && s.charAt(7) < 33)
                ||
                (s.startsWith("import") &&
                        s.length() > 6 && s.charAt(6) < 33);
    }

    private static String removePackageImports(String text) {
        StringBuilder result = new StringBuilder();

        int start = 0;

        while (start < text.length()) {
            int end = text.indexOf('\n', start);

            if (end == -1) {
                end = text.length();
            }

            String line = text.substring(start, end);

            if (!isDeclaration(line)) {
                result.append(line);
            }

            if (end < text.length()) {
                result.append('\n');
            }

            start = end + 1;
        }

        return result.toString();
    }

    private static boolean isEscaped(String text, int index) {
        int count = 0;

        for (int i = index - 1; i >= 0 && text.charAt(i) == '\\'; i--) {
            count++;
        }

        return count % 2 != 0;
    }

    private static String removeComments(String text) {
        StringBuilder result = new StringBuilder();

        int NORMAL = 0;
        int STRING = 1;
        int CHARACTER = 2;
        int LINE_COMMENT = 3;
        int BLOCK_COMMENT = 4;
        int TEXT_BLOCK = 5;

        int state = NORMAL;
        int i = 0;

        while (i < text.length()) {
            char c = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : 0;

            if (state == NORMAL) {
                if (c == '/' && next == '/') {
                    result.append(' ');
                    state = LINE_COMMENT;
                    i += 2;
                } else if (c == '/' && next == '*') {
                    result.append(' ');
                    state = BLOCK_COMMENT;
                    i += 2;
                } else if (c == '"' && i + 2 < text.length()
                        && text.charAt(i + 1) == '"'
                        && text.charAt(i + 2) == '"') {
                    result.append("\"\"\"");
                    state = TEXT_BLOCK;
                    i += 3;
                } else if (c == '"') {
                    result.append(c);
                    state = STRING;
                    i++;
                } else if (c == '\'') {
                    result.append(c);
                    state = CHARACTER;
                    i++;
                } else {
                    result.append(c);
                    i++;
                }
            } else if (state == STRING) {
                result.append(c);
                i++;

                if (c == '\\' && i < text.length()) {
                    result.append(text.charAt(i));
                    i++;
                } else if (c == '"') {
                    state = NORMAL;
                }
            } else if (state == CHARACTER) {
                result.append(c);
                i++;

                if (c == '\\' && i < text.length()) {
                    result.append(text.charAt(i));
                    i++;
                } else if (c == '\'') {
                    state = NORMAL;
                }
            } else if (state == LINE_COMMENT) {
                if (c == '\n' || c == '\r') {
                    result.append(c);
                    state = NORMAL;
                }
                i++;
            } else if (state == BLOCK_COMMENT) {
                if (c == '*' && next == '/') {
                    state = NORMAL;
                    i += 2;
                } else {
                    if (c == '\n' || c == '\r') {
                        result.append(c);
                    }
                    i++;
                }
            } else if (state == TEXT_BLOCK) {
                if (c == '"' && i + 2 < text.length()
                        && text.charAt(i + 1) == '"'
                        && text.charAt(i + 2) == '"'
                        && !isEscaped(text, i)) {
                    result.append("\"\"\"");
                    state = NORMAL;
                    i += 3;
                } else {
                    result.append(c);
                    i++;
                }
            }
        }

        return result.toString();
    }

    private static String normalizeWhitespace(String text) {
        StringBuilder result = new StringBuilder();

        boolean previousWhitespace = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            if (c < 33) {
                if (!previousWhitespace) {
                    result.append(' ');
                    previousWhitespace = true;
                }
            } else {
                result.append(c);
                previousWhitespace = false;
            }
        }

        int start = 0;
        int end = result.length();

        while (start < end && result.charAt(start) == ' ') {
            start++;
        }

        while (end > start && result.charAt(end - 1) == ' ') {
            end--;
        }

        return result.substring(start, end);
    }

    private static long[] makeGrams(String text) {
        if (text.length() < 3) {
            return new long[0];
        }

        long[] grams = new long[text.length() - 2];

        for (int i = 0; i < grams.length; i++) {
            grams[i] = ((long) text.charAt(i) << 32)
                    | ((long) text.charAt(i + 1) << 16)
                    | text.charAt(i + 2);
        }

        Arrays.sort(grams);
        return grams;
    }

    private static boolean gramsCanMatch(long[] a, long[] b) {
        int i = 0;
        int j = 0;
        int difference = 0;

        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                i++;
                j++;
            } else if (a[i] < b[j]) {
                difference++;
                i++;
            } else {
                difference++;
                j++;
            }

            if (difference > 54) {
                return false;
            }
        }

        difference += a.length - i;
        difference += b.length - j;

        return difference <= 54;
    }

    private static int levenshtein(String a, String b) {
        int n = a.length();
        int m = b.length();

        if (Math.abs(n - m) > LIMIT) {
            return INF;
        }

        int prefix = 0;

        while (prefix < n && prefix < m
                && a.charAt(prefix) == b.charAt(prefix)) {
            prefix++;
        }

        a = a.substring(prefix);
        b = b.substring(prefix);

        n = a.length();
        m = b.length();

        while (n > 0 && m > 0
                && a.charAt(n - 1) == b.charAt(m - 1)) {
            n--;
            m--;
        }

        if (Math.abs(n - m) > LIMIT) {
            return INF;
        }

        if (n == 0) {
            return m <= LIMIT ? m : INF;
        }

        if (m == 0) {
            return n <= LIMIT ? n : INF;
        }

        int[] previous = new int[m + 1];
        int[] current = new int[m + 1];

        Arrays.fill(previous, INF);

        for (int j = 0; j <= Math.min(m, LIMIT); j++) {
            previous[j] = j;
        }

        for (int i = 1; i <= n; i++) {
            int left = Math.max(1, i - LIMIT);
            int right = Math.min(m, i + LIMIT);

            current[left - 1] = INF;

            if (i <= LIMIT) {
                current[0] = i;
            } else {
                current[0] = INF;
            }

            int minimum = INF;

            for (int j = left; j <= right; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;

                int deletion = previous[j] + 1;
                int insertion = current[j - 1] + 1;
                int replacement = previous[j - 1] + cost;

                current[j] = Math.min(
                        Math.min(deletion, insertion),
                        replacement
                );

                minimum = Math.min(minimum, current[j]);
            }

            if (right < m) {
                current[right + 1] = INF;
            }

            if (minimum >= INF) {
                return INF;
            }

            int[] temp = previous;
            previous = current;
            current = temp;
        }

        return previous[m];
    }

    public static void main(String[] args) {
        Path root = Path.of("src");

        if (!Files.exists(root)) {
            return;
        }

        List<FileInfo> files = new ArrayList<>();

        try (var walk = Files.walk(root)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .forEach(path -> {
                        try {
                            String original = readFile(path);

                            if (original.contains("@Test") ||
                                    original.contains("org.junit.Test")) {
                                return;
                            }

                            String processed = removeComments(original);
                            processed = removePackageImports(processed);
                            processed = normalizeWhitespace(processed);

                            String relativePath = root.relativize(path).toString();

                            files.add(new FileInfo(
                                    relativePath,
                                    processed,
                                    files.size()
                            ));

                        } catch (IOException ignored) {
                        }
                    });

        } catch (IOException ignored) {
            return;
        }

        files.sort(Comparator.comparing(f -> f.path));

        for (int i = 0; i < files.size(); i++) {
            files.get(i).index = i;
        }

        List<FileInfo> byLength = new ArrayList<>(files);

        byLength.sort(Comparator
                .comparingInt((FileInfo f) -> f.text.length())
                .thenComparing(f -> f.path));

        List<List<Integer>> copies = new ArrayList<>();

        for (int i = 0; i < files.size(); i++) {
            copies.add(new ArrayList<>());
        }

        for (int i = 0; i < byLength.size(); i++) {
            FileInfo first = byLength.get(i);

            for (int j = i + 1; j < byLength.size(); j++) {
                FileInfo second = byLength.get(j);

                if (second.text.length() - first.text.length() > LIMIT) {
                    break;
                }

                if (!gramsCanMatch(first.grams, second.grams)) {
                    continue;
                }

                if (levenshtein(first.text, second.text) < 10) {
                    copies.get(first.index).add(second.index);
                    copies.get(second.index).add(first.index);
                }
            }
        }

        for (int i = 0; i < files.size(); i++) {
            List<Integer> similar = copies.get(i);

            if (similar.isEmpty()) {
                continue;
            }

            similar.sort(Integer::compareTo);

            System.out.println(files.get(i).path);

            for (int index : similar) {
                System.out.println(files.get(index).path);
            }
        }
    }
}
