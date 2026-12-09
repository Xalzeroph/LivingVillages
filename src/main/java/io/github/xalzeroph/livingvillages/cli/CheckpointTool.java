package io.github.xalzeroph.livingvillages.cli;

import io.github.xalzeroph.livingvillages.accounting.MaterialLedger;
import io.github.xalzeroph.livingvillages.persistence.CheckpointCodec;
import io.github.xalzeroph.livingvillages.persistence.ScheduledCheckpoint;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.TreeMap;

/** Inspect and advance a saved logistics checkpoint without a Minecraft host. */
public final class CheckpointTool {
    private CheckpointTool() {}

    public static void main(String[] args) throws Exception {
        run(args, System.out);
    }

    public static void run(String[] args, PrintStream output) throws Exception {
        if (args.length == 2 && args[0].equals("inspect")) {
            var checkpoint = CheckpointCodec.load(Path.of(args[1]));
            output.println("tick=" + checkpoint.tick());
            output.println("locations=" + checkpoint.economy().stocks().size());
            output.println("in_transit=" + checkpoint.economy().shipments().size());
            output.println("scheduled=" + checkpoint.arrivals().size());
            var due = new HashMap<Integer, Long>();
            checkpoint.arrivals().forEach(event -> due.put(event.shipmentIndex(), event.dueTick()));
            for (int index = 0; index < checkpoint.economy().shipments().size(); index++) {
                var shipment = checkpoint.economy().shipments().get(index);
                output.println("shipment[" + index + "] " + shipment.origin() + " -> "
                        + shipment.destination() + " due=" + (due.containsKey(index) ? due.get(index) : "unscheduled"));
            }
            new TreeMap<>(MaterialLedger.totals(checkpoint.economy())).forEach((resource, amount) ->
                    output.println(resource + "=" + amount));
            return;
        }
        if (args.length == 4 && args[0].equals("advance")) {
            var restored = CheckpointCodec.load(Path.of(args[1])).restore();
            long tick = Long.parseLong(args[2]);
            if (tick < restored.tick()) throw new IllegalArgumentException("Cannot move clock backwards");
            for (var result : restored.queue().deliverDue(tick)) {
                output.println(result.dueTick() + " " + result.outcome());
            }
            var next = ScheduledCheckpoint.capture(tick, restored.inventories(),
                    restored.shipments(), restored.queue());
            CheckpointCodec.save(Path.of(args[3]), next);
            output.println("tick=" + tick);
            return;
        }
        if (args.length == 5 && args[0].equals("schedule")) {
            var restored = CheckpointCodec.load(Path.of(args[1])).restore();
            int index = Integer.parseInt(args[2]);
            long due = Long.parseLong(args[3]);
            if (due < restored.tick()) throw new IllegalArgumentException("Cannot schedule in the past");
            var shipment = restored.shipments().get(index);
            if (!restored.queue().reschedule(shipment, due)) restored.queue().schedule(shipment, due);
            CheckpointCodec.save(Path.of(args[4]), ScheduledCheckpoint.capture(restored.tick(),
                    restored.inventories(), restored.shipments(), restored.queue()));
            output.println("shipment[" + index + "] due=" + due);
            return;
        }
        throw new IllegalArgumentException("Usage: inspect <checkpoint> | advance <input> <tick> <output>"
                + " | schedule <input> <shipment-index> <due-tick> <output>");
    }
}
