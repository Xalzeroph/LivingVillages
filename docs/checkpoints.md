# Logistics checkpoints

Build the Java 21 core with `python tools/build.py`. The host can save a
`ScheduledCheckpoint` using `CheckpointCodec.save`.

Inspect a checkpoint without modifying it:

```sh
java -cp build/livingvillages.jar io.github.xalzeroph.livingvillages.cli.CheckpointTool inspect state.bin
```

Advance all scheduled arrivals through a host-provided simulation tick and
save the resulting checkpoint:

```sh
java -cp build/livingvillages.jar io.github.xalzeroph.livingvillages.cli.CheckpointTool advance state.bin 120 next.bin
```

This operation processes logistics arrival events, not villager behavior or
production. Blocked arrivals remain in transit and must be explicitly
rescheduled by the host. It prints each processed arrival's outcome. Inspect
lists the current shipment indices and scheduled ticks. Use the index in
the inspected checkpoint to schedule or reschedule an in-transit shipment:

~~~sh
java -cp build/livingvillages.jar io.github.xalzeroph.livingvillages.cli.CheckpointTool schedule next.bin 0 150 retry.bin
~~~

Indices refer to the particular checkpoint being edited. The schedule
command preserves cargo and the current tick; it only changes the arrival
event.
