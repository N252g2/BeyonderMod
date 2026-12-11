package io.github.n252g2.beyonder.voice;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How loud each player is on voice chat right now, for their face's mouth. Filled from Simple Voice
 * Chat's audio threads (BeyonderVoicePlugin) and read on the game's; plain Java so the plugin loads
 * without touching any of the game's client classes.
 */
public final class VoiceLevels {
    /** The local player's own microphone. */
    public static final UUID SELF = new UUID(0L, 0L);
    private static final long FRESH_MS = 160L;

    private record Level(float value, long at) {}

    private static final Map<UUID, Level> LEVELS = new ConcurrentHashMap<>();

    private VoiceLevels() {}

    /** A frame of someone's voice (16-bit PCM); an empty frame means they stopped. */
    public static void heard(UUID who, short[] audio) {
        if (who == null) {
            return;
        }
        if (audio == null || audio.length == 0) {
            LEVELS.remove(who);
            return;
        }
        double sum = 0;
        for (short s : audio) {
            sum += (double) s * s;
        }
        float rms = (float) Math.sqrt(sum / audio.length) / 32768.0F;
        // speech sits around 0.02-0.2 RMS: stretch it to 0-1
        LEVELS.put(who, new Level(Math.min(1.0F, rms * 5.0F), System.currentTimeMillis()));
    }

    /** How loud they are (0-1); 0 once nothing has come for a moment. */
    public static float level(UUID who) {
        Level l = LEVELS.get(who);
        if (l == null) {
            return 0.0F;
        }
        if (System.currentTimeMillis() - l.at() > FRESH_MS) {
            LEVELS.remove(who, l);
            return 0.0F;
        }
        return l.value();
    }
}
