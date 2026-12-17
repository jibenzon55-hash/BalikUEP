package com.balikuep.item;

import jakarta.validation.constraints.NotNull;

/** True hides a post, false restores it. */
public record VisibilityRequest(@NotNull(message = "Choose hidden or visible.") Boolean hidden) {
}
