package io.github.xalzeroph.livingvillages.production;

import io.github.xalzeroph.livingvillages.economy.Recipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Host recipe registry indexed by net outputs and stock-dependent feasibility. */
public final class RecipeCatalog {
    private final Map<String, Recipe> recipes;
    private final Map<String, List<String>> producers;
    private final Map<String, List<String>> dependents;

    public RecipeCatalog(Map<String, Recipe> recipes) {
        this.recipes = Map.copyOf(recipes);
        var outputIndex = new HashMap<String, List<String>>();
        var dependencyIndex = new HashMap<String, List<String>>();
        this.recipes.forEach((id, recipe) -> {
            for (var material : recipe.materials()) {
                if (material.net() > 0) {
                    outputIndex.computeIfAbsent(material.resource(), key -> new ArrayList<>()).add(id);
                }
                if (material.required() > 0 || material.net() > 0) {
                    dependencyIndex.computeIfAbsent(material.resource(), key -> new ArrayList<>()).add(id);
                }
            }
        });
        producers = freeze(outputIndex);
        dependents = freeze(dependencyIndex);
    }

    private static Map<String, List<String>> freeze(Map<String, List<String>> index) {
        index.replaceAll((resource, ids) -> List.copyOf(ids));
        return Map.copyOf(index);
    }

    public Optional<Recipe> find(String id) {
        return Optional.ofNullable(recipes.get(id));
    }

    /** Net producers, in unspecified order. */
    public List<String> producersOf(String resource) {
        return producers.getOrDefault(resource, List.of());
    }

    /** Recipes whose input availability or output headroom depends on this stock. */
    public List<String> dependentsOf(String resource) {
        return dependents.getOrDefault(resource, List.of());
    }

    public Map<String, Recipe> recipes() {
        return recipes;
    }
}
