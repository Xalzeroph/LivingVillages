package io.github.xalzeroph.livingvillages.fabric;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;

public final class PopulationCensus {
    private PopulationCensus() {}

    public static Result scan(ServerLevel level, AABB bounds) {
        var villagers = level.getEntitiesOfClass(Villager.class, bounds);
        Map<String, Integer> professions = new TreeMap<>();
        int adults = 0;
        int children = 0;
        for (Villager villager : villagers) {
            if (villager.isBaby()) {
                children++;
            } else {
                adults++;
            }
            String profession = villager.getVillagerData().profession()
                    .unwrapKey()
                    .map(key -> key.identifier().toString())
                    .orElse("unregistered");
            professions.merge(profession, 1, Integer::sum);
        }
        String breakdown = professions.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(", "));
        return new Result(villagers.size(), adults, children, breakdown.isEmpty() ? "none" : breakdown);
    }

    public record Result(int total, int adults, int children, String professions) {
        public String describe() {
            return total + " villagers (adults: " + adults + ", children: " + children
                    + "; professions: " + professions + ")";
        }
    }
}
