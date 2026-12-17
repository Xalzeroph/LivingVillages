package io.github.xalzeroph.livingvillages.production;

import java.util.*;

/** Qualitative material reachability; quantities and work are evaluated separately. */
public final class ProductionReachability {
    public record Result(Set<String> resources, List<String> unlockedRecipes) {
        public Result {
            resources = Set.copyOf(resources);
            unlockedRecipes = List.copyOf(unlockedRecipes);
        }
    }
    private ProductionReachability() {}

    public static Result analyze(RecipeCatalog catalog, Set<String> available) {
        var known = new HashSet<>(available);
        var waiting = new HashMap<String, List<String>>();
        var remaining = new HashMap<String, Integer>();
        var ready = new ArrayDeque<String>();
        catalog.recipes().forEach((id, recipe) -> {
            int missing = 0;
            for (var input : recipe.inputs().keySet()) {
                if (!known.contains(input)) {
                    waiting.computeIfAbsent(input, ignored -> new ArrayList<>()).add(id);
                    missing++;
                }
            }
            remaining.put(id, missing);
            if (missing == 0) ready.add(id);
        });
        var unlocked = new ArrayList<String>();
        while (!ready.isEmpty()) {
            String id = ready.remove();
            unlocked.add(id);
            var recipe = catalog.find(id).orElseThrow();
            for (var material : recipe.materials()) {
                if (material.net() <= 0 || !known.add(material.resource())) continue;
                for (var dependent : waiting.getOrDefault(material.resource(), List.of())) {
                    if (remaining.merge(dependent, -1, Integer::sum) == 0) ready.add(dependent);
                }
            }
        }
        return new Result(known, unlocked);
    }
}
