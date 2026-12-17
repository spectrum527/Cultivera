package com.cultivera.cvera;

import com.machinera.mhera.world.MachineAutomation;
import com.mojang.logging.LogUtils;
import com.wikiera.core.model.WikiAnchor;
import com.wikiera.core.model.WikiBlock;
import com.wikiera.mc.WikiClientRuntime;
import java.util.regex.Pattern;
import java.util.TreeSet;

/** Checks the actual creative inventory against Wikiera's live client repository. */
public final class WikiInventory {
    private WikiInventory() {}

    /** Every visible item must have precisely one entry of its own. */
    public static int check() {
        var items = new TreeSet<String>();
        Content.display(item -> items.add(MachineAutomation.id(item.getDefaultInstance())));
        var wiki = WikiClientRuntime.get().repository();
        var articles = new TreeSet<String>();
        for (var id : items) {
            var links = wiki.resolveAllItemBindings(id);
            if (links.size() != 1) throw new IllegalStateException(id + " bindings: " + links);
            var page = wiki.getEntry(links.get(0)).orElseThrow();
            if (!page.icon().equals(id) || page.sections().isEmpty()
                    || !articles.add(page.id()) || !page.language().equals(wiki.getLanguage()))
                throw new IllegalStateException("Wrong page " + id);
        }
        var pages = wiki.getEntries("cvera");
        // Stable block and ingredient IDs keep eleven manual pages for pre-existing worlds.
        boolean kitchen=com.cultivera.cvera.catalog.Catalogs.modules().enabled("farmersdelight");
        if (items.size() < (kitchen ? 187 : 124) || pages.size() != items.size() + (kitchen ? 1 : 12))
            throw new IllegalStateException("Visible " + items.size() + " pages " + pages.size());
        var pattern = Pattern.compile("§<link;([^;]+);");
        int checked = 0;
        for (var page : pages) {
            for (var section : page.sections()) {
                for (var block : section.blocks()) {
                    if (!(block instanceof WikiBlock.Paragraph paragraph)) continue;
                    var links = pattern.matcher(paragraph.text());
                    while (links.find()) {
                        var target = WikiAnchor.parse(links.group(1));
                        var article = wiki.getEntry(target).orElseThrow(
                                () -> new IllegalStateException("Broken link " + target));
                        if (article.findSection(target.sectionId()).isEmpty())
                            throw new IllegalStateException("Missing section " + target);
                        checked++;
                    }
                }
            }
        }
        LogUtils.getLogger().info("CVERA WIKI LINKS {} resolved", checked);
        return items.size();
    }
}
