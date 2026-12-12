package com.cultivera.cvera.machine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.neoforged.neoforge.client.ClientHooks;

/** Send a full left click through NeoForge before inspecting the server's real inventory. */
final class ViewerClick {
    private ViewerClick() {}

    static boolean press(Minecraft mc, int x, int y) {
        var screen = BaseShot.screen(mc);
        var click = new MouseButtonEvent(x,y,new MouseButtonInfo(0,0));
        boolean hit = ClientHooks.onScreenMouseClickedPre(screen,click,false);
        if (!hit) {
            hit = screen.mouseClicked(click,false);
            hit = ClientHooks.onScreenMouseClickedPost(screen,click,false,hit);
        }
        if (BaseShot.screen(mc)==screen && !ClientHooks.onScreenMouseReleasedPre(screen,click)) {
            boolean released=screen.mouseReleased(click);
            ClientHooks.onScreenMouseReleasedPost(screen,click,released);
        }
        return hit;
    }
}
