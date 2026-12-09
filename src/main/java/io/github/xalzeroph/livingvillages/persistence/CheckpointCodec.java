package io.github.xalzeroph.livingvillages.persistence;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;

/** Stream and atomic file encoding for complete logistics checkpoints. */
public final class CheckpointCodec {
    private static final int MAGIC = 0x4C564350;
    private static final int VERSION = 1;
    private CheckpointCodec() {}

    public static void write(ScheduledCheckpoint checkpoint, OutputStream output) throws IOException {
        var data = new DataOutputStream(output);
        data.writeInt(MAGIC);
        data.writeInt(VERSION);
        data.writeLong(checkpoint.tick());
        SnapshotCodec.write(checkpoint.economy(), data);
        data.writeInt(checkpoint.arrivals().size());
        for (var event : checkpoint.arrivals()) {
            data.writeInt(event.shipmentIndex());
            data.writeLong(event.dueTick());
        }
        data.flush();
    }

    public static ScheduledCheckpoint read(InputStream input) throws IOException {
        var data = new DataInputStream(input);
        if (data.readInt() != MAGIC || data.readInt() != VERSION) throw new IOException("Unsupported checkpoint");
        long tick = data.readLong();
        var economy = SnapshotCodec.read(data);
        int count = data.readInt();
        if (count < 0 || count > economy.shipments().size()) throw new IOException("Invalid arrival count");
        var arrivals = new ArrayList<ScheduledCheckpoint.Pending>();
        var seen = new HashSet<Integer>();
        for (int i = 0; i < count; i++) {
            int index = data.readInt();
            long due = data.readLong();
            if (index < 0 || index >= economy.shipments().size() || !seen.add(index)) {
                throw new IOException("Invalid arrival shipment reference");
            }
            arrivals.add(new ScheduledCheckpoint.Pending(index, due));
        }
        return new ScheduledCheckpoint(tick, economy, arrivals);
    }

    public static void save(Path destination, ScheduledCheckpoint checkpoint) throws IOException {
        SnapshotStore.writeAtomically(destination, output -> write(checkpoint, output));
    }

    public static ScheduledCheckpoint load(Path source) throws IOException {
        try (var input = new BufferedInputStream(Files.newInputStream(source))) { return read(input); }
    }
}
