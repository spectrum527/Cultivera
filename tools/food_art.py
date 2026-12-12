"""Original Cultivera inventory sprites. Each character is one native texel, lit from top left."""

from PIL import Image


def raster(rows, colors):
    """Right-pad transparent space, but never silently trim a drawing or drop a colour."""
    if len(rows) > 16 or any(len(line) > 16 for line in rows):
        raise ValueError(f"Sprite exceeds 16 pixels: {rows!r}")
    table = {key: (*bytes.fromhex(rgb), 255) for key, rgb in colors.items()}
    table["."] = (0, 0, 0, 0)
    img = Image.new("RGBA", (16, 16))
    img.putdata(
        [table[p] for line in rows + ("",) * (16 - len(rows)) for p in line.ljust(16, ".")]
    )
    return img


# Crust, butter and honey. Shades turn red on the underside of the food.
BAKERY = dict(zip("12345678", "472035 762c26 a64723 d56a26 f39732 ffc94b ffeb90 fff9d5".split()))
DOUGH = dict(zip("abcd", "995442 c88b5d edba80 ffddab".split()))
LEAF = dict(zip("ghijk", "254526 42702c 79a82c b4d939 e8f364".split()))
BERRY = dict(zip("pqrstu", "32153e 59165e 852481 b93898 e768b4 ffc3e2".split()))
TOMATO = dict(zip("vwxyz", "6d172c a41b28 de2e1e ff5d2d ffa067".split()))
MEAT = dict(zip("lmno", "431e29 73282b a44131 db7447".split()))
GRAIN = dict(zip("ABCD", "511e36 8d2d46 bf5455 f99b82".split()))
KITCHEN = {**BAKERY, **DOUGH, **LEAF, **BERRY, **TOMATO, **MEAT, **GRAIN}


