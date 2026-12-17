"""Exercise the production JARs using only a new world's dedicated server console."""


def fixtures(mc, kitchen):
    """Initial and expected block data, validated by the game's own NBT matcher."""

    modern = mc.startswith("26.")

    def stack(item, count=1, slot=None):
        key = f"count:{count}" if mc not in ("1.19.2", "1.20.1") else f"Count:{count}b"
        position = "" if slot is None or modern else f"Slot:{slot}b,"
        return "{" + position + f'id:"{item}",' + key + "}"

    def states(machine, energy, items, extra):
        parts = ",".join(f'"{key}":{value}' for key, value in items.items())
        return (
            '{cvera:{version:2,machine:"'
            + machine
            + '",fe:'
            + str(energy)
            + "L,inventory:{"
            + parts
            + "}"
            + ("," + extra if extra else "")
            + "}}"
        )

    def machine(x, path, energy, inputs, outputs, first="", final="", height=295):
        return (
            f"{x} {height} 3",
            "cvera:" + path,
            states(path, energy, inputs, first),
            states(path, 0, outputs, final),
        )

    def canner(x, items, product, mode=0, fluid=""):
        # 26.x indexes a dense list, with the tank key and mB saved separately.
        if modern:
            suffix = f',mhera_input_fluid:"{fluid}",mhera_input_amount:250' if fluid else ""
            initial = (
                "{fe:400L,mhera_mode:"
                + str(mode)
                + ",items:["
                + ",".join(items)
                + "]"
                + suffix
                + "}"
            )
            return (
                f"{x} 295 3",
                "mhera:canner",
                initial,
                "{fe:0L,mhera_input_amount:0,items:[" + product + "]}",
            )
        suffix = ',mhera_input_fluid:{FluidName:"' + fluid + '",Amount:250}' if fluid else ""
        initial = (
            "{fe:400L,mhera_mode:"
            + str(mode)
            + ",Items:["
            + ",".join(items)
            + "]"
            + suffix
            + "}"
        )
        final = "{fe:0L,Items:[" + product + "]}"
        return f"{x} 295 3", "mhera:canner", initial, final

    grapes = {0: stack("cvera:grape"), 1: stack("minecraft:dirt")}
    tomato = stack("farmersdelight:tomato")
    preset = 'preset:1b,filter:"farmersdelight:cooking/tomato_sauce"'
    carrot = stack("minecraft:golden_carrot", slot=1)
    water = 'fluid0:"minecraft:water",amount0:250'
    lines = [
        machine(
            1,
            "organic_chamber",
            19200,
            grapes,
            {**grapes, 2: stack("cvera:grape")},
            water,
            "amount0:0",
        ),
        machine(
            2,
            "organic_chamber",
            57600,
            grapes,
            {**grapes, 2: stack("cvera:grape", 3)},
            water + ',fluid1:"mhera:fertilizer_slurry",amount1:100',
            "amount0:0,amount1:0",
        ),
        machine(
            3,
            "can_shaper",
            1280,
            {0: stack("mhera:tin_casing")},
            {1: stack("cvera:empty_can")},
        ),
        machine(
            4,
            "juicer",
            1280,
            {0: stack("cvera:grape", 2)},
            {},
            final='fluid1:"cvera:juice/cvera/grape",amount1:250',
        ),
        machine(5, "kitchen_base", 2400, {}, {}),
        machine(
            5,
            "electric_pot",
            0,
            {0: tomato, 1: tomato, 7: stack("minecraft:bowl")},
            {8: stack("farmersdelight:tomato_sauce")},
            height=296,
        ),
        machine(
            6,
            "food_processor",
            2400,
            {0: stack("minecraft:wheat")},
            {1: stack("cvera:wheat_flour")},
            "mode:1",
        ),
        machine(
            7,
            "rectifier",
            1280,
            {},
            {},
            'fluid0:"cvera:wine/red_wine/young",amount0:250',
            'amount0:0,fluid1:"mhera:ethanol",amount1:40',
        ),
        canner(
            8,
            [stack("minecraft:glass_bottle", slot=0)],
            stack("cvera:bottle/juice/cvera/grape", slot=9),
            1,
            "cvera:juice/cvera/grape",
        ),
        canner(
            9,
            [stack("cvera:empty_can", slot=0), carrot],
            stack("cvera:can/minecraft/golden_carrot", slot=9),
        ),
        canner(
            10,
            [stack("mhera:tin_can", 6, 0), carrot],
            stack("mhera:filled_tin_can", 6, 9),
        ),
        machine(11, "kitchen_base", 4800, {}, {}),
        machine(
            11,
            "electric_pot",
            0,
            {3: stack("farmersdelight:tomato", 4), 7: stack("minecraft:bowl", 2)},
            {8: stack("farmersdelight:tomato_sauce", 2)},
            first=preset,
            final=preset,
            height=296,
        ),
    ]

    return [
        row
        for row in lines
        if kitchen or row[1] not in {"cvera:kitchen_base", "cvera:electric_pot"}
    ]


def install(mc, send, kitchen):
    for pos, block, initial, _ in fixtures(mc, kitchen):
        send(f"setblock {pos} {block}{initial}")
    send("say CVERA_PRODUCTION_READY")


def check(mc, send, kitchen):
    for i, (pos, block, _, expected) in enumerate(fixtures(mc, kitchen)):
        send(f"data get block {pos}")
        conditions = f"if block {pos} {block}{expected}"
        if block == "mhera:canner" and mc.startswith("26."):
            conditions += f" if data block {pos} items[9].id unless data block {pos} items[0].id unless data block {pos} items[1].id"
        elif block == "mhera:canner":
            conditions += (
                f" unless data block {pos} mhera_input_fluid unless data block {pos} Items[1]"
            )
        elif block not in ("cvera:organic_chamber", "cvera:kitchen_base"):
            conditions += f' unless data block {pos} cvera.inventory."0"'
            if block == "cvera:electric_pot":
                for slot in range(1, 8):
                    conditions += f' unless data block {pos} cvera.inventory."{slot}"'
        send(f"execute {conditions} run say CVERA_PRODUCTION_OK_{i:02}")
    send("say CVERA_PRODUCTION_FINISHED")


def verify(mc, body, kitchen):
    missing = [
        f"{pos} {block}"
        for i, (pos, block, _, _) in enumerate(fixtures(mc, kitchen))
        if f"[Server] CVERA_PRODUCTION_OK_{i:02}" not in body
    ]
    if missing:
        raise RuntimeError("Missing in-game production outputs for " + ", ".join(missing))
