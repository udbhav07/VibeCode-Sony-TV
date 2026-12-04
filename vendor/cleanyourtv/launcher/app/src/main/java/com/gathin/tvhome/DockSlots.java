package com.gathin.tvhome;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The dock is the first row of the grid. dock_apps decides what is in it, or the saved order once the owner
 * changed the dock on the TV: a slot left free stays empty instead of taking the first grid app (#162) when
 * fill_dock is false; by default they fill.
 */
final class DockSlots {
    private DockSlots() { }

    /**
     * Empty slots to put after the {@code docked} dock apps found. None when the dock is full, when no
     * dock app is installed (the first row fills so Home still has a dock) or when nothing follows.
     */
    static int empty(int docked, int dockSize, int tiles, boolean fill) {
        if (fill || docked <= 0 || docked >= dockSize || tiles <= docked) return 0;
        return dockSize - docked;
    }

    /**
     * The order a reorder session saves when fill_dock is false (#499). Reorder mode shows no empty slots, so a
     * grid app slides into a free dock slot without being put there. Only the keys in {@code dock} (in the dock
     * when the session started, or carried into it) that end inside the first {@code dockSize} places stay in the
     * dock: they come first, in their order, and every other key follows in its order. The dock size to save is
     * the number of keys in {@code dock} found there.
     */
    static List<String> dockFirst(List<String> keys, int dockSize, Set<String> dock) {
        List<String> head = new ArrayList<>(), tail = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            String k = keys.get(i);
            (i < dockSize && dock.contains(k) ? head : tail).add(k);
        }
        head.addAll(tail);
        return head;
    }

    /**
     * Where "Add to dock" puts an app without asking: the first free slot, right after the {@code docked} dock
     * apps, when fill_dock is false and the dock has room; -1 when the dock is full, so the owner picks an app
     * to replace.
     */
    static int freeSlot(boolean leavesSlots, int docked, int dockSize) {
        return leavesSlots && docked >= 0 && docked < dockSize ? docked : -1;
    }

    /**
     * Whether "Remove from dock" is offered: only when fill_dock is false (else a grid app slides into the slot)
     * and another app stays, since an empty dock fills from the grid again (see {@link #empty}).
     */
    static boolean canRemove(boolean leavesSlots, int docked) {
        return leavesSlots && docked > 1;
    }

    /** How many of the first {@code dockSize} keys are in {@code dock}: the dock size dockFirst puts first. */
    static int dockCount(List<String> keys, int dockSize, Set<String> dock) {
        int n = 0;
        for (int i = 0; i < Math.min(dockSize, keys.size()); i++) if (dock.contains(keys.get(i))) n++;
        return n;
    }

    /** Grid spans per row: divisible by every column count from 1 to 8, so each share is a whole number. */
    static final int ROW_SPANS = 840;

    /**
     * Spans for a dock-row position while the dock has free slots: the docked apps share the row evenly and each
     * free slot keeps one span (a cell needs at least one), so a shorter dock spreads out instead of leaving a gap.
     * `columns` stays the most apps the dock holds.
     */
    static int dockSpan(int position, int docked, int columns) {
        int empty = columns - docked, each = (ROW_SPANS - empty) / docked;
        if (position < docked) return each;
        return position == docked ? ROW_SPANS - docked * each - (empty - 1) : 1;
    }

    /** The most a dock tile grows when the dock has free slots, so a near-empty dock doesn't fill the screen. */
    static final float MAX_DOCK_GROWTH = 1.5f;

    /**
     * Card width for a dock tile while the dock has free slots: the tiles grow by columns / docked, so they cover
     * the row the missing apps left, up to MAX_DOCK_GROWTH. A full dock keeps the grid's width.
     */
    static int grownWidth(int baseWidth, int columns, int docked) {
        if (docked <= 0 || docked >= columns) return baseWidth;
        return Math.round(baseWidth * Math.min(MAX_DOCK_GROWTH, (float) columns / docked));
    }

    /** Whether a tile sits in the dock row: every tile of a single row, else the first `dockSize` of the grid. */
    static boolean inDockRow(boolean dockRow, boolean singleRow, int position, int dockSize) {
        return dockRow && (singleRow || position < dockSize);
    }

    /** A position focus can land on: an empty slot sends it to the last dock app. */
    static int focusable(int position, int docked, int empty) {
        return empty > 0 && position >= docked && position < docked + empty ? docked - 1 : position;
    }
}
