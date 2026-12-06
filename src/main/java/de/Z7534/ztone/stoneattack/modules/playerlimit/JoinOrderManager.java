package de.Z7534.ztone.stoneattack.modules.playerlimit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class JoinOrderManager {

    private final Map<UUID, String> order = Collections.synchronizedMap(new LinkedHashMap<>());

    public void add(UUID uuid, String name) {
        synchronized (order) {
            order.remove(uuid);
            order.put(uuid, name);
        }
    }

    public void remove(UUID uuid) {
        order.remove(uuid);
    }

    public boolean contains(UUID uuid) {
        return order.containsKey(uuid);
    }

    public int positionOf(UUID uuid) {
        synchronized (order) {
            int pos = 1;
            for (UUID key : order.keySet()) {
                if (key.equals(uuid)) {
                    return pos;
                }
                pos++;
            }
        }
        return -1;
    }

    public int size() {
        return order.size();
    }

    public List<Map.Entry<UUID, String>> snapshot() {
        synchronized (order) {
            return new ArrayList<>(order.entrySet());
        }
    }

    public void clear() {
        order.clear();
    }
}