# No smoothing or rotated copies. The baked roll has a cut face, the dough a fold.
HARVEST = {
    "grape": (
        "..........32",
        "....hiih.342",
        "...hjkjih32.hg",
        "..hjjiihghhiihg",
        ".hhiihgppgghjig",
        "...pqpsutpqpgh",
        "..ptusrssptsrp",
        "..pssrqrqpsrqp",
        ".pqrqpturpqqp",
        ".ptsqrsrrptsp",
        ".psrqprqqrrqp",
        "..qpstprspqp",
        "..pqrqqrqp",
        "...putspp",
        "...pssrp",
        "....pqp",
    ),
    "corn": (
        ".........3443",
        "........467754",
        "......h36785753",
        ".....hi47657663",
        "....hig64676543",
        "...hjih7745563",
        "..hjig6576543gg",
        "..kih756563hiih",
        ".hjih6754hijkjh",
        ".hijh54hjkjiigh",
        "..hjhhijkiihg",
        "..hiiijjihgg",
        "..ghjiihg",
        ".3bghiig",
        ".2c3ggg",
        "..2",
    ),
    "roasted_corn": (
        ".........3333",
        "........357654",
        ".......46554653",
        "......477562553",
        ".....478865h253",
        "....34777654542",
        "...35246523532",
        "..35635445642",
        "..4655365542",
        "..356423643",
        "..23456532",
        "...233432",
        "..bc3222",
        ".bc3",
        "2c3",
        ".2",
    ),
    "sorghum": (
        "...........AB",
        ".........ABDCB",
        "........BDCBACB",
        ".......ACBABCDA",
        "......BDCADBAB",
        ".....ABABDCDCA",
        ".ghi.BDCBCABB",
        ".gijhABCAAACB",
        "..gihBCACBA.gi",
        "...ghhBCAghjih",
        ".....i54hjhig",
        ".....h6hjihg",
        "....h5ihgg",
        "....643",
        "...363",
        "...23",
    ),
    "hops": (
        ".........gh",
        "..hih...hig",
        ".hjkjhhgih.gh",
        "..hijjihghhijig",
        "...gghhihhiihg",
        "....hjkkjggh",
        "...hkjjihihg",
        "...gjihikjig",
        "...hihikjihg",
        "...hjkihihig",
        "....hjhijkhg",
        "....ghijjhg",
        ".....hjhig",
        "......ihg",
        "......gg",
    ),
    "corn_kernels": (
        "",
        "",
        "",
        ".........34",
        "....33..3764",
        "...3764.3653",
        "...4653..33",
        "....33.....34",
        ".......34.3764",
        "..34..37643653",
        ".3764.4653.33",
        ".4653..33",
        "..33",
    ),
    "grape_roll_dough": (
        "",
        "",
        "",
        "......aaaab",
        "....abddddca",
        "...ad88dsrdda",
        "..ad8dcrsqc8ca",
        "..bddcccaacdda",
        ".accbaaadd8tqba",
        ".bdadd8tqddsqba",
        ".acddcrsrcccba",
        "..abcccccbbba",
        "....aabbbaa",
    ),
    "grape_roll": (
        "",
        "",
        ".......23332",
        "....3345776542",
        "...476774rrr652",
        "..4677rrsstqr53",
        ".3575rsp765sr42",
        ".476srp6rq4qr42",
        ".365qr56ssrr542",
        ".245rq7d6654432",
        "..346rpqqq5342",
        "..23567b55432",
        "...234544332",
        ".....22221",
    ),
    "sorghum_dough": (
        "",
        "",
        "",
        "",
        ".......aaaab",
        ".....abdd8dca",
        "...abd88dddcca",
        "..ad88ddcbcddba",
        ".acddccaadddcba",
        ".bccddd8dcccbaa",
        ".abccddcccbbba",
        "..abbccbbbaa",
        "....aaaaa",
    ),
    "sorghum_flatbread": (
        "",
        "",
        "",
        ".....2333332",
        "...34567756532",
        "..4564376455642",
        ".45763465433752",
        ".56677645776543",
        ".45345676bbb432",
        ".3466754bd8cb2",
        ".23554bd8ba2.4",
        "..233b8ba2..36b",
        "....2222...2ba",
    ),
    "corn_beef_patty_mix": (
        "",
        "",
        "",
        "",
        "......vvvv",
        "....vyyyxwvv",
        "...vyz567xyxv",
        "..wzxy65yzwyxv",
        ".vxyihxxxw765w",
        ".wyzzwwyzi65xv",
        ".vxxzy56xxwwv",
        "..vwwy65wwvv",
        "....vvvvvv",
    ),
    "corn_beef_patty": (
        "",
        "",
        "",
        ".....lmmnmm",
        "...lmno6mnohml",
        "..lno57mnoglnml",
        ".mno8mln3oln65l",
        ".lonlmohi1no45m",
        ".mn167olnno1nml",
        ".lno65mno1m56ml",
        ".lmmnonmmnn45ll",
        "..lmnnlmo6nmll",
        "...llmmnnmlll",
        ".....llllll",
    ),
    "tomato_noodle_mix": (
        "",
        "",
        ".........34",
        ".......34674",
        ".....34657554",
        "....475675434",
        "...4765743453",
        "..3567434553",
        ".457544ghiggv",
        ".37643hjijwyxv",
        "..3433wxgyzzxw",
        "..23..wyxxxwwv",
        ".......vwwwvv",
        "........vvv",
    ),
    "wheat_flour": (
        "",
        "",
        ".....aab..a",
        ".....b8dbcba",
        ".....adddca",
        "......3433",
        ".....add8ca",
        "....ad88ddba",
        "...ad8d4ddcba",
        "...b8d5453cba",
        "...cdc5543cca",
        "...bdcd43dcba",
        "...abddcccbaa",
        "....aabbbaa",
    ),
    "sorghum_flour": (
        "",
        "",
        ".....aab..a",
        ".....b8dbcba",
        ".....adddca",
        "......wxvv",
        ".....add8ca",
        "....ad88ddba",
        "...ad8ddwxcca",
        "...b8dxwxvcba",
        "...cdwvwvccca",
        "...bdc4acdcba",
        "...abddcccbaa",
        "....aabbbaa",
    ),
}

