package dev.livingcities.property;

/** How a player may use a property. Anything but {@link #NONE} allows building, doors and containers. */
public enum PropertyAccess {
    NONE,
    /** Holds a key with the current lock number. */
    KEY,
    /** Lives there as a roommate of the owner or tenant. */
    ROOMMATE,
    /** Owner or tenant. */
    OWNER;

    public boolean allowed() {
        return this != NONE;
    }
}
