package com.cultivera.cvera.machine;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ForgeHooksClient;

/** Deliver clicks through the same pre/post hooks used by the viewer integrations. */
final class ViewerClick {
    private ViewerClick() {}

    static boolean press(Minecraft mc, int x, int y) {
        var screen = mc.screen;
        boolean hit = ForgeHooksClient.onScreenMouseClickedPre(screen, x, y, 0);
        if (!hit) {
            hit = screen.mouseClicked(x, y, 0);
            hit = ForgeHooksClient.onScreenMouseClickedPost(screen, x, y, 0, hit);
        }
        if (mc.screen == screen && !ForgeHooksClient.onScreenMouseReleasedPre(screen, x, y, 0)) {
            boolean released = screen.mouseReleased(x, y, 0);
            ForgeHooksClient.onScreenMouseReleasedPost(screen, x, y, 0, released);
        }
        return hit;
    }
}
