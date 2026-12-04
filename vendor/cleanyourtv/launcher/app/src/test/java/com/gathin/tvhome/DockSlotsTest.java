package com.gathin.tvhome;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DockSlotsTest {
    @Test public void dockRowIsTheFirstColumnsTilesOrEveryTileOfASingleRow() {
        // #2428: the glass stays level with a dock tile, which advanced_effects no longer lifts.
        assertTrue(DockSlots.inDockRow(true, false, 0, 6));
        assertTrue(DockSlots.inDockRow(true, false, 5, 6));
        assertFalse(DockSlots.inDockRow(true, false, 6, 6));
        assertTrue(DockSlots.inDockRow(true, true, 40, 6));
        assertFalse(DockSlots.inDockRow(false, false, 0, 6));
        assertFalse(DockSlots.inDockRow(false, true, 0, 6));
    }

    @Test public void aShorterDockSharesTheWholeRow() {
        // Six apps in a seven-column dock: each gets the same, wider share and the spans still make one row.
        assertEquals(DockSlots.dockSpan(0, 6, 7), DockSlots.dockSpan(5, 6, 7));
        assertTrue(DockSlots.dockSpan(0, 6, 7) > DockSlots.ROW_SPANS / 7);
        for (int columns = 2; columns <= 8; columns++) {
            assertEquals(0, DockSlots.ROW_SPANS % columns);
            for (int docked = 1; docked < columns; docked++) {
                int sum = 0;
                for (int p = 0; p < columns; p++) {
                    int span = DockSlots.dockSpan(p, docked, columns);
                    assertTrue(span >= 1);
                    sum += span;
                }
                assertEquals(DockSlots.ROW_SPANS, sum);
            }
        }
    }

    @Test public void dockTilesGrowIntoTheRoomFreeSlotsLeave() {
        // Six of seven: 7/6 bigger, which covers the row; two of seven stops at the cap; a full dock stays put.
        assertEquals(Math.round(240 * 7f / 6), DockSlots.grownWidth(240, 7, 6));
        assertEquals(Math.round(240 * DockSlots.MAX_DOCK_GROWTH), DockSlots.grownWidth(240, 7, 2));
        assertEquals(240, DockSlots.grownWidth(240, 7, 7));
        assertEquals(240, DockSlots.grownWidth(240, 7, 0));
    }

    @Test public void addToDockFillsTheFirstFreeSlotWithoutAsking() {
        // Five apps in a seven-slot dock: the new one goes sixth; a full dock, or fill_dock true, asks instead.
        assertEquals(5, DockSlots.freeSlot(true, 5, 7));
        assertEquals(0, DockSlots.freeSlot(true, 0, 7));
        assertEquals(-1, DockSlots.freeSlot(true, 7, 7));
        assertEquals(-1, DockSlots.freeSlot(false, 5, 7));
    }

    @Test public void removeFromDockKeepsAtLeastOneAppAndNeedsFillDockOff() {
        assertTrue(DockSlots.canRemove(true, 7));
        assertTrue(DockSlots.canRemove(true, 2));
        assertFalse(DockSlots.canRemove(true, 1));
        assertFalse(DockSlots.canRemove(false, 7));
    }

    private static Set<String> set(String... keys) {
        return new HashSet<>(Arrays.asList(keys));
    }

    @Test public void anAppCarriedIntoTheDockStaysThere() {
        // #499: Apple TV (not in dock_apps) carried into the 4th slot, YouTube carried out into the grid.
        List<String> keys = Arrays.asList("tivimate", "jellyfin", "iplayer", "appletv", "my5", "youtube");
        Set<String> dock = set("tivimate", "jellyfin", "iplayer", "appletv");
        assertEquals(keys, DockSlots.dockFirst(keys, 4, dock));
        assertEquals(4, DockSlots.dockCount(keys, 4, dock));
    }

    @Test public void aGridAppThatOnlySlidIntoAFreeSlotGoesBackToTheGrid() {
        // #162: three dock apps and a free slot. Reorder mode shows no empty slot, so "my5" sits in the 4th place
        // without the owner putting it there; only a grid tile moved.
        List<String> keys = Arrays.asList("tivimate", "jellyfin", "iplayer", "my5", "vlc", "appletv");
        Set<String> dock = set("tivimate", "jellyfin", "iplayer");
        assertEquals(keys, DockSlots.dockFirst(keys, 4, dock));
        assertEquals(3, DockSlots.dockCount(keys, 4, dock));
    }

    @Test public void aSlidInGridAppAheadOfADockAppMovesBehindTheDock() {
        // "tivimate" carried from the 1st place to the 4th: "my5" slid in at the 3rd and must not split the dock.
        List<String> keys = Arrays.asList("jellyfin", "iplayer", "my5", "tivimate", "vlc");
        Set<String> dock = set("tivimate", "jellyfin", "iplayer");
        assertEquals(Arrays.asList("jellyfin", "iplayer", "tivimate", "my5", "vlc"), DockSlots.dockFirst(keys, 4, dock));
        assertEquals(3, DockSlots.dockCount(keys, 4, dock));
    }

    @Test public void aDockAppPushedPastTheDockLeavesIt() {
        // An app carried into the 1st place pushes the 4th dock app into the grid.
        List<String> keys = Arrays.asList("appletv", "tivimate", "jellyfin", "iplayer", "youtube");
        Set<String> dock = set("appletv", "tivimate", "jellyfin", "iplayer", "youtube");
        assertEquals(keys, DockSlots.dockFirst(keys, 4, dock));
        assertEquals(4, DockSlots.dockCount(keys, 4, dock));
    }

    @Test public void anAppChosenForTheFreePlaceItAlreadySitsInJoinsTheDock() {
        // Reorder mode shows no empty slot, so "my5" sits in the free 4th place; Add to dock chose it for that place.
        List<String> keys = Arrays.asList("tivimate", "jellyfin", "iplayer", "my5", "vlc");
        assertEquals(4, DockSlots.dockCount(keys, 4, set("tivimate", "jellyfin", "iplayer", "my5")));
        assertEquals(0, DockSlots.empty(4, 4, 5, false));
    }

    @Test public void fewerTilesThanDockSlotsStillPutTheDockFirst() {
        List<String> keys = Arrays.asList("a", "b");
        assertEquals(Arrays.asList("b", "a"), DockSlots.dockFirst(keys, 4, set("b")));
        assertEquals(1, DockSlots.dockCount(keys, 4, set("b")));
    }

    @Test public void threeDockAppsInFourColumnsLeaveOneSlotEmpty() {
        assertEquals(1, DockSlots.empty(3, 4, 20, false));
    }

    @Test public void fillDockKeepsTheOldBehaviour() {
        assertEquals(0, DockSlots.empty(3, 4, 20, true));
    }

    @Test public void aFullDockNeedsNoEmptySlot() {
        assertEquals(0, DockSlots.empty(4, 4, 20, false));
        assertEquals(0, DockSlots.empty(6, 6, 20, false));
    }

    @Test public void noInstalledDockAppFillsTheFirstRow() {
        assertEquals(0, DockSlots.empty(0, 4, 20, false));
    }

    @Test public void nothingAfterTheDockNeedsNoEmptySlot() {
        assertEquals(0, DockSlots.empty(2, 4, 2, false));
    }

    @Test public void focusOnAnEmptySlotGoesToTheLastDockApp() {
        assertEquals(2, DockSlots.focusable(3, 3, 1));
        assertEquals(1, DockSlots.focusable(2, 2, 2));
        assertEquals(1, DockSlots.focusable(3, 2, 2));
    }

    @Test public void focusOnATileStaysPut() {
        assertEquals(0, DockSlots.focusable(0, 3, 1));
        assertEquals(2, DockSlots.focusable(2, 3, 1));
        assertEquals(4, DockSlots.focusable(4, 3, 1));
        assertEquals(3, DockSlots.focusable(3, 4, 0));
    }
}
