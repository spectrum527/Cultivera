package com.cultivera.cvera.compat.optional;

import com.cultivera.cvera.GameBindings;
import com.cultivera.cvera.SaveTags;
import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.machine.MachineLayout;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import org.slf4j.LoggerFactory;

/**
 * Reads only the raw IDs and quantities, before a platform stack codec can discard missing data.
 */
public final class Quarantine {
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private Quarantine() {}

    /**
     * True means retain the entire input unchanged. No individual slot should be restored twice.
     */
    public static boolean unavailable(CompoundTag data) {
        String reason = check(data);
        if (reason == null) return false;
        if (REPORTED.size() < 256 && REPORTED.add(reason))
            LoggerFactory.getLogger(Quarantine.class)
                    .warn(
                            "Isolated a Cultivera machine before decoding unavailable data ({}). Restore its dependency and reload.",
                            reason);
        return true;
    }

    private static String check(CompoundTag data) {
        for (String key : Set.of("holding", "serving")) {
            if (data.contains(key) && !stack(SaveTags.getCompound(data, key)))
                return key + " " + SaveTags.getString(SaveTags.getCompound(data, key), "id");
        }
        if (!data.contains("machine")) return data.contains("holding") ? null : "missing machine";
        var layout = MachineLayout.all().get(SaveTags.getString(data, "machine"));
        if (layout == null
                || SaveTags.getInt(data, "version") != 2
                || !data.contains("fe")
                || data.contains("energy")
                || SaveTags.getLong(data, "fe") < 0) return "machine or schema version";
        var items = SaveTags.getCompound(data, "inventory");
        for (String key : SaveTags.keys(items)) {
            var tag = SaveTags.getCompound(items, key);
            if (!stack(tag)) return "inventory " + SaveTags.getString(tag, "id");
            if (!key.matches("0|[1-9][0-9]?")
                    || Integer.parseInt(key)
                            >= (layout.kitchen() ? layout.materials() : layout.size()))
                return "unknown slot";
        }
        for (int i = 0; i < layout.tanks().size(); i++) {
            String key = SaveTags.getString(data, "fluid" + i);
            int amount = SaveTags.getInt(data, "amount" + i);
            if (amount < 0
                    || amount > layout.tanks().get(i).capacity()
                    || amount > 0 && !fluid(key)) return "tank " + key;
        }
        var signature = SaveTags.getCompound(data, "signature");
        for (String key : SaveTags.keys(signature)) {
            if (key.equals("dish") || key.startsWith("slot") || key.startsWith("yield")) {
                if (!stack(SaveTags.getCompound(signature, key)))
                    return "batch "
                            + SaveTags.getString(SaveTags.getCompound(signature, key), "id");
            } else if (key.startsWith("liquid")
                    || key.startsWith("output")
                    || key.startsWith("grade")) {
                if (!fluid(SaveTags.getString(signature, key)))
                    return "batch fluid " + SaveTags.getString(signature, key);
            }
        }
        if (data.contains("grade")) {
            String id = SaveTags.getString(signature, "recipe");
            var brew = Catalogs.active().brews().get(id);
            int grade = SaveTags.getInt(data, "grade"), batches = SaveTags.getInt(data, "batches");
            if (!layout.passive()
                    || brew == null
                    || grade < 0
                    || grade > 3
                    || batches < 1
                    || batches > (layout.path().equals("iron_barrel") ? 4 : 1))
                return "sealed recipe " + id;
            for (int i = 0; i < 3; i++)
                if (!brew.grades().get(i).equals(SaveTags.getString(signature, "grade" + i)))
                    return "grade " + id;
            int volume = SaveTags.getInt(data, "amount1");
            if (volume > batches * brew.outputMb()
                    || (grade == 0
                            ? volume != 0
                            : volume <= 0
                                    || !brew.grades()
                                            .get(grade - 1)
                                            .equals(SaveTags.getString(data, "fluid1"))))
                return "sealed volume " + id;
            if (grade > 0
                    && !SaveTags.getBoolean(data, "opened")
                    && volume != batches * brew.outputMb()) return "partial unopened batch " + id;
        }
        return null;
    }

    private static boolean valid(String id) {
        if (id.length() > 256 || GameBindings.parse(id) == null || !id.contains(":")) return false;
        String mod = id.substring(0, id.indexOf(':'));
        return (!mod.startsWith("kaleidoscope_") && !mod.equals("farmersdelight"))
                || Catalogs.modules().enabled(mod);
    }

    private static boolean fluid(String id) {
        if (!valid(id) || id.equals("minecraft:empty") || !Catalogs.registry().fluid(id))
            return false;
        var plan = Catalogs.plan();
        var active = Catalogs.active();
        if (plan.liquids().containsKey(id)) return active.liquids().containsKey(id);
        if (plan.wines().containsKey(id)) return active.wines().containsKey(id);
        return !plan.stills().containsKey(id) || active.stills().containsKey(id);
    }

    private static boolean stack(CompoundTag tag) {
        String id = SaveTags.getString(tag, "id");
        int count =
                tag.contains("Count")
                        ? SaveTags.getInt(tag, "Count")
                        : SaveTags.getInt(tag, "count");
        if (!valid(id)
                || id.equals("minecraft:air")
                || count < 1
                || count > 127
                || !Catalogs.registry().item(id)
                || !Catalogs.visible(id)) return false;
        for (String field : SaveTags.keys(SaveTags.getCompound(tag, "components"))) {
            String key = field.startsWith("!") ? field.substring(1) : field;
            if (!valid(key) || !Catalogs.registry().component(key)) return false;
        }
        return true;
    }
}
