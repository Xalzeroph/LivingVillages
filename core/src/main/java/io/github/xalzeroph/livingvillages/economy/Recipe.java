package io.github.xalzeroph.livingvillages.economy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** An immutable host-defined material transformation, compiled once per recipe. */
public final class Recipe {
    private final Map<String, Long> inputs;
    private final Map<String, Long> outputs;
    private final List<Material> materials;

    public record Material(String resource, long required, long net) {}

    public Recipe(Map<String, Long> inputs, Map<String, Long> outputs) {
        this.inputs = Map.copyOf(inputs);
        this.outputs = Map.copyOf(outputs);
        if (this.inputs.isEmpty() && this.outputs.isEmpty()) {
            throw new IllegalArgumentException("A recipe must consume or produce materials");
        }
        var compiled = new HashMap<String, Material>();
        this.inputs.forEach((resource, amount) -> {
            requirePositive(amount);
            compiled.put(resource, new Material(resource, amount, -amount));
        });
        this.outputs.forEach((resource, amount) -> {
            requirePositive(amount);
            compiled.compute(resource, (key, input) -> input == null
                    ? new Material(key, 0, amount)
                    : new Material(key, input.required(), amount - input.required()));
        });
        materials = List.copyOf(compiled.values());
    }

    public Map<String, Long> inputs() {
        return inputs;
    }

    public Map<String, Long> outputs() {
        return outputs;
    }

    /** Immutable, compiled gross requirements and net changes. */
    public List<Material> materials() {
        return materials;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Recipe recipe
                && inputs.equals(recipe.inputs) && outputs.equals(recipe.outputs);
    }

    @Override
    public int hashCode() {
        return 31 * inputs.hashCode() + outputs.hashCode();
    }

    @Override
    public String toString() {
        return "Recipe[inputs=" + inputs + ", outputs=" + outputs + "]";
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Recipe quantities must be positive");
        }
    }
}
