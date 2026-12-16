package com.balikuep.item;

/** A found item goes OPEN, RESERVED, RETURNED. A lost item goes OPEN, RESOLVED. */
public enum ItemStatus {
    OPEN,
    RESERVED,
    RETURNED,
    RESOLVED
}
