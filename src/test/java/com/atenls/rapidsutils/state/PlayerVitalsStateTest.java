package com.atenls.rapidsutils.state;

import com.atenls.rapidsutils.protocol.PlayerVitals;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerVitalsStateTest {
    @Test
    void becomesActiveOnUpdateAndClearsOnConnectionReset() {
        PlayerVitalsState state = new PlayerVitalsState();
        assertTrue(state.snapshot().isEmpty());

        PlayerVitals vitals = new PlayerVitals(
                BigDecimal.TEN, BigDecimal.valueOf(20), BigDecimal.ONE,
                BigDecimal.valueOf(30), BigDecimal.valueOf(40), BigDecimal.TWO
        );
        state.update(vitals);
        assertEquals(vitals, state.snapshot().orElseThrow());

        state.clear();
        assertTrue(state.snapshot().isEmpty());
    }

    private static PlayerVitals sample(int hp, int mp) {
        return new PlayerVitals(BigDecimal.valueOf(hp), BigDecimal.valueOf(100), BigDecimal.ZERO,
                BigDecimal.valueOf(mp), BigDecimal.valueOf(100), BigDecimal.ZERO);
    }

    @Test
    void damageAndManaHaveIndependentTimelinesAndRepeatedPacketsDoNotRestartThem() {
        var state = new PlayerVitalsState();
        state.update(sample(100, 100), 0);
        state.update(sample(50, 50), 0);
        state.update(sample(50, 50), 100_000_000);
        var frame = state.frame().orElseThrow();
        assertEquals(.5F, frame.health().ratio());
        assertEquals(1F, frame.health().trail(300_000_000, true));
        assertEquals(.75F, frame.health().trail(460_000_000, true));
        assertEquals(.5F, frame.health().trail(620_000_000, true));
        assertEquals(.75F, frame.mana().trail(130_000_000, false));
        assertEquals(.5F, frame.mana().trail(260_000_000, false));
        state.update(sample(25, 80), 460_000_000);
        assertEquals(.75F, state.frame().orElseThrow().health().trail(460_000_000, true));
        assertEquals(0F, state.frame().orElseThrow().mana().healing(460_000_000));
    }

    @Test
    void healingDoesNotExtendDamageAndResetClearsEffects() {
        var state = new PlayerVitalsState();
        state.update(sample(100, 50), 0);
        state.update(sample(10, 20), 0);
        assertEquals(1F, state.frame().orElseThrow().health().heartbeat(260_000_000));
        state.update(sample(25, 20), 250_000_000);
        var hp = state.frame().orElseThrow().health();
        assertEquals(.1F, hp.healStart());
        assertEquals(1F, hp.heartbeat(480_000_000));
        assertEquals(.5F, hp.healing(460_000_000));
        assertEquals(.25F, hp.trail(620_000_000, true));
        assertEquals(0F, hp.healing(670_000_000));
        state.clear();
        state.update(sample(0, 0), 0);
        assertEquals(0F, state.frame().orElseThrow().health().heartbeat(480_000_000));
        assertEquals(0F, state.frame().orElseThrow().health().trail(0, true));
        state.update(sample(100, 100), 0);
        assertEquals(0F, state.frame().orElseThrow().health().healing(0));
    }
}
