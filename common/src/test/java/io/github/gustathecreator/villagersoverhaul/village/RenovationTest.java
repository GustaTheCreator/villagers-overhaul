package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RenovationTest {
    /** A 5x5 room: floor y=0, walls x,z = +-3 for y 1..3, roof y=4. The bed (feet level) is at 0,1,0. */
    private static Set<String> room() {
        Set<String> s = new HashSet<>();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                s.add(x + "," + 0 + "," + z);
                s.add(x + "," + 4 + "," + z);
                if (Math.abs(x) == 3 || Math.abs(z) == 3) {
                    for (int y = 1; y <= 3; y++) {
                        s.add(x + "," + y + "," + z);
                    }
                }
            }
        }
        return s;
    }

    private static int count(Set<String> world) {
        return Renovation.holes((x, y, z) -> world.contains(x + "," + y + "," + z), 0, 1, 0).size();
    }

    @Test
    void intactRoomNeedsNothing() {
        assertEquals(0, count(room()));
    }

    @Test
    void missingRoofIsFilledOverTheWholeRoom() {
        var w = room();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                w.remove(x + ",4," + z);
            }
        }
        assertEquals(25, count(w));
    }

    @Test
    void missingWholeWallIsFilledBetweenTheCorners() {
        var w = room();
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 3; y++) {
                w.remove(x + "," + y + ",3");
            }
        }
        assertEquals(5 * 3, count(w));
    }

    @Test
    void holeInAWallIsFilled() {
        var w = room();
        for (int x = -1; x <= 1; x++) {
            w.remove(x + ",3,-3");
        }
        assertEquals(3, count(w));
    }

    @Test
    void aDoorwayIsLeftAlone() {
        var w = room();
        w.remove("0,1,3");
        w.remove("0,2,3");
        assertEquals(0, count(w));
    }

    @Test
    void aWalledYardIsNotRoofed() {
        var w = new HashSet<String>();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                w.add(x + ",0," + z);
                if (Math.abs(x) == 6 || Math.abs(z) == 6) {
                    for (int y = 1; y <= 3; y++) {
                        w.add(x + "," + y + "," + z);
                    }
                }
            }
        }
        assertEquals(0, count(w));
    }

    @Test
    void aBedOutdoorsIsNotAHouse() {
        Set<String> w = new HashSet<>();
        w.add("0,0,0");
        assertEquals(0, count(w));
    }

    @Test
    void gameTestHouseFromTheHeadOfTheBed() {
        Set<String> w = new HashSet<>();
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                w.add(x + ",1," + z);
                w.add(x + ",5," + z);
                boolean edge = x == 1 || x == 5 || z == 1 || z == 5;
                if (edge && !(z == 1 && x > 1 && x < 5)) {
                    for (int y = 2; y <= 4; y++) {
                        w.add(x + "," + y + "," + z);
                    }
                }
            }
        }
        assertEquals(9, Renovation.holes((x, y, z) -> w.contains(x + "," + y + "," + z), 3, 2, 4).size());
    }
}
