package io.github.xalzeroph.livingvillages.population;

import java.util.*;

/** Maximum-cardinality assignment of eligible workers to unit-capacity jobs. */
public final class WorkAssignment {
    private WorkAssignment() {}

    public static Map<String, String> match(Map<String, Set<String>> eligibility) {
        var workers = new ArrayList<>(eligibility.keySet());
        Collections.sort(workers);
        var jobs = new ArrayList<String>();
        var jobIndex = new HashMap<String, Integer>();
        int n = workers.size();
        int[][] edges = new int[n][];
        for (int i = 0; i < n; i++) {
            var eligible = new ArrayList<>(eligibility.get(workers.get(i)));
            Collections.sort(eligible);
            edges[i] = new int[eligible.size()];
            for (int j = 0; j < eligible.size(); j++) {
                String job = eligible.get(j);
                Integer index = jobIndex.get(job);
                if (index == null) {
                    index = jobs.size();
                    jobs.add(job);
                    jobIndex.put(job, index);
                }
                edges[i][j] = index;
            }
        }
        int[] workerJob = new int[n], jobWorker = new int[jobs.size()];
        Arrays.fill(workerJob, -1);
        Arrays.fill(jobWorker, -1);
        int[] distance = new int[n], queue = new int[n], cursor = new int[n];
        int[] pathWorkers = new int[n], pathJobs = new int[n];
        int shortest;
        while ((shortest = layer(edges, workerJob, jobWorker, distance, queue)) != -1) {
            Arrays.fill(cursor, 0);
            for (int worker = 0; worker < n; worker++) {
                if (workerJob[worker] == -1) {
                    augment(worker, shortest, edges, workerJob, jobWorker, distance,
                            cursor, pathWorkers, pathJobs);
                }
            }
        }
        var result = new HashMap<String, String>();
        for (int i = 0; i < n; i++) {
            if (workerJob[i] != -1) result.put(workers.get(i), jobs.get(workerJob[i]));
        }
        return Map.copyOf(result);
    }

    private static int layer(int[][] edges, int[] workerJob, int[] jobWorker,
            int[] distance, int[] queue) {
        Arrays.fill(distance, -1);
        int tail = 0;
        for (int i = 0; i < workerJob.length; i++) {
            if (workerJob[i] == -1) {
                distance[i] = 0;
                queue[tail++] = i;
            }
        }
        int shortest = -1;
        for (int head = 0; head < tail; head++) {
            int worker = queue[head], depth = distance[worker];
            if (shortest != -1 && depth >= shortest) break;
            for (int job : edges[worker]) {
                int other = jobWorker[job];
                if (other == -1) {
                    shortest = depth + 1;
                } else if (distance[other] == -1 && shortest == -1) {
                    distance[other] = depth + 1;
                    queue[tail++] = other;
                }
            }
        }
        return shortest;
    }

    private static void augment(int root, int shortest, int[][] edges, int[] workerJob,
            int[] jobWorker, int[] distance, int[] cursor, int[] pathWorkers, int[] pathJobs) {
        if (distance[root] == -1) return;
        int top = 0;
        pathWorkers[0] = root;
        while (top >= 0) {
            int worker = pathWorkers[top];
            if (cursor[worker] == edges[worker].length) {
                distance[worker] = -1;
                top--;
                continue;
            }
            int job = edges[worker][cursor[worker]++];
            int other = jobWorker[job];
            if (other == -1) {
                if (distance[worker] + 1 != shortest) continue;
                pathJobs[top] = job;
                for (int i = top; i >= 0; i--) {
                    workerJob[pathWorkers[i]] = pathJobs[i];
                    jobWorker[pathJobs[i]] = pathWorkers[i];
                }
                return;
            }
            if (distance[other] == distance[worker] + 1 && distance[other] < shortest) {
                pathJobs[top] = job;
                pathWorkers[++top] = other;
            }
        }
    }
}