# A turned wood bowl with a deep lip. The toppings and broth are drawn separately for each meal.
BOWL_BASE = (
    ".12345544333211",
    "..123333222211",
    "..123432322111",
    "...1233322111",
    "....11111111",
)
BOWLS = {
    "tomato_noodles": (
        "",
        "",
        ".......hj.i",
        "....332iigwwv",
        "..342675gwzyxv",
        ".34x78w676y67xv",
        ".4w67x66wwzxxyv",
        ".36wx67w76wwvv2",
        ".14x76wxx676w31",
        "..346x5775w431",
    ),
    "corn_porridge": (
        "",
        "",
        "",
        "....34444332",
        "..342256722221",
        ".347856566hi431",
        ".465487647i8752",
        ".35654855776452",
        ".14577676567421",
        "..134677766321",
    ),
    "rice_porridge": (
        "",
        "",
        "",
        "....34444332",
        "..3422d8dc2221",
        ".34c88d8d88dc31",
        ".4cdd88dd8d88b2",
        ".3d8dcdd88dccc2",
        ".14cd8d8ddcbb21",
        "..134dccdcb321",
    ),
    "sorghum_porridge": (
        "",
        "",
        "",
        "....34444332",
        "..342ACDCB2221",
        ".34CDCBCBADC431",
        ".4BDCBADCDCCBA2",
        ".3BCADCBBADCBA2",
        ".14BCBCADCBBA21",
        "..134BBAABB431",
    ),
}


def food(name):
    """Produce, intermediate ingredients and finished dishes."""
    name = name.split("/")[-1]
    rows = BOWLS[name] + BOWL_BASE if name in BOWLS else HARVEST[name]
    return raster(rows, KITCHEN)


# Dark edge, pulp, body, lit edge, glint. The same ink is used for a fruit's juice, jar and tin.
FLAVOURS = {
    "apple": "661729 a41e24 e53928 ff7951 ffc391",
    "cherry": "5c1429 9b1633 cf1e47 ff5071 ffa091",
    "berry": "481533 86143f bf2157 f34678 ffa3a6",
    "plum": "3b153b 742054 aa3360 dd5c86 ff9bb3",
    "grape": "32133e 581656 8f207f d43fa5 f68ad6",
    "violet": "2f204e 55307c 8452b2 b481dc f5c4ff",
    "ice": "253b6a 3064a1 4fabe0 8ceaff d7ffff",
    "lime": "294c2b 54872e 89bd2d c7e952 fafa9b",
    "leaf": "163e2c 286736 469c47 83d653 d7f18c",
    "kelp": "192e28 255442 407b50 78a854 b7dd7d",
    "olive": "434323 807528 a6ae35 d5d951 f6ffa2",
    "pumpkin": "812b19 c95015 fa831b ffb834 ffe285",
    "carrot": "842119 ce3c12 fc621b ff9738 ffe38d",
    "gold": "8c4113 da7515 ffb019 ffe343 fffca9",
    "corn": "90451e d57f1f f8b731 ffdc61 fff7ae",
    "wheat": "744024 ac642a e79a36 f7c966 ffebac",
    "toast": "60281d 9c461f d27229 f7a749 ffda87",
    "flour": "815139 b28355 e6b972 f7da9c fff2d3",
    "rice": "755649 b28c64 e2c89e fbe9c0 fffbe5",
    "beef": "481d22 782a26 a44831 e07945 ffb06c",
    "pork": "69212a aa3642 e36655 fa9a74 ffcca6",
    "mutton": "55162b 8d2633 c65044 eb7c61 ffb18c",
    "salmon": "792137 c1453c f9754b ffaa74 ffdcaa",
    "cod": "34354c 495478 6e89a1 a2bcc8 fceacc",
    "onion": "5e3151 965877 c48491 f1b5b0 ffe2cf",
}

