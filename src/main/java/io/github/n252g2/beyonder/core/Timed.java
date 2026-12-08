package io.github.n252g2.beyonder.core;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;

/**
 * Short-lived marks that powers leave on creatures and people, server side: "raging until",
 * "swindled by this player until", "three calculated blows left". Each power keeps its own; an
 * expired mark reads as absent and is dropped when it is next looked at.
 */
public final class Timed {
    private Timed() {}

    private static long now(Entity e) {
        return e.level().getGameTime();
    }

    /** Something that holds for one creature or person until a game time. */
    public static final class Flag {
        private final Map<UUID, Long> until = new ConcurrentHashMap<>();

        public void set(Entity e, int ticks) {
            until.put(e.getUUID(), now(e) + ticks);
        }

        public boolean on(Entity e) {
            Long t = until.get(e.getUUID());
            if (t == null) {
                return false;
            }
            if (now(e) >= t) {
                until.remove(e.getUUID());
                return false;
            }
            return true;
        }

        public void clear(Entity e) {
            until.remove(e.getUUID());
        }
    }

    /** A creature tied to someone (who did it to them) until a game time. */
    public static final class Link {
        private record Entry(UUID other, long until) {}

        private final Map<UUID, Entry> links = new ConcurrentHashMap<>();

        public void set(Entity e, Entity other, int ticks) {
            links.put(e.getUUID(), new Entry(other.getUUID(), now(e) + ticks));
        }

        /** Who this creature is tied to, or null if it isn't (any more). */
        public UUID other(Entity e) {
            Entry entry = links.get(e.getUUID());
            if (entry == null) {
                return null;
            }
            if (now(e) >= entry.until()) {
                links.remove(e.getUUID());
                return null;
            }
            return entry.other();
        }

        public boolean is(Entity e, Entity other) {
            return other != null && other.getUUID().equals(other(e));
        }

        public void clear(Entity e) {
            links.remove(e.getUUID());
        }
    }

    /** A number of uses left, until a game time ("the next three blows"). */
    public static final class Charges {
        private record Entry(int left, long until) {}

        private final Map<UUID, Entry> charges = new ConcurrentHashMap<>();

        public void set(Entity e, int count, int ticks) {
            charges.put(e.getUUID(), new Entry(count, now(e) + ticks));
        }

        public int left(Entity e) {
            Entry entry = charges.get(e.getUUID());
            if (entry == null || now(e) >= entry.until()) {
                charges.remove(e.getUUID());
                return 0;
            }
            return entry.left();
        }

        /** Uses one charge; true if there was one to use. */
        public boolean use(Entity e) {
            int left = left(e);
            if (left <= 0) {
                return false;
            }
            Entry entry = charges.get(e.getUUID());
            if (left == 1) {
                charges.remove(e.getUUID());
            } else if (entry != null) {
                charges.put(e.getUUID(), new Entry(left - 1, entry.until()));
            }
            return true;
        }
    }
}
