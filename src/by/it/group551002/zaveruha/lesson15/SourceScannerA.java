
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

public class SourceScannerA {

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

                            String processed = removePackageImports(original);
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


