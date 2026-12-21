
package by.it.group551002.zaveruha.lesson15;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CodingErrorAction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SourceScannerB {

    static class FileInfo {
        long size;
        String path;

        FileInfo(long size, String path) {
            this.size = size;
            this.path = path;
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

    private static String removeEmptyLines(String text) {
        StringBuilder result = new StringBuilder();

        int start = 0;

        while (start < text.length()) {
            int end = text.indexOf('\n', start);

            if (end == -1) {
                end = text.length();
            }

            String line = text.substring(start, end);

            boolean empty = true;

            for (int i = 0; i < line.length(); i++) {
                if (line.charAt(i) > 32) {
                    empty = false;
                    break;
                }
            }

            if (!empty) {
                result.append(line);
                if (end < text.length()) {
                    result.append('\n');
                }
            }

            start = end + 1;
        }

        return result.toString();
    }

    private static String trimControlCharacters(String text) {
        int start = 0;
        int end = text.length();

        while (start < end && text.charAt(start) < 33) {
            start++;
        }

        while (end > start && text.charAt(end - 1) < 33) {
            end--;
        }

        return text.substring(start, end);
    }

    public static void main(String[] args) {
        Path root = Path.of("src");
        List<FileInfo> files = new ArrayList<>();

        if (!Files.exists(root)) {
            return;
        }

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
                            processed = removeEmptyLines(processed);
                            processed = trimControlCharacters(processed);

                            long size = processed.getBytes(StandardCharsets.UTF_8).length;
                            String relativePath = root.relativize(path).toString();

                            files.add(new FileInfo(size, relativePath));

                        } catch (IOException ignored) {
                        }
                    });

        } catch (IOException ignored) {
            return;
        }

        files.sort(Comparator
                .comparingLong((FileInfo f) -> f.size)
                .thenComparing(f -> f.path));

        for (FileInfo file : files) {
            System.out.println(file.size + " " + file.path);
        }
    }
}
