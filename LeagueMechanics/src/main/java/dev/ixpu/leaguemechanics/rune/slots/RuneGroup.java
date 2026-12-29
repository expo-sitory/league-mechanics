package dev.ixpu.leaguemechanics.rune.slots;

/**
 * The row a lesser rune belongs to inside its path. A lesser rune can only be equipped in the primary slot of
 * its own row, but it can go in either secondary slot as long as the two secondary runes are from different rows.
 * <p>
 * This is separate from {@link RuneSlot}, which only describes where a rune is equipped.
 */
public enum RuneGroup {
    ROW_1(1, RuneSlot.PRIMARY_SLOT_1),
    ROW_2(2, RuneSlot.PRIMARY_SLOT_2),
    ROW_3(3, RuneSlot.PRIMARY_SLOT_3);

    private final int row;
    private final RuneSlot primarySlot;

    RuneGroup(int row, RuneSlot primarySlot) {
        this.row = row;
        this.primarySlot = primarySlot;
    }

    /** 1, 2 or 3. */
    public int getRow() {
        return row;
    }

    /** The primary slot this row is equipped in. */
    public RuneSlot getPrimarySlot() {
        return primarySlot;
    }

    public static RuneGroup fromPrimarySlot(RuneSlot slot) {
        for (RuneGroup group : values()) {
            if (group.primarySlot == slot) {
                return group;
            }
        }
        return null;
    }
}
