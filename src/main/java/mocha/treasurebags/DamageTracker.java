package mocha.treasurebags;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which players have damaged an entity during its lifetime.
 */
public class DamageTracker {
    private static final Map<UUID, Set<UUID>> MAP = new ConcurrentHashMap<>();

    public static void add(UUID entityUuid, UUID playerUuid) {
        MAP.computeIfAbsent(entityUuid, k -> ConcurrentHashMap.newKeySet()).add(playerUuid);
    }

    public static Set<UUID> get(UUID entityUuid) {
        return MAP.getOrDefault(entityUuid, ConcurrentHashMap.newKeySet());
    }

    public static void remove(UUID entityUuid) {
        MAP.remove(entityUuid);
    }
}
