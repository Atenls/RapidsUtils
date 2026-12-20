package com.atenls.rapidsutils.state;

import com.atenls.rapidsutils.protocol.PlayerVitals;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

public final class PlayerVitalsState {
    private final AtomicReference<Frame> current = new AtomicReference<>();

    public void update(PlayerVitals vitals) {
        update(vitals, System.nanoTime());
    }

    void update(PlayerVitals vitals, long now) {
        current.updateAndGet(previous -> {
            // A new session, respawn or changed maximum establishes a new baseline.
            boolean reset = previous == null || previous.vitals.health().signum() <= 0;
            Bar health = reset || vitals.healthMax().compareTo(previous.vitals.healthMax()) != 0
                    ? Bar.initial(vitals.healthRatio()) : previous.health.change(vitals.healthRatio(), now, true);
            Bar mana = reset || vitals.manaMax().compareTo(previous.vitals.manaMax()) != 0
                    ? Bar.initial(vitals.manaRatio()) : previous.mana.change(vitals.manaRatio(), now, false);
            return new Frame(vitals, health, mana);
        });
    }

    public Optional<PlayerVitals> snapshot() {
        return frame().map(Frame::vitals);
    }

    public Optional<Frame> frame() {
        return Optional.ofNullable(current.get());
    }

    public void clear() {
        current.set(null);
    }

    public record Frame(PlayerVitals vitals, Bar health, Bar mana) {}

    public record Bar(float ratio, float lossStart, float lossTarget, long lossTime,
                      float healStart, long healTime) {
        private static Bar initial(float ratio) {
            return new Bar(ratio, ratio, ratio, 0, ratio, 0);
        }

        private Bar change(float next, long now, boolean health) {
            if (next == ratio) return this;
            if (next < ratio) {
                return new Bar(next, trail(now, health), next, now, next, now);
            }
            // Passive regeneration must not restart or cancel the damage timer.
            return new Bar(next, lossStart, lossTarget, lossTime, health ? ratio : next, now);
        }

        public float trail(long now, boolean health) {
            if (lossStart <= ratio) return ratio;
            float elapsed = (now - lossTime) / 1_000_000F;
            float t = Math.clamp((elapsed - (health ? 300 : 0)) / (health ? 320 : 260), 0F, 1F);
            float remaining = 1 - t * t * (3 - 2 * t);
            return Math.max(ratio, lossTarget + (lossStart - lossTarget) * remaining);
        }

        public float healing(long now) {
            if (healStart >= ratio) return 0;
            return Math.clamp(1 - (now - healTime) / 420_000_000F, 0F, 1F);
        }

        public float heartbeat(long now) {
            if (ratio <= 0 || ratio > 0.25F) return 0;
            int period = ratio <= 0.1F ? 520 : 960;
            double phase = Math.floorMod(now / 1_000_000L, period) * Math.PI / period;
            return (float) Math.pow(Math.sin(phase), 6);
        }
    }
}
