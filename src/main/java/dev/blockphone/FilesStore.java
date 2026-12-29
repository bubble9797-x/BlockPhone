package dev.blockphone;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import static java.nio.file.StandardCopyOption.*;

public final class FilesStore {
    public static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();

    public static <T> T read(Path path, Class<T> type, T fallback) {
        if (Files.notExists(path)) return fallback;
        try (Reader input = Files.newBufferedReader(path)) {
            T value = JSON.fromJson(input, type);
            if (value == null) throw new IOException("Empty file " + path);
            return value;
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public static void save(Path path, Object data) {
        write(path, JSON.toJson(data));
    }

    public static void write(Path path, String content) {
        try {
            Files.createDirectories(path.toAbsolutePath().getParent());
            Path temp = Files.createTempFile(path.toAbsolutePath().getParent(), "phone", ".tmp");
            try {
                Files.writeString(temp, content, StandardCharsets.UTF_8);
                try { Files.move(temp, path, ATOMIC_MOVE, REPLACE_EXISTING); }
                catch (AtomicMoveNotSupportedException ex) { Files.move(temp, path, REPLACE_EXISTING); }
            } finally { Files.deleteIfExists(temp); }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
}
