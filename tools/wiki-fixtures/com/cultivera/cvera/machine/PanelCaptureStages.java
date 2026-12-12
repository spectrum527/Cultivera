package com.cultivera.cvera.machine;

import com.cultivera.cvera.WikiInventory;
import com.mojang.logging.LogUtils;
import com.wikiera.mc.WikiClientRuntime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;

/** Isolated world and client used only by tools/test_wiki.py. */
final class PanelCaptureStages {
    private static final String WORLD = "Cultivera Wiki " + UUID.randomUUID();
    private static final List<String> ITEMS = List.of(
            "grape_seeds", "organic_chamber", "electric_pot", "can/minecraft/golden_apple",
            "bottle/juice/farmersdelight/cooked_rice", "bowl/corn_porridge",
            "meal_flask", "bottle/wine/brandy/reserve", "ethanol_cell", "ethanol_bucket",
            "bottle/sauce/kaleidoscope_cookery/tea_egg", "bottle/wine/ice_wine/aged");
    private static int stage, wait, elapsed, index, count;

    static void tick() {
        if (!"1".equals(System.getenv("CVERA_WIKI_CAPTURE")) || stage < 0) return;
        var mc = Minecraft.getInstance();
        try {
            if (++elapsed > 2400) throw new IllegalStateException("Timed out stage " + stage);
            if (wait-- > 0 || BaseShot.overlay(mc)) return;
            if (stage == 0) {
                if (!PanelCapture.ready(mc)) return;
                mc.options.pauseOnLostFocus = false;
                stage = 1;
                PanelCapture.create(mc, WORLD);
                return;
            }
            var server = mc.getSingleplayerServer();
            if (server == null || mc.level == null || mc.player == null) return;
            if (!server.getWorldData().getLevelName().equals(WORLD)) throw new IllegalStateException("Wrong world");
            var wiki = WikiClientRuntime.get();
            if (stage == 1) {
                if (BaseShot.screen(mc) != null) return;
                stage = 2;
                wait = 30;
                return;
            }
            if (stage == 2) {
                count = WikiInventory.check();
                Files.createDirectories(Path.of("screenshots/wiki"));
                stage = 3;
            }
            if (stage == 3) {
                if (count == 126 && (index==2 || index==4)) index++;
                if (index == ITEMS.size() || (count < 269 && index == 10)) {
                    int shots=count==126 ? 8 : index;
                    if (!Files.isRegularFile(Path.of("screenshots/wiki",ITEMS.get(index-1).replace('/', '_') + ".png"))) return;
                    LogUtils.getLogger().info("CVERA WIKI PASS {} items {} captures {}", count, shots, wiki.repository().getLanguage());
                    stage = -1;
                    mc.stop();
                    return;
                }
                String anchor = wiki.anchorForItem("cvera:" + ITEMS.get(index));
                if (anchor == null) throw new IllegalStateException("Missing page " + ITEMS.get(index));
                wiki.openWiki(anchor);
                wait = 15;
                stage = 4;
                return;
            }
            if (BaseShot.screen(mc) == null || !BaseShot.screen(mc).getClass().getName().startsWith("com.wikiera."))
                throw new IllegalStateException("Missing screen " + BaseShot.screen(mc));
            BaseShot.save(mc, "wiki/" + ITEMS.get(index).replace('/', '_') + ".png");
            BaseShot.show(mc,null);
            index++;
            stage = 3;
            wait = 3;
        } catch (Throwable e) {
            LogUtils.getLogger().error("CVERA WIKI FAILED", e);
            stage = -1;
            mc.stop();
        }
    }
}