# Legible 6x5 ingredient silhouettes. A green crown, bone, peel or ribbon is part of the mark.
MARKS = {
    "apple": "..ag../.dccb./cdcccb/bccbbb/.baab.",
    "tomato": "..hg../.chgh./cdcccb/bccbbb/.baab.",
    "sauce": ".gcgh./.dccc./aebbbc/.aaab./..aa..",
    "berry": ".hgg../.dchd./.babc./..db../..ba..",
    "grape": "...hg./.dcdc./.cbbb./..dba./..ab..",
    "chorus": "..c.a./.adb../cbeca./.bacb./...ca.",
    "melon": ".....c/..c.bc/.ccbcd/cccdhg/dhhgg.",
    "stick": "..ccc./.cdcb./.cccb./.bbb../..A...",
    "onion": "...g../..dh../.dcca./decccb/.baaa.",
    "root": "...g.h/..dchg/.dccb./.cba../.a....",
    "beet": "..h.g./.cgh../.dccb./.bcba./..ab..",
    "potato": "...bb./.bddd./.ddacc/bcdcba/.aba..",
    "baked": "...bb./.bdeb./.dEecc/bEcbaa/.baa..",
    "toxic": "...gb./.gdhc./.ddhcb/bhgcga/.aba..",
    "cabbage": "..cc../.cdcd./cdhcdb/bdgbcb/.baba.",
    "leaf": "...cc./.cdccb/cddcba/bdcba./ag....",
    "lettuce": "cd..dc/cdccdb/.cdccb/.bcbb./..aa..",
    "kelp": ".aaa../.bcdc./.dbcc./.baca./.aaab.",
    "chili": "....hg/...cch/...dcb/.cdcb./.baa..",
    "pumpkin": "..b.../.dcdcb/ccccbc/bbcbca/.aagg.",
    "corn": "...dc./..ddcb/.hccb./.cbbh./.hgg..",
    "roast": "...dc./..dbcb/.cbcb./.bba../A.....",
    "loaf": "...cb./..dedc/.dccba/dbdba./.aa...",
    "cookie": "..bb../.dacc./dccaac/bacccb/.baab.",
    "sweet": "..cb../.dVcc./dcacVc/bVcccb/.baab.",
    "pasta": "...bd./..dcdc/.dccba/cdba../.ab...",
    "dough": "....../..dc../.decd./ddcccb/.baba.",
    "bun": "..cc../.decd./dedcdb/bcccba/.aaaa.",
    "bread": "....../.dccb./cdaca./bdd..a/.aaa..",
    "rice": "..dd../.dedc./ddeecd/abccba/.aaaa.",
    "cake": "..db../.decc./dbbccb/acbaba/.aaa..",
    "wrap": "..h.../.hdgg./.hcggh/gghhgh/.bgga.",
    "steak": "...bc./.ccdac/bdcbcb/bbaaa./.aa...",
    "chop": "..ccc./.bdcb./.ccbba/.aa.EL/.....S",
    "leg": "...cc./..dccc/..dcca/.Eba../SE....",
    "meat": ".cb.dc/.ba.cb/...b../.cdcc./.abb..",
    "fish": "....../..cc.b/.adcca/.ddbbc/..a...",
    "fillet": "...dc./..dEbc/.dcEc./cbEa../.aa...",
    "bacon": ".cb..c/.EccbE/.cEEda/.bccEb/...ba.",
    "belly": "..bcc./.ddEc./.cEEcb/bbcbba/.aaaa.",
    "patty": ".bcbc./.caca./babadb/.abbb./..aa..",
    "ham": "..bbc./.cddcb/.cEeab/.bcba./SE....",
    "egg": "..cd../.dEec./.E6cb./.dccc./..ba..",
    "meatball": "...dc./.d.ba./.cb.d./.aa.cb/....a.",
    "offal": "..bca./.db.ca/.bc.ca/c.abba/.ba...",
    "skewer": "...dc./..cbba/.dcba./.cba../A.....",
    "candy": "...Ec./..cEdc/.EcbE./.cEa../A.....",
}

