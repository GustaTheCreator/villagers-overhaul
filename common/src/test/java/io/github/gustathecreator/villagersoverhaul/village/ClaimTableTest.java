package io.github.gustathecreator.villagersoverhaul.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ClaimTableTest {
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Test
    void secondOwnerCannotTakeClaimedBed() {
        ClaimTable t = new ClaimTable();
        assertTrue(t.claim(1, a));
        assertFalse(t.claim(1, b));
        assertEquals(a, t.ownerOf(1));
    }

    @Test
    void reclaimBySameOwnerOk() {
        ClaimTable t = new ClaimTable();
        t.claim(1, a);
        assertTrue(t.claim(1, a));
    }

    @Test
    void releaseAllFreesOnlyThatOwner() {
        ClaimTable t = new ClaimTable();
        t.claim(1, a);
        t.claim(2, b);
        t.releaseAll(a);
        assertTrue(t.isFree(1));
        assertFalse(t.isFree(2));
    }

    @Test
    void ownedByListsOnlyOwnersClaims() {
        ClaimTable t = new ClaimTable();
        t.claim(1, a);
        t.claim(2, b);
        assertEquals(java.util.List.of(1L), t.ownedBy(a));
    }
}
