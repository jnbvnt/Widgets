package io.github.jnbvnt.clock;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class ClockTest {
    @Test public void dots_of_the_time() {
        String[] rows = Led.rows("12:45");
        assertNotNull(rows);
        assertEquals(7, rows.length);
        assertEquals(rows[0].length(), rows[6].length());   // all the rows have the same width
    }

    @Test public void dots_of_the_temperature() {
        assertNotNull(Led.rows("18°"));
        assertNull(Led.rows("18.5°"));   // the clock shows only whole numbers
    }

    @Test public void dots_under_zero() {
        assertNotNull(Led.rows("\u22123°"));
    }

    @Test public void temperature_whole_numbers() {
        assertEquals("18°", Clock.temp(18.4));
        assertEquals("19°", Clock.temp(18.5));
        assertEquals("\u22123°", Clock.temp(-2.6));
        assertEquals("0°", Clock.temp(-0.4));
    }

    @Test public void labels() {
        assertEquals("Ciel dégagé", Weather.label(0));
        assertEquals("Couvert", Weather.label(3));
        assertEquals("Brouillard", Weather.label(45));
        assertEquals("Pluie", Weather.label(63));
        assertEquals("Neige", Weather.label(73));
        assertEquals("Orage", Weather.label(95));
    }

    @Test public void date_in_french() {
        assertEquals("VEN. 25 DÉC.", Clock.date(java.time.LocalDate.of(2026, 12, 25)));
    }
}
