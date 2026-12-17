package io.github.xalzeroph.livingvillages.production;

import io.github.xalzeroph.livingvillages.economy.Inventory;
import io.github.xalzeroph.livingvillages.economy.Recipe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Executes demand-driven production in host-defined priority order. */
public final class ProductionScheduler {
    public record Job(String id, Inventory inventory, Recipe recipe,
                      Map<String, Long> targets, long workPerBatch, long priority) {
        public Job {
            Objects.requireNonNull(id);
            Objects.requireNonNull(inventory);
            Objects.requireNonNull(recipe);
            targets = Map.copyOf(targets);
            if (workPerBatch <= 0) throw new IllegalArgumentException("Work per batch must be positive");
        }
    }
    public record Execution(String jobId, long batches, long work) {}
    public record Result(List<Execution> executions, long workRemaining) {
        public Result { executions = List.copyOf(executions); }
    }
    private ProductionScheduler() {}

    public static Result execute(List<Job> jobs, long availableWork) {
        return execute(jobs, availableWork, null);
    }

    /** Restrict jobs to the work supplied by their assigned workers. */
    public static Result executeAssigned(List<Job> jobs, long availableWork,
            Map<String, String> assignments, Map<String, Long> workerWork) {
        if (availableWork < 0) throw new IllegalArgumentException("Negative work");
        var limits = new HashMap<String, Long>();
        assignments.forEach((worker, job) -> {
            long work = workerWork.getOrDefault(worker, 0L);
            if (work < 0) throw new IllegalArgumentException("Negative worker capacity");
            long current = limits.getOrDefault(job, 0L);
            limits.put(job, current + Math.min(work, availableWork - current));
        });
        return execute(jobs, availableWork, limits);
    }

    private static Result execute(List<Job> jobs, long availableWork, Map<String, Long> limits) {
        if (availableWork < 0) throw new IllegalArgumentException("Negative work");
        var ordered = new ArrayList<>(jobs);
        ordered.sort(Comparator.comparingLong(Job::priority).reversed().thenComparing(Job::id));
        var completed = new ArrayList<Execution>();
        long remaining = availableWork;
        for (var job : ordered) {
            if (remaining == 0) break;
            long allowed = limits == null ? remaining : Math.min(remaining, limits.getOrDefault(job.id(), 0L));
            long budget = allowed / job.workPerBatch();
            if (budget == 0) continue;
            long batches = ProductionDemand.produce(job.inventory(), job.recipe(), job.targets(), budget);
            if (batches > 0) {
                long used = batches * job.workPerBatch();
                remaining -= used;
                if (limits != null) limits.compute(job.id(), (id, work) -> work - used);
                completed.add(new Execution(job.id(), batches, used));
            }
        }
        return new Result(completed, remaining);
    }
}
