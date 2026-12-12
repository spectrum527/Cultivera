package com.cultivera.cvera.machine;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.ClientHooks;

/** Deliver clicks through the same pre/post hooks used by the viewer integrations. */
final class ViewerClick {
    private ViewerClick() {}

    static boolean press(Minecraft mc, int x, int y) {
        var screen = mc.screen;
        boolean hit = ClientHooks.onScreenMouseClickedPre(screen, x, y, 0);
        if (!hit) {
            hit = screen.mouseClicked(x, y, 0);
            hit = ClientHooks.onScreenMouseClickedPost(screen, x, y, 0, hit);
        }
        if (mc.screen == screen && !ClientHooks.onScreenMouseReleasedPre(screen, x, y, 0)) {
            boolean released = screen.mouseReleased(x, y, 0);
            ClientHooks.onScreenMouseReleasedPost(screen, x, y, 0, released);
        }
        return hit;
    }
}
