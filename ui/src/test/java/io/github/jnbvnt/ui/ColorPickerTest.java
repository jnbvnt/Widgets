package io.github.jnbvnt.ui;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

/** The color of the free picker: hue, saturation and light. */
public class ColorPickerTest {
    @Test public void red() { assertEquals(0xFFFF0000, ColorPicker.rgb(0, 1, 1)); }
    @Test public void green() { assertEquals(0xFF00FF00, ColorPicker.rgb(120, 1, 1)); }
    @Test public void blue() { assertEquals(0xFF0000FF, ColorPicker.rgb(240, 1, 1)); }
    @Test public void white() { assertEquals(0xFFFFFFFF, ColorPicker.rgb(0, 0, 1)); }
    @Test public void black() { assertEquals(0xFF000000, ColorPicker.rgb(0, 1, 0)); }
    @Test public void wrap() { assertEquals(ColorPicker.rgb(330, 1, 1), ColorPicker.rgb(-30, 1, 1)); }
}
