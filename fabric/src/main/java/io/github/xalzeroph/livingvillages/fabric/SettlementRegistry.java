package io.github.xalzeroph.livingvillages.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class SettlementRegistry extends SavedData {
    private static final Codec<Settlement> SETTLEMENT_CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("name").forGetter(Settlement::name),
                    Codec.STRING.fieldOf("dimension").forGetter(Settlement::dimension),
                    Codec.INT.fieldOf("x").forGetter(Settlement::x),
                    Codec.INT.fieldOf("y").forGetter(Settlement::y),
                    Codec.INT.fieldOf("z").forGetter(Settlement::z))
                    .apply(instance, Settlement::new));
    private static final Codec<SettlementRegistry> CODEC = SETTLEMENT_CODEC.listOf()
            .fieldOf("settlements")
            .codec()
            .xmap(SettlementRegistry::new, registry -> registry.settlements);
    public static final SavedDataType<SettlementRegistry> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("livingvillages", "settlements"),
            SettlementRegistry::new,
            CODEC,
            null);

    private final List<Settlement> settlements;

    private SettlementRegistry() {
        this(List.of());
    }

    private SettlementRegistry(List<Settlement> settlements) {
        this.settlements = new ArrayList<>(settlements);
    }

    public static SettlementRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public List<Settlement> settlements() {
        return List.copyOf(settlements);
    }

    public Optional<Settlement> find(String name) {
        return settlements.stream()
                .filter(settlement -> settlement.name().equalsIgnoreCase(name))
                .findFirst();
    }

    public boolean register(String name, String dimension, BlockPos position) {
        boolean exists = settlements.stream().anyMatch(
                settlement -> settlement.name().equalsIgnoreCase(name));
        if (exists) {
            return false;
        }

        settlements.add(new Settlement(
                name,
                dimension,
                position.getX(),
                position.getY(),
                position.getZ()));
        setDirty();
        return true;
    }

    public boolean move(String name, String dimension, BlockPos position) {
        for (int index = 0; index < settlements.size(); index++) {
            Settlement settlement = settlements.get(index);
            if (settlement.name().equalsIgnoreCase(name)) {
                settlements.set(index, new Settlement(
                        settlement.name(),
                        dimension,
                        position.getX(),
                        position.getY(),
                        position.getZ()));
                setDirty();
                return true;
            }
        }
        return false;
    }

    public boolean rename(String currentName, String newName) {
        int currentIndex = -1;
        for (int index = 0; index < settlements.size(); index++) {
            Settlement settlement = settlements.get(index);
            if (settlement.name().equalsIgnoreCase(newName)) {
                return false;
            }
            if (settlement.name().equalsIgnoreCase(currentName)) {
                currentIndex = index;
            }
        }
        if (currentIndex < 0) {
            return false;
        }

        Settlement current = settlements.get(currentIndex);
        settlements.set(currentIndex, new Settlement(
                newName,
                current.dimension(),
                current.x(),
                current.y(),
                current.z()));
        setDirty();
        return true;
    }

    public boolean unregister(String name) {
        boolean removed = settlements.removeIf(
                settlement -> settlement.name().equalsIgnoreCase(name));
        if (removed) {
            setDirty();
        }
        return removed;
    }

    public record Settlement(String name, String dimension, int x, int y, int z) {
        public String describe() {
            return name + " [" + dimension + " @ " + x + ", " + y + ", " + z + "]";
        }
    }
}