# Names shared between mod namespaces get the same ingredient, with a different seal.
LABELS = {
    "apple": "apple apple",
    "bread": "wheat loaf",
    "golden_apple": "gold apple",
    "enchanted_golden_apple": "gold apple",
    "cookie": "toast cookie",
    "melon_slice": "cherry melon",
    "dried_kelp": "kelp kelp",
    "carrot": "carrot root",
    "potato": "flour potato",
    "baked_potato": "toast baked",
    "poisonous_potato": "olive toxic",
    "golden_carrot": "gold root",
    "chorus_fruit": "violet chorus",
    "beetroot": "plum beet",
    "sweet_berries": "berry berry",
    "glow_berries": "pumpkin berry",
    "cooked_beef": "beef steak",
    "cooked_porkchop": "pork chop",
    "cooked_mutton": "mutton steak",
    "cooked_chicken": "toast leg",
    "cooked_rabbit": "wheat leg",
    "cooked_cod": "cod fish",
    "cooked_salmon": "salmon fish",
    "cabbage": "lime cabbage",
    "tomato": "apple tomato",
    "onion": "onion onion",
    "tomato_sauce": "cherry sauce",
    "wheat_dough": "flour dough",
    "raw_pasta": "wheat pasta",
    "pumpkin_slice": "pumpkin pumpkin",
    "cabbage_leaf": "lime leaf",
    "sweet_berry_cookie": "toast sweet",
    "melon_popsicle": "cherry stick",
    "cooked_rice": "rice rice",
    "beef_patty": "beef patty",
    "cooked_chicken_cuts": "wheat meat",
    "cooked_bacon": "pork bacon",
    "cooked_cod_slice": "cod fillet",
    "cooked_salmon_slice": "salmon fillet",
    "cooked_mutton_chops": "mutton chop",
    "smoked_ham": "mutton ham",
    "fried_egg": "corn egg",
    "grape": "grape grape",
    "corn": "corn corn",
    "roasted_corn": "toast roast",
    "sorghum_flatbread": "toast bread",
    "lettuce": "leaf lettuce",
    "red_chili": "apple chili",
    "green_chili": "leaf chili",
    "mantou": "rice bun",
    "sticky_rice_cake": "flour cake",
    "zongzi": "olive wrap",
    "cooked_lamb_chops": "mutton chop",
    "cooked_cow_offal": "beef offal",
    "cooked_pork_belly": "pork belly",
    "cooked_cut_small_meats": "beef meat",
    "cooked_meatball": "beef meatball",
    "tea_egg": "toast egg",
    "ice_grape": "ice grape",
    "green_grape": "lime grape",
    "gold_grape": "gold grape",
}
for fruit, color in (
    ("glow_berry", "pumpkin"),
    ("sweet_berry", "berry"),
    ("chorus_fruit", "violet"),
    ("apple", "apple"),
):
    LABELS[fruit + "_skewer"] = color + " skewer"
    LABELS["candied_" + fruit + "_skewer"] = color + " candy"

GLASS = {
    "O": "302339",
    "S": "545165",
    "M": "868298",
    "L": "b9bdc7",
    "W": "f1f9ed",
    "E": "fffde3",
    "P": "ffe6ac",
    "Y": "e5ae6b",
    "A": "84452a",
    "V": "b7174c",
    "g": "356023",
    "h": "84b530",
    "i": "c6ed55",
    "6": "ffb021",
}

