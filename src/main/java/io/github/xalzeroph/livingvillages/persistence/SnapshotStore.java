package io.github.xalzeroph.livingvillages.persistence;

import io.github.xalzeroph.livingvillages.logistics.SettlementSnapshot;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/** Durable snapshot file replacement, sharing the same stream codec as hosts. */
public final class SnapshotStore {
    @FunctionalInterface
    interface Writer { void write(OutputStream output) throws IOException; }

    private SnapshotStore() {}

    public static void save(Path destination, SettlementSnapshot snapshot) throws IOException {
        writeAtomically(destination, output -> SnapshotCodec.write(snapshot, output));
    }

    public static SettlementSnapshot load(Path source) throws IOException {
        try (var input = new BufferedInputStream(Files.newInputStream(source))) {
            return SnapshotCodec.read(input);
        }
    }

    static void writeAtomically(Path destination, Writer writer) throws IOException {
        Path target = destination.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), ".livingvillages-", ".tmp");
        try {
            try (var channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                var output = new BufferedOutputStream(Channels.newOutputStream(channel));
                writer.write(output);
                output.flush();
                channel.force(true);
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
