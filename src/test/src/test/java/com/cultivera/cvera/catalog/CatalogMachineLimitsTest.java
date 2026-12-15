package com.cultivera.cvera.catalog;

import static org.junit.jupiter.api.Assertions.*;

import com.cultivera.cvera.api.CultiveraExtensionProvider;
import com.cultivera.cvera.api.MachineProcess;
import com.cultivera.cvera.api.RegistrationContext;
import com.cultivera.cvera.compat.optional.Modules;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CatalogMachineLimitsTest {
    private static final Modules MODS = new Modules("1.20.1", Map.of("orchard", "1"));
    private final CatalogCompiler compiler = new CatalogCompiler(MODS, List.of());

    private static JsonObject example(String name) throws IOException {
        return Schema.parse(Files.readString(Path.of("src/test/fixtures/addon/" + name + ".json")));
    }

    private CatalogSnapshot compile(JsonObject profile) {
        // Launch validation runs before registry freeze, with all declared IDs available.
        return compiler.reload(Map.of("test", profile.toString()), null, 1);
    }

    @Test
    void disablingAHarvestDoesNotRemoveItsPhysicalSeed() {
        var provider =
                new CultiveraExtensionProvider() {
                    @Override
                    public String ownerId() {
                        return "orchard:fields";
                    }

                    @Override
                    public void register(RegistrationContext context) {
                        context.profile(
                                """
                    {"schema":1,"id":"cvera:crop/grape","enabled":false}
                    """);
                    }
                };
        var altered = new CatalogCompiler(MODS, List.of(provider));
        assertFalse(altered.plan.crops().containsKey("cvera:grape_crop"));
        assertEquals("cvera:grape_seeds", altered.fieldSeeds.get("cvera:grape_crop"));
        var fields = Schema.parse(compiler.plan.profiles().get("cvera:crop/grape"));
        fields.addProperty("seed", "x:y");
        assertThrows(IllegalArgumentException.class, () -> compile(fields));
        fields.addProperty("seed", "cvera:grape_seeds");
        fields.addProperty("max_age", 3);
        assertThrows(IllegalArgumentException.class, () -> compile(fields));
    }

    @Test
    void foodProcessesRequireAnExecutableMachineAndTheCorrectTankDirection() throws IOException {
        var pear = example("pear");
        var sauce = pear.getAsJsonArray("process").get(1).getAsJsonObject();
        sauce.addProperty("water_mb", 1);
        assertThrows(IllegalArgumentException.class, () -> compile(pear));
        sauce.addProperty("water_mb", 0);
        sauce.addProperty("machine", "cvera:rectifier");
        assertThrows(IllegalArgumentException.class, () -> compile(pear));

        sauce.addProperty("machine", "cvera:food_processor");
        sauce.addProperty("count", 17);
        sauce.addProperty("amount_mb", 4250);
        assertThrows(IllegalArgumentException.class, () -> compile(pear));
        sauce.addProperty("amount_mb", 4000);
        assertEquals(4000, compile(pear).liquid("sauce", "orchard:pear").amountMb());
    }

    @Test
    void porridgeMustFitBothTanksInOneBatch() throws IOException {
        var porridge = example("millet");
        porridge.addProperty("water_mb", 4001);
        assertThrows(IllegalArgumentException.class, () -> compile(porridge));
        porridge.addProperty("water_mb", 4000);
        porridge.addProperty("amount_mb", 4250);
        assertThrows(IllegalArgumentException.class, () -> compile(porridge));
        porridge.addProperty("amount_mb", 4000);
        assertEquals(4000, compile(porridge).liquid("porridge", "orchard:millet").waterMb());
    }

    @Test
    void processLimitsFollowThePhysicalMachineWithoutCappingAddonTanks() throws IOException {
        var process = example("millet_flour");
        process.addProperty("machine", "cvera:juicer");
        var input =
                Schema.parse(
                        """
                        {"fluid":"minecraft:water","amount_mb":4001}
                        """);
        var output =
                Schema.parse(
                        """
                        {"fluid":"orchard:juice","amount_mb":4000}
                        """);
        process.getAsJsonArray("fluids").add(input);
        process.getAsJsonArray("fluid_outputs").add(output);
        assertThrows(IllegalArgumentException.class, () -> compile(process));
        input.addProperty("amount_mb", 4000);
        assertTrue(compile(process).processes().containsKey("cvera:juicer"));
        output.addProperty("amount_mb", 4001);
        assertThrows(IllegalArgumentException.class, () -> compile(process));

        var provider =
                new CultiveraExtensionProvider() {
                    @Override
                    public String ownerId() {
                        return "orchard:addon";
                    }

                    @Override
                    public void register(RegistrationContext context) {
                        context.machine(
                                "orchard:press",
                                () ->
                                        new MachineProcess.Spec(
                                                1,
                                                1,
                                                1,
                                                1,
                                                MachineProcess.Supply.DIRECT,
                                                Set.of(),
                                                Set.of()));
                    }
                };
        process.addProperty("machine", "orchard:press");
        var addon = new CatalogCompiler(MODS, List.of(provider));
        var accepted = addon.reload(Map.of("press", process.toString()), null, 1);
        assertTrue(accepted.processes().containsKey("orchard:press"));
    }

    @Test
    void distillationNeedsPowerAndOnlyMashMustMatchBarrelVolume() throws IOException {
        var still = example("pear_still");
        still.addProperty("buff", "cvera:buff/brandy");
        still.addProperty("fe_per_tick", 0);
        assertThrows(IllegalArgumentException.class, () -> compile(still));
        still.addProperty("fe_per_tick", 1);
        still.addProperty("input_mb", 750);
        assertEquals(750, compile(still).stills().get("orchard:pear_wine/young").inputMb());
        still.addProperty("id", "cvera:wine/corn_whiskey");
        assertThrows(IllegalArgumentException.class, () -> compile(still));
        still.addProperty("input_mb", 1000);
        assertTrue(compile(still).brews().containsKey("cvera:wine/corn_whiskey"));
    }
}