EMPTY = (
    "",
    "....SSSSSSSS",
    "...MWLLMMMMMS",
    "..SLSSOOOOOOSO",
    "..MWSOOOOOOSLO",
    "..SLWLLLMMMMSO",
    "..OSLMMMMMSSSO",
    "..OLWLLLMMSMSO",
    "..OSLMMMMMSSSO",
    "..OLWLLLMMSMSO",
    "..OSLMMMMMSSSO",
    "..OLWLLLMMSMSO",
    "..OSLMMMMMSSSO",
    "..SLWLLMMMMLSO",
    "...OSSSSSSSSO",
)

TIN = (
    "",
    "....SSSSSSSS",
    "...MWLLWWLMLS",
    "..SWLMLSMLMMSO",
    "..MLLLMSSMMMSO",
    "..OdeccNNccbba",
    "..acEPPPPPPYba",
    "..adEPPPPPPYba",
    "..adEPPPPPPYba",
    "..adEPPPPPPYba",
    "..acEPPPPPPYba",
    "..abEPPPPPPYba",
    "..abYYYYYYYYba",
    "..acccbbbbbbba",
    "..SLWWLLLMMLSO",
    "...OSSSSSSSSO",
)

JUICE = (
    "......AAAA",
    ".....A6YYAA",
    ".....AYYAAO",
    "....SLWLLLMS",
    ".....SWLLMS",
    "....ghhNNba",
    "...hihSWbMSO",
    "...hgWddccbaO",
    "..SLWbeeeeecMO",
    "..OWedeeeeecbO",
    "..OLcdeeeeecbO",
    "..OMcdeeeeecbO",
    "..OSbceeeeebbO",
    "...Sabcbbbcda",
    "....OLMddLMS",
    ".....OSSSSO",
)

JAR = (
    "",
    "",
    "....AAAAAAAa",
    "...AYEEEPYPYA",
    "..AYPEPYEPYPAa",
    "..AbcbbNNbbbaA",
    ".aEPbEPbYPbYPba",
    ".aYaaYAabAaYAa",
    "..aWedccccdcba",
    "..aWWPPPPPPYba",
    "..aWdPPPPPPYba",
    "..aLcPPPPPPYba",
    "..aMcPPPPPPYca",
    "..aScPPPPPPYba",
    "..OaebccbbcdaO",
    "...OSMMMMMSSO",
)


def packaged(kind, path):
    """Stamp a full-colour ingredient miniature on each container. No hash-based colour codes."""
    if path == "empty_can":
        return raster(EMPTY, GLASS)
    origin, ingredient = path.split("/")[-2:]
    hue, mark = LABELS[ingredient].split()
    palette = {**GLASS, **dict(zip("abcde", FLAVOURS[hue].split()))}
    if hue in {"rice", "flour", "corn", "wheat", "gold"} and kind != "juice":
        palette["P"], palette["Y"] = "fff9e0", "f0c287"
    palette["N"] = {
        "kaleidoscope_cookery": "8ec653",
        "kaleidoscope_tavern": "ffc447",
    }.get(origin, palette["c"])
    if ingredient == "enchanted_golden_apple":
        palette["N"], palette["a"], palette["b"] = "fa95ff", "642276", "c94195"
    rows, y = {"can": (TIN, 7), "juice": (JUICE, 8), "sauce": (JAR, 9)}[kind]
    ink = MARKS[mark].split("/")
    if len(ink) != 5 or any(len(line) != 6 for line in ink):
        raise ValueError(mark)
    labelled = list(rows)
    for index, line in enumerate(ink, y):
        pixels = list(labelled[index])
        for x, code in enumerate(line, 5):
            if code != ".":
                pixels[x] = code
        labelled[index] = "".join(pixels)
    return raster(tuple(labelled), palette)


def food_fluid(path):
    """Make the liquid seen through tank glass match the bottled or plated food."""
    if path.startswith("bowl/"):
        return {
            "bowl/corn_porridge": "#fac24d",
            "bowl/sorghum_porridge": "#ae4255",
            "bowl/rice_porridge": "#f6dcaf",
        }[path]
    hue, _ = LABELS[path.rsplit("/", 1)[1]].split()
    return "#" + FLAVOURS[hue].split()[2]
