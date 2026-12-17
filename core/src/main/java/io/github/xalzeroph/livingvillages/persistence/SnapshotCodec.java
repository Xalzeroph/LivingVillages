package io.github.xalzeroph.livingvillages.persistence;

import io.github.xalzeroph.livingvillages.logistics.SettlementSnapshot;

import java.io.*;
import java.util.*;

/** A versioned, deterministic stream representation of detached economy state. */
public final class SnapshotCodec {
    private static final int MAGIC = 0x4C564543;
    private static final int VERSION = 1;
    private SnapshotCodec() {}

    public static void write(SettlementSnapshot snapshot, OutputStream output) throws IOException {
        var data = new DataOutputStream(output);
        data.writeInt(MAGIC);
        data.writeInt(VERSION);
        data.writeInt(snapshot.stocks().size());
        for (var entry : new TreeMap<>(snapshot.stocks()).entrySet()) {
            data.writeUTF(entry.getKey());
            writeAmounts(data, entry.getValue());
        }
        data.writeInt(snapshot.shipments().size());
        for (var shipment : snapshot.shipments()) {
            data.writeUTF(shipment.origin());
            data.writeUTF(shipment.destination());
            writeAmounts(data, shipment.cargo());
        }
        data.flush();
    }

    public static SettlementSnapshot read(InputStream input) throws IOException {
        var data = new DataInputStream(input);
        if (data.readInt() != MAGIC || data.readInt() != VERSION) throw new IOException("Unsupported snapshot format");
        var stocks = new HashMap<String, Map<String, Long>>();
        int locations = count(data);
        for (int i = 0; i < locations; i++) {
            String id = data.readUTF();
            if (stocks.putIfAbsent(id, readAmounts(data)) != null) throw new IOException("Duplicate inventory");
        }
        var shipments = new ArrayList<SettlementSnapshot.Transit>();
        int cargo = count(data);
        for (int i = 0; i < cargo; i++) {
            String origin = data.readUTF(), destination = data.readUTF();
            if (!stocks.containsKey(origin) || !stocks.containsKey(destination)) throw new IOException("Unknown shipment endpoint");
            var amounts = readAmounts(data);
            if (amounts.isEmpty()) throw new IOException("Empty cargo");
            shipments.add(new SettlementSnapshot.Transit(origin, destination, amounts));
        }
        return new SettlementSnapshot(stocks, shipments);
    }

    private static void writeAmounts(DataOutputStream output, Map<String, Long> amounts) throws IOException {
        output.writeInt(amounts.size());
        for (var entry : new TreeMap<>(amounts).entrySet()) {
            output.writeUTF(entry.getKey());
            output.writeLong(entry.getValue());
        }
    }

    private static Map<String, Long> readAmounts(DataInputStream input) throws IOException {
        var amounts = new HashMap<String, Long>();
        int size = count(input);
        for (int i = 0; i < size; i++) {
            String key = input.readUTF();
            long value = input.readLong();
            if (value <= 0 || amounts.putIfAbsent(key, value) != null) throw new IOException("Invalid quantity");
        }
        return amounts;
    }

    private static int count(DataInputStream input) throws IOException {
        int value = input.readInt();
        if (value < 0) throw new IOException("Negative entry count");
        return value;
    }
}
