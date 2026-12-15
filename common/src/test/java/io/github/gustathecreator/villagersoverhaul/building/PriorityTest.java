package io.github.gustathecreator.villagersoverhaul.building;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PriorityTest {
    @Test
    void blueprintClassesBedsFoodOther() {
        assertEquals(Priority.BEDS, Priority.rank("hut"));
        assertEquals(Priority.BEDS, Priority.rank("hut_arid"));
        assertEquals(Priority.FOOD, Priority.rank("farm_plot"));
        assertEquals(Priority.FOOD, Priority.rank("farm_plot_snowy"));
        assertEquals(Priority.OTHER, Priority.rank("well"));
    }

    @Test
    void bedsFirstWhenBedsAreShort() {
        assertEquals(0, Priority.rank("hut", true, false));
        assertEquals(1, Priority.rank("farm_plot", true, true));
        assertEquals(2, Priority.rank("well", true, true));
        assertEquals(2, Priority.rank("well", true, false));
    }

    @Test
    void foodFirstWhenBedsAreFine() {
        assertEquals(0, Priority.rank("farm_plot", false, true));
        assertEquals(1, Priority.rank("well", false, false));
    }

    @Test
    void unneededHutOrPlotGoesLast() {
        assertEquals(3, Priority.rank("hut", false, true));
        assertEquals(3, Priority.rank("farm_plot", false, false));
        assertEquals(3, Priority.rank("farm_plot", true, false));
    }
}
