package dev.silent.devourer.math;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DistanceTrailTest {
    private static DistanceTrail.Point p(double x, double z) { return new DistanceTrail.Point(x, 0, z); }
    @Test void samplesDistanceRatherThanTicks() {
        DistanceTrail trail = new DistanceTrail(50);
        for (double x : new double[]{0, 0.3, 1.8, 2, 9, 10}) trail.add(p(x, 0));
        assertEquals(7.6, trail.sample(2.4).x(), 1e-8);
        assertEquals(5.2, trail.sample(4.8).x(), 1e-8);
    }
    @Test void followsCornersInsteadOfCuttingAcrossThem() {
        DistanceTrail trail = new DistanceTrail(50);
        trail.add(p(0, 0)); trail.add(p(10, 0)); trail.add(p(10, 10));
        assertEquals(p(10, 6), trail.sample(4));
        assertEquals(p(6, 0), trail.sample(14));
    }
    @Test void remainsBoundedAfterLongFlight() {
        DistanceTrail trail = new DistanceTrail(100);
        for (int i = 0; i < 100000; i++) trail.add(p(i * 0.02, 0));
        assertTrue(trail.size() <= 4096);
        assertEquals(1999.98 - 60, trail.sample(60).x(), 1e-6);
    }
    @Test void clampsEndsAndIgnoresStationarySamples() {
        DistanceTrail trail = new DistanceTrail(100);
        trail.add(p(0, 0));
        for (int i = 0; i < 100; i++) trail.add(p(0, 0));
        trail.add(p(1, 0));
        assertEquals(2, trail.size());
        assertEquals(p(1, 0), trail.sample(-1));
        assertEquals(p(0, 0), trail.sample(500));
        trail.clear();
        assertThrows(IllegalStateException.class, () -> trail.sample(0));
        assertThrows(IllegalArgumentException.class, () -> trail.add(p(Double.NaN, 0)));
    }
}
