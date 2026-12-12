package com.cultivera.cvera.compat.optional;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.machine.MachineLayout;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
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
            if (data.contains(key) && !stack(data.getCompound(key)))
                return key + " " + data.getCompound(key).getString("id");
        }
        if (!data.contains("machine")) return data.contains("holding") ? null : "missing machine";
        var layout = MachineLayout.all().get(data.getString("machine"));
        if (layout == null || data.getInt("version") != 1) return "machine or schema version";
        var items = data.getCompound("inventory");
        for (String key : items.getAllKeys()) {
            var tag = items.getCompound(key);
            if (!stack(tag)) return "inventory " + tag.getString("id");
            if (!key.matches("0|[1-9][0-9]?")
                    || Integer.parseInt(key)
                            >= (layout.kitchen() ? layout.materials() : layout.size()))
                return "unknown slot";
        }
        for (int i = 0; i < layout.tanks().size(); i++) {
            String key = data.getString("fluid" + i);
            int amount = data.getInt("amount" + i);
            if (amount < 0
                    || amount > layout.tanks().get(i).capacity()
                    || amount > 0 && !fluid(key)) return "tank " + key;
        }
        var signature = data.getCompound("signature");
        for (String key : signature.getAllKeys()) {
            if (key.equals("dish") || key.startsWith("slot") || key.startsWith("yield")) {
                if (!stack(signature.getCompound(key)))
                    return "batch " + signature.getCompound(key).getString("id");
            } else if (key.startsWith("liquid")
                    || key.startsWith("output")
                    || key.startsWith("grade")) {
                if (!fluid(signature.getString(key)))
                    return "batch fluid " + signature.getString(key);
            }
        }
        if (data.contains("grade")) {
            String id = signature.getString("recipe");
            var brew = Catalogs.active().brews().get(id);
            int grade = data.getInt("grade"), batches = data.getInt("batches");
            if (!layout.passive()
                    || brew == null
                    || grade < 0
                    || grade > 3
                    || batches < 1
                    || batches > (layout.path().equals("iron_barrel") ? 4 : 1))
                return "sealed recipe " + id;
            for (int i = 0; i < 3; i++)
                if (!brew.grades().get(i).equals(signature.getString("grade" + i)))
                    return "grade " + id;
            int volume = data.getInt("amount1");
            if (volume > batches * brew.outputMb()
                    || (grade == 0
                            ? volume != 0
                            : volume <= 0
                                    || !brew.grades()
                                            .get(grade - 1)
                                            .equals(data.getString("fluid1"))))
                return "sealed volume " + id;
            if (grade > 0 && !data.getBoolean("opened") && volume != batches * brew.outputMb())
                return "partial unopened batch " + id;
        }
        return null;
    }

    private static boolean valid(String id) {
        if (id.length() > 256 || ResourceLocation.tryParse(id) == null || !id.contains(":"))
            return false;
        String mod = id.substring(0, id.indexOf(':'));
        return !mod.startsWith("kaleidoscope_") || Catalogs.modules().enabled(mod);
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
        String id = tag.getString("id");
        int count = tag.contains("Count") ? tag.getInt("Count") : tag.getInt("count");
        if (!valid(id)
                || id.equals("minecraft:air")
                || count < 1
                || count > 127
                || !Catalogs.registry().item(id)
                || !Catalogs.visible(id)) return false;
        for (String field : tag.getCompound("components").getAllKeys()) {
            String key = field.startsWith("!") ? field.substring(1) : field;
            if (!valid(key) || !Catalogs.registry().component(key)) return false;
        }
        return true;
    }
}
