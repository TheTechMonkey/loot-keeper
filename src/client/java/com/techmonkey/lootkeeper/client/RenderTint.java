package com.techmonkey.lootkeeper.client;

/** The tint for the chest or shulker box being drawn right now (render thread only). */
public final class RenderTint {
    public static int current = ClientMarkers.NO_TINT;

    private RenderTint() {
    }
}
