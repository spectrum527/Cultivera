"""Editorial copy for Wikiera. A braced item path becomes a checked link to its article."""

# Each pair contains a search summary and one or more paragraphs on the entry page.
# Use {path} for the localized item name, or {path|label} for natural in-sentence link text.
ARTICLES = {
    "field": (
        (
            "先在野外找到野生作物或向村民换取种子，再从种葡萄、榨汁和酿酒开始上手农厨纪元。",
            "你可以去森林里找野生葡萄，或者直接向学徒级农民村民购买{grape_seeds}。把种子种在耕地上后，记得在旁边紧挨着立一格木栅栏，藤蔓才能继续往上长。成熟后右键采摘就能收果，根部会留在原地，不用重种就能等下一茬。",
            "摘到的第一批{grape}建议先留一串，放进{organic_chamber}当样本来复制。凑够两串就可以放进{juicer}榨出{bottle/juice/cvera/grape|葡萄汁}，攒到四串则能在{barrel}里酿出一桶{bottle/wine/red_wine/young|标准红葡萄酒}。",
            "其余四种作物也能在野外采到。河边和沼泽附近长着野生啤酒花，挖采就能拿到{hops_rhizome}，草甸和向日葵平原则分布着带{flax_seeds}的野生亚麻。平原上可以找到野生玉米来获取{corn_kernels}，热带草原上的{sorghum}采下来后不用再拆种子，直接就能种。",
        ),
        (
            "Gather wild crops or trade with a farmer villager, then follow grapes from planting to juicing and brewing.",
            "Look for wild grapes in forests, or buy {grape_seeds} from an apprentice farmer villager. Plant them on farmland and place a wooden fence right next to the block so the vine can keep growing. Once it ripens, right-click to pick the fruit while leaving the roots in place for the next harvest.",
            "Set one {grape} aside to use as a sample in the {organic_chamber}. Press two grapes in a {juicer} for {bottle/juice/cvera/grape|grape juice}, or save four to ferment a batch of {bottle/wine/red_wine/young|Standard Red Wine} in a {barrel}.",
            "You can find the other four crops in the wild as well. Wild hops grow near rivers and swamps for {hops_rhizome|hops rhizomes}, while meadows and sunflower plains have wild flax for {flax_seeds}. Search plains for wild corn to get {corn_kernels}, and look in savannas for {sorghum}, which can be planted directly without turning it into separate seeds.",
        ),
    ),
    "grape_seeds": (
        (
            "种葡萄用的种子，既能从野生葡萄和村民处获得，也能用一串葡萄直接合成。",
            "把一串{grape}放进合成栏，就能拆出 1 粒葡萄籽。播种到耕地后，需要在旁边紧挨着放一格木栅栏，或者在正上方架一根农夫乐事的绳索。如果没有支撑物，藤蔓长到第 3 生长阶段就会停住，没法继续结果。",
            "成熟后右键就能采摘葡萄，藤蔓会保留在原位继续生长。如果想把植株挪到别的地方，直接挖掉根部就能收回葡萄籽。",
        ),
        (
            "Grow grape vines from seeds found on wild plants, traded from apprentice farmers, or crafted from a grape.",
            "Place one {grape} in the crafting grid to get a single grape seed. After planting it on farmland, put a wooden fence next to it or hang a Farmer's Delight rope directly above it. Without a support, the vine stops growing at stage 3.",
            "Right-click a ripe vine to pick its fruit without removing the plant. If you want to move the vine somewhere else, break the root block to get the seed back.",
        ),
    ),
    "grape": (
        (
            "成熟葡萄藤可以反复采摘，每次能收 2 到 3 串，既能直接吃，也能榨汁、制酱或酿酒。",
            "用{grape_seeds}种出藤蔓后，等成熟了右键采摘，每次会收获 2 到 3 串葡萄。采完后植株会退回第 4 阶段，不用重新播种，过一段时间还会再次结果。直接吃一串可以恢复 2 点饱食度和 1.2 点饱和度。",
            "2 串葡萄可以放进{juicer}榨出 250 mB {bottle/juice/cvera/grape|葡萄汁}，或者在{food_processor}里打成{bottle/sauce/cvera/grape|葡萄酱}，葡萄酱还能用来制作{grape_roll_dough}。攒够 4 串葡萄并配上 1,000 mB 水送进{barrel}，就能酿出一批{bottle/wine/red_wine/young|红葡萄酒}。",
        ),
        (
            "A ripe grape vine can be picked repeatedly for 2 to 3 grapes at a time, and the fruit works for eating, juicing, pureeing, or brewing.",
            "Grow a vine from {grape_seeds} and right-click it once ripe to pick 2 to 3 grapes. Picking drops the vine back to stage 4 so it can fruit again later. Eating a fresh grape restores 2 hunger and 1.2 saturation.",
            "Two grapes press into 250 mB of {bottle/juice/cvera/grape|grape juice} in a {juicer}, or blend into {bottle/sauce/cvera/grape|grape purée} in a {food_processor} for making {grape_roll_dough}. Four grapes and 1,000 mB of water ferment into a batch of {bottle/wine/red_wine/young|red wine} in a {barrel}.",
        ),
    ),
    "hops_rhizome": (
        (
            "啤酒花的种植材料，可以在河流和沼泽附近采集野生啤酒花获得，也能向学徒级农民村民购买。",
            "在河岸或沼泽边找到野生啤酒花并挖采，就能拿到啤酒花根茎，也可以直接找学徒级农民村民购买。种在耕地上后，需要在旁边立一格木栅栏，或在正上方架一根农夫乐事的绳索。藤蔓长到第 3 阶段后必须有支撑物才能继续生长，就算撒骨粉也绕不过这个限制。",
            "成熟后右键可以反复采收{hops}。如果想回收根茎另找地方种，直接挖掉根部方块即可。",
        ),
        (
            "Planting stock for hops, gathered from wild vines near rivers and swamps or bought from apprentice farmers.",
            "Gather wild hops near rivers and swamps to get a rhizome, or buy one from an apprentice farmer villager. Plant it on farmland next to a wooden fence or beneath a Farmer's Delight rope. Past stage 3 the vine needs that support to grow, and bone meal cannot bypass this requirement.",
            "Right-click the mature vine to pick {hops} repeatedly. Break the root block if you want to recover the rhizome and replant it elsewhere.",
        ),
    ),
    "hops": (
        (
            "酿造麦香啤酒的必备原料，每一批只需要 1 份。",
            "用{hops_rhizome}种出藤蔓后，成熟时右键能摘到 1 到 3 份啤酒花。采完后植株会退回第 4 阶段，等它再次成熟又能继续采收。",
            "在{barrel}里放入 1 份啤酒花、3 份小麦和 1,000 mB 水，就能开始酿造。完成第一轮发酵后，就可以取出{bottle/wine/wheat_beer/young|标准品质的麦香啤酒}。",
        ),
        (
            "The flavoring ingredient for wheat beer, with one portion covering a full batch.",
            "Grow a vine from a {hops_rhizome} and right-click it when ripe to harvest 1 to 3 hops. The vine drops back to stage 4 afterward and grows back on its own.",
            "Seal 1 hops, 3 wheat, and 1,000 mB of water inside a {barrel}. After the first round of fermentation, you can draw out {bottle/wine/wheat_beer/young|Standard Wheat Beer}.",
        ),
    ),
    "flax_seeds": (
        (
            "亚麻的种子，可以在草甸和向日葵平原采集野生亚麻获得，也能找学徒级农民村民购买。",
            "把亚麻籽种在普通耕地或沃土耕地上即可，它不需要搭架子。成熟后收割一株，可以得到 2 到 3 根{flax}以及 1 到 2 粒亚麻籽，留出一粒接着种就行。",
        ),
        (
            "Find wild flax in meadows and sunflower plains, or buy flax seeds from an apprentice farmer.",
            "Plant flax seeds on regular farmland or rich soil farmland. Flax grows without any trellis or fence. Harvesting a mature plant drops 2 to 3 {flax|flax stalks} and 1 to 2 seeds, so save one seed to replant.",
        ),
    ),
    "flax": (
        (
            "收割成熟亚麻得到的茎秆，手工能剥出 1 份纤维，用刀切则能得到双倍。",
            "种下{flax_seeds}并收割成熟植株，就能得到亚麻茎。把 1 根亚麻茎放进合成栏可以直接剥出 1 份{flax_fiber}。如果装了农夫乐事，用刀在砧板上切，或者交给装了刀的{electric_board}处理，每根亚麻茎能切出 2 份纤维。",
        ),
        (
            "Harvested from mature flax plants; strip it by hand for one fiber, or cut it with a knife for two.",
            "Grow {flax_seeds} and harvest the mature plants for flax stalks. Crafting one stalk by hand gives 1 {flax_fiber}. With Farmer's Delight installed, cutting a stalk with a knife on a cutting board or in an {electric_board} doubles the yield to 2 fibers.",
        ),
    ),
    "flax_fiber": (
        (
            "处理亚麻茎得到的纤维材料，2 份能搓成线，3 份能编成亚麻带。",
            "把{flax}放进合成栏手剥，或者用刀切割，都能获得亚麻纤维。在合成栏任意位置放 2 份纤维可以合成 1 根线，把 3 份纤维横向排成一排则能合成 1 条{linen_strap}。",
        ),
        (
            "Processed from flax stalks; craft two into string or three into a linen strap.",
            "Strip {flax} in a crafting grid or cut it with a knife to get flax fiber. Place 2 fibers anywhere in the crafting grid to make string, or line up 3 fibers in a horizontal row to weave a {linen_strap}.",
        ),
    ),
    "linen_strap": (
        (
            "用 3 份亚麻纤维横向合成的背带，用来装配餐瓶。",
            "在工作台把 3 份{flax_fiber}横排成一行就能合成亚麻带。制作{meal_flask}时，把亚麻带放在工作台第一行正中间，正下方放一只完全清空的{mhera:fluid_cell}。",
        ),
        (
            "A woven strap crafted from three flax fibers, used when assembling a meal flask.",
            "Place 3 {flax_fiber|flax fibers} in a horizontal row to craft a linen strap. When making a {meal_flask}, put the strap in the top center slot directly above a completely empty {mhera:fluid_cell}.",
        ),
    ),
    "corn_kernels": (
        (
            "玉米的种子，除了野外采集和交易，也能把一根玉米直接拆成两粒。",
            "在平原和向日葵平原可以采集野生玉米，也能向学徒级农民村民购买玉米粒，或者把 1 根{corn}放进合成栏拆成 2 粒。",
            "玉米种在耕地上，长到第 4 阶段后会变成两格高的作物。如果正上方有方块挡住，植株就会卡在第 3 阶段不再继续长。成熟后收割一株，能拿到 1 到 2 根{corn}和 1 到 2 粒玉米粒。",
        ),
        (
            "Seeds for growing corn, gathered from wild plants, traded from farmers, or split from an ear of corn.",
            "Look for wild corn in plains and sunflower plains, trade with an apprentice farmer, or place one ear of {corn} in a crafting grid to get 2 kernels.",
            "Plant kernels on farmland with at least one empty block above them. Starting at stage 4, corn grows two blocks tall, and anything overhead will stall it at stage 3. A mature plant yields 1 to 2 ears of {corn} and 1 to 2 kernels.",
        ),
    ),
    "corn": (
        (
            "既能直接啃、烤着吃或煮玉米粥，也能拿去拌肉饼馅和酿造玉米威士忌。",
            "种下{corn_kernels}并在成熟后收割就能拿到玉米。生吃 1 根恢复 2 点饱食度和 1.2 点饱和度，架在营火上烤成{roasted_corn}后管饱得多。",
            "2 根玉米加 500 mB 水能在{porridge_cooker}里煮出两碗{bowl/corn_porridge|玉米粥}，1 根玉米还能和面团、牛肉酱一起拌出两份{corn_beef_patty_mix}。如果攒够 4 根，放进{barrel}发酵成酒醪，再经过{distiller}蒸馏，就能酿出{bottle/wine/corn_whiskey/young|玉米威士忌}。",
        ),
        (
            "Eat corn raw, roast it over a campfire, cook porridge, mix patty filling, or ferment mash for whiskey.",
            "Grow corn from {corn_kernels}. Eating a fresh ear restores 2 hunger and 1.2 saturation, while roasting it over a campfire turns it into much more filling {roasted_corn}.",
            "Two ears and 500 mB of water cook into two bowls of {bowl/corn_porridge|corn porridge} in a {porridge_cooker}, and one ear goes into a batch of two {corn_beef_patty_mix|corn beef patty mixes}. Four ears ferment into mash in a {barrel} so a {distiller} can turn it into {bottle/wine/corn_whiskey/young|Corn Whiskey}.",
        ),
    ),
    "sorghum": (
        (
            "高粱不需要单独拆种子，采下来就能直接种，每株成熟后能收 3 到 5 粒。",
            "在热带草原可以找到野生高粱，也能向学徒级农民村民购买。高粱和玉米一样会长到两格高，种在耕地上时记得给正上方留出一格空位，收割后留 1 粒接着种就行。",
            "在干磨模式的{food_processor}里可以把高粱磨成{sorghum_flour}，用 2 粒还能在{porridge_cooker}里煮出两碗{bowl/sorghum_porridge|高粱粥}。攒够 4 粒放进{barrel}发酵成酒醪，再经{distiller}蒸馏，就能得到{bottle/wine/sorghum_spirit/young|高粱烧}。",
        ),
        (
            "Plant sorghum directly without separate seeds; each mature stalk yields 3 to 5 grains.",
            "Gather wild sorghum in savannas or buy it from an apprentice farmer villager. Like corn, sorghum grows two blocks tall, so leave one empty block above the farmland and keep one grain after harvest to replant.",
            "Mill sorghum in a {food_processor} to make {sorghum_flour}, or cook 2 grains in a {porridge_cooker} for two bowls of {bowl/sorghum_porridge|sorghum porridge}. Four grains ferment into mash in a {barrel}, which a {distiller} turns into {bottle/wine/sorghum_spirit/young|Sorghum Spirit}.",
        ),
    ),
    "empty_can": (
        (
            "可以重复使用的食品空罐，装入一件食材做成罐头，吃完后空罐会退回背包。",
            "在{can_shaper}中放入锡质外壳或铁质外壳，就能压出空罐头。把空罐头和一件支持的食材一起放进{mhera:solid_canner}，或者使用{mhera:canner}的固体装罐模式，就能封装成对应的罐头。",
            "这种空罐头和机电纪元原有的空锡罐各自走不同的配方。以金胡萝卜为例，用农厨纪元的空罐头时，1 根金胡萝卜配 1 个空罐头，产出 1 份{can/minecraft/golden_carrot}；如果改用机电纪元的空锡罐，机器则会走机电纪元原本的配方，消耗 6 个空锡罐，产出 6 个满锡罐。",
        ),
        (
            "A reusable food can that seals one ingredient and returns to your inventory after you eat it.",
            "Press a tin casing or an iron casing in the {can_shaper} to make an empty can. Put the can and a supported food item into a {mhera:solid_canner}, or use solid canning mode in a {mhera:canner}, to seal it.",
            "This can is separate from Machinera's tin cans. One golden carrot with one Cultivera empty can makes one {can/minecraft/golden_carrot}, while using Machinera tin cans runs Machinera's original recipe and fills 6 tin cans from a single golden carrot.",
        ),
    ),
    "meal_flask": (
        (
            "随身餐瓶可装 8,000 mB 果蔬汁、酱料或粥，每次喝下去都会把饱食度和饱和度一次性补满。",
            "合成餐瓶时必须使用完全排空的{mhera:fluid_cell}。做好后，用{mhera:canner}的灌装模式往里注入一种果汁、酱料或粥就能使用。想换别的食物时必须先把瓶里剩下的液体排空，各种酒类也不能装进餐瓶。",
            "只要饱食度低于 20，长按右键就能喝。餐瓶会分别计算补满饱食度和补满饱和度所需的液体量，按较多的一项一次性扣除，并按整数 mB 向上取整。如果里面的液体带有特殊效果（比如粥或金苹果汁），用量会按 250 mB 一整份向上取整。比如饱食度 14、饱和度 5 时，喝苹果汁要消耗 1,563 mB。剩下的液体不够一次性补满时不会饮用；饱食度已经满到 20 时，就算饱和度见底也不能单独补。",
            "安装 Curios 后，把餐瓶放进“首饰”栏的功能槽就能自动进食。外观槽只显示餐瓶。手持餐瓶时，潜行右键可开关自动进食。原料的增益和负面效果都会保留。",
        ),
        (
            "Holds 8,000 mB of juice, purée, or porridge, and refills both hunger and saturation to full in one drink.",
            "Use a completely empty {mhera:fluid_cell} when crafting the flask. Fill it with one kind of juice, purée, or porridge using the filling mode of a {mhera:canner}. Empty the flask before switching to another food. Alcohol cannot be loaded into it.",
            "Hold right-click whenever your hunger is below 20. The flask checks how much liquid it takes to fill your hunger and how much it takes to fill your saturation, then draws the larger amount rounded up to the next mB. If the liquid has a special effect, such as porridge or golden apple juice, the dose rounds up to full 250 mB servings instead. For example, at 14 hunger and 5 saturation, apple juice costs 1,563 mB. If not enough liquid remains for a full refill, it drinks nothing, and you cannot drink at 20 hunger just to top up saturation.",
            "With Curios installed, equip the flask in a functional Head slot for automatic feeding. Cosmetic slots only display the flask. Sneak and right-click with the flask in hand to toggle automatic feeding. Both beneficial and harmful food effects still apply.",
        ),
    ),
    "ethanol_cell": (
        (
            "装有 1,000 mB 乙醇的流体单元，送进半流质发电机烧完可发出 96,000 FE。",
            "把酿好的酒送进{rectifier}提取乙醇，再装进{mhera:fluid_cell}就能得到乙醇单元。以红葡萄酒为例，每 250 mB 能提炼出 40 mB 乙醇，装满一整个单元需要 25 份（6,250 mB）。",
            "把乙醇单元放进{mhera:semifluid_generator}即可发电，烧完后会退回空的流体单元。这 96,000 FE 是发电机发出的总电量，算实际净收益时，记得扣除培育、蒸馏和精馏花掉的电。",
        ),
        (
            "Holds 1,000 mB of ethanol and generates 96,000 FE when burned in a Semifluid Generator.",
            "Run finished wine or spirits through a {rectifier} to extract ethanol, then fill a {mhera:fluid_cell}. Red wine yields 40 mB of ethanol per 250 mB, so a full cell takes 25 portions (6,250 mB).",
            "Place the cell in a {mhera:semifluid_generator} to burn the fuel and get the empty cell back. The 96,000 FE figure is total generator output, so subtract any power spent on growing, distilling, and rectifying to find your net gain.",
        ),
    ),
    "ethanol_bucket": (
        (
            "装有 1,000 mB 乙醇的铁桶，和乙醇单元的容量与发电量相同。",
            "等{rectifier}的输出储罐攒够至少 1,000 mB 乙醇后，拿空铁桶右键机器就能打出一桶乙醇。它装的液量和 1 个{ethanol_cell}完全一样。",
            "手持乙醇桶右键{mhera:semifluid_generator}，就能把乙醇倒进去并收回空铁桶，烧完同样可以发出 96,000 FE。",
        ),
        (
            "Holds 1,000 mB of ethanol, matching the capacity and energy output of an ethanol cell.",
            "Wait until the output tank of a {rectifier} holds at least 1,000 mB of ethanol, then right-click the machine with an empty bucket. One bucket holds the same amount as an {ethanol_cell}.",
            "Right-click a {mhera:semifluid_generator} with the ethanol bucket to pour the fuel in and keep the empty bucket. Burning a full bucket generates 96,000 FE.",
        ),
    ),
}

ARTICLES.update(
    {
        "wheat_flour": (
            (
                "把小麦干磨得到的面粉，加水混合就能做成面团。",
                "把{food_processor}切到干磨模式后放入小麦，每份小麦能磨出 1 份小麦面粉，这个过程不需要加水。",
                "装有农夫乐事时，可以在{mhera:chemical_reaction_pool}里放入 2 份小麦面粉和 250 mB 水，合成 2 份面团，之后就能继续拿去做{grape_roll_dough}或{corn_beef_patty_mix}。",
            ),
            (
                "Dry-milled from wheat; mix it with water to make dough.",
                "Switch a {food_processor} to Mill mode and load wheat. Each wheat yields 1 flour with no water required.",
                "When Farmer's Delight is installed, combine 2 wheat flour and 250 mB of water in a {mhera:chemical_reaction_pool} to get 2 wheat dough, ready for {grape_roll_dough} or {corn_beef_patty_mix}.",
            ),
        ),
        "sorghum_flour": (
            (
                "用高粱干磨出来的粉，是做高粱饼的第一步。",
                "把{sorghum}放进干磨模式的{food_processor}，每粒高粱能磨出 1 份高粱粉。攒够 2 份后，连同 250 mB 水一起送进{mhera:chemical_reaction_pool}，就能和出 2 份{sorghum_dough}。",
            ),
            (
                "Milled from sorghum grain as the first step toward sorghum flatbread.",
                "Mill {sorghum} in a {food_processor} at one grain per portion of flour. Combine 2 flour and 250 mB of water in a {mhera:chemical_reaction_pool} to make 2 portions of {sorghum_dough}.",
            ),
        ),
        "sorghum_dough": (
            (
                "由高粱粉和水在化学反应池里和成的面团，烤熟就能变成高粱饼。",
                "在{mhera:chemical_reaction_pool}里用 2 份{sorghum_flour}和 250 mB 水可以做出 2 份高粱面团。把面团放上营火烤熟，每份能做成一块{sorghum_flatbread}。",
            ),
            (
                "Dough mixed from sorghum flour and water, ready to bake into flatbread.",
                "Combine 2 {sorghum_flour} and 250 mB of water in a {mhera:chemical_reaction_pool} to make 2 portions of dough. Bake each portion over a campfire to get a {sorghum_flatbread}.",
            ),
        ),
        "tomato_noodle_mix": (
            (
                "用番茄汁、洋葱和生意面配好的半成品料包，下锅煮熟就是番茄汤面。",
                "需要安装农夫乐事。在{mhera:chemical_reaction_pool}里放入 1 份生意面、1 个洋葱和 250 mB 用农夫乐事番茄榨出的番茄汁，就能配出 1 份番茄面料包。这里必须用榨出来的番茄汁，不能拿番茄酱顶替。",
                "把料包放进农夫乐事厨锅或{electric_pot}里煮，同时准备 1 只空碗，煮好就能盛出{tomato_noodles}。",
            ),
            (
                "A prepared mix of tomato juice, onion, and raw pasta, ready to cook into tomato noodles.",
                "Requires Farmer's Delight. Combine 1 raw pasta, 1 onion, and 250 mB of fresh juice pressed from Farmer's Delight tomatoes in a {mhera:chemical_reaction_pool}. Tomato sauce will not substitute for the juice.",
                "Cook the mix in a cooking pot or an {electric_pot} with an empty bowl ready to serve {tomato_noodles}.",
            ),
        ),
        "corn_beef_patty_mix": (
            (
                "由玉米、小麦面团和牛肉酱拌出的肉饼馅，一批能做两份。",
                "先用{food_processor}把牛排打成{bottle/sauce/minecraft/cooked_beef|牛肉酱}，再把 250 mB 牛肉酱、1 根{corn}和 1 份农夫乐事面团一起送进{mhera:chemical_reaction_pool}，一次可以拌出 2 份肉饼馅。把肉饼馅放上营火烤熟，每份能烤出一块{corn_beef_patty}。",
            ),
            (
                "A filling mixed from corn, wheat dough, and beef purée, making two patties per batch.",
                "Blend steak into {bottle/sauce/minecraft/cooked_beef|beef purée} in a {food_processor}. Combine 250 mB of that purée, 1 ear of {corn}, and 1 Farmer's Delight wheat dough in a {mhera:chemical_reaction_pool} for two portions of mix. Cook each portion over a campfire to make a {corn_beef_patty}.",
            ),
        ),
        "grape_roll_dough": (
            (
                "把葡萄酱揉进面团做成的生坯，每批产出两个，烤熟就是葡萄面包卷。",
                "先用{food_processor}把两串葡萄打成 250 mB {bottle/sauce/cvera/grape|葡萄酱}，再连同 2 份农夫乐事面团送进{mhera:chemical_reaction_pool}，就能得到 2 个生坯。把每个生坯放在营火上烤熟，就能做出{grape_roll}。",
            ),
            (
                "Wheat dough folded with grape purée, making two rolls per batch.",
                "Blend 2 grapes into 250 mB of {bottle/sauce/cvera/grape|grape purée} in a {food_processor}. Combine the purée with 2 Farmer's Delight wheat dough in a {mhera:chemical_reaction_pool} to prepare two portions of roll dough, then bake each one over a campfire for a {grape_roll}.",
            ),
        ),
        "roasted_corn": (
            (
                "烤熟的玉米，每根恢复 5 点饱食度和 6 点饱和度。",
                "把{corn}架在营火上烤 600 刻（30 秒）就能得到烤玉米；如果装了农夫乐事，也可以放进{electric_skillet}里快速煎熟。烤玉米还能封装成{can/cvera/roasted_corn}，要是拿去榨汁，由于食材偏干，每份需要额外补 125 mB 水。",
            ),
            (
                "Roasted corn that restores 5 hunger and 6 saturation.",
                "Roast an ear of {corn} over a campfire for 600 ticks (30 seconds), or cook it faster in an {electric_skillet} when Farmer's Delight is installed. You can also seal it into {can/cvera/roasted_corn}, or press it for juice by adding 125 mB of water per ear.",
            ),
        ),
        "sorghum_flatbread": (
            (
                "用高粱面团烤成的饼，每块恢复 5 点饱食度和 5 点饱和度。",
                "把{sorghum_dough}放到营火上烤 600 刻（30 秒）就能做成高粱饼。烤好后除了直接吃，还可以装成{can/cvera/sorghum_flatbread}，或者送进{food_processor}打成{bottle/sauce/cvera/sorghum_flatbread|高粱饼酱}。",
            ),
            (
                "Flatbread baked from sorghum dough, restoring 5 hunger and 5 saturation.",
                "Bake {sorghum_dough} over a campfire for 600 ticks (30 seconds) to make a flatbread. You can eat it as is, seal it into {can/cvera/sorghum_flatbread}, or blend it into {bottle/sauce/cvera/sorghum_flatbread|sorghum flatbread purée} in a {food_processor}.",
            ),
        ),
        "tomato_noodles": (
            (
                "煮熟的番茄汤面，每碗恢复 8 点饱食度和 6 点饱和度，吃完会退回空碗。",
                "把 1 份{tomato_noodle_mix}放进农夫乐事厨锅或{electric_pot}，煮 200 刻（10 秒）就能做好。如果界面显示面已经煮熟却取不出来，检查一下餐具格里有没有放空碗。",
            ),
            (
                "Restores 8 hunger and 6 saturation per bowl, and returns the empty bowl after eating.",
                "Cook 1 {tomato_noodle_mix} for 200 ticks (10 seconds) in a Farmer's Delight cooking pot or an {electric_pot}. If the finished noodles stay inside the pot, make sure there is an empty bowl in the container slot.",
            ),
        ),
        "corn_beef_patty": (
            (
                "煎烤熟的玉米牛肉饼，每块恢复 6 点饱食度和 7 点饱和度。",
                "把{corn_beef_patty_mix}放在营火上加热 600 刻（30 秒），或者交给{electric_skillet}煎熟，就能得到玉米牛肉饼。每份馅烤出 1 块，拌一次馅一共能做 2 块。",
            ),
            (
                "A savory patty that restores 6 hunger and 7 saturation.",
                "Cook {corn_beef_patty_mix} over a campfire for 600 ticks (30 seconds) or in an {electric_skillet}. Each portion of mix cooks into one patty, giving two patties per batch of mix.",
            ),
        ),
        "grape_roll": (
            (
                "烤熟的葡萄面包卷，每个恢复 5 点饱食度和 4 点饱和度。",
                "把{grape_roll_dough}放上营火烤 600 刻（30 秒），或者放进{electric_skillet}加热，就能烤出葡萄面包卷。一批生坯能烤 2 个，正好用掉两串葡萄打出的 250 mB 果酱。",
            ),
            (
                "A baked roll that restores 5 hunger and 4 saturation.",
                "Bake {grape_roll_dough} over a campfire for 600 ticks (30 seconds) or cook it in an {electric_skillet}. One batch produces two rolls from the 250 mB of purée made by two grapes.",
            ),
        ),
    }
)

MACHINES = {
    "organic_chamber": (
        (
            "不用消耗样本和泥土，只要通水和通电就能持续培育出更多作物。",
            "在两个保留格里各放 1 份普通样本（不能带附魔或自定义数据）和 1 块泥土，这两格里的物品不会被消耗。机器每轮消耗 250 mB 水产出 1 份作物；如果额外供入 100 mB {mhera:fertilizer_slurry}，单轮产量会提高到 3 份。装有环保纪元时，也可以用培养液代替肥浆，但两种增效液共用同一个储罐，更换增效液前要先排空。",
            "以{grape}为例，每轮耗时 300 刻（15 秒），普通批次耗电 19,200 FE，增效批次耗电 57,600 FE。界面里有三档模式可选。“自动”模式会在开工时判断增效液够不够，中途补充只会从下一批生效；“不增效”只用水运行普通批次，“等待增效”则会等到增效液凑够 100 mB 再开始。",
        ),
        (
            "Uses water and power to grow extra crops without consuming the sample or dirt.",
            "Place one plain sample (with no enchantments or custom data) and one dirt block in the two retained slots; neither one is consumed. Each cycle spends 250 mB of water to grow 1 extra copy. Supplying 100 mB of {mhera:fertilizer_slurry}, or Ecolera culture medium if installed, raises the output to 3 copies. Both boosters share the same tank, so drain it before switching fluids.",
            "Using {grape|grapes} as an example, one cycle takes 300 ticks (15 seconds) and costs 19,200 FE normally or 57,600 FE when boosted. In Auto mode, the machine checks whether enough booster is present when a batch begins, so refilling mid-cycle only affects the next batch. No boost runs on water alone, and Boosted waits until a full 100 mB dose is ready.",
        ),
    ),
    "soil_enricher": (
        (
            "消耗泥土和有机料，用电批量生产农夫乐事的沃土。",
            "放入 1 块泥土，再配 1 份腐肉或骨粉，机器每 1,800 刻（90 秒）会消耗它们产出 1 块沃土。如果开工时储罐里有 100 mB {mhera:fertilizer_slurry}或环保纪元的培养液，同一批就能产出 2 块沃土，而且不额外增加时间和耗电。",
            "育肥机不需要供水，但每次加工都会把泥土用掉。如果你想保留泥土来反复复制植物样本，应该改用{organic_chamber}。",
        ),
        (
            "Turns dirt and organic matter into Farmer's Delight rich soil using electricity.",
            "Load 1 dirt along with 1 rotten flesh or bone meal to produce 1 rich soil every 1,800 ticks (90 seconds). Having 100 mB of {mhera:fertilizer_slurry} or Ecolera culture medium available when the batch starts doubles the output to 2 rich soil with no extra time or power.",
            "This machine needs no water, and it consumes the dirt on each cycle. Use an {organic_chamber} instead if you want to duplicate plant samples while keeping the dirt.",
        ),
    ),
    "kitchen_base": (
        (
            "用来给正上方的一台电动厨具供电，并统一管理电池、升级和物品进出料。",
            "把{electric_pot}、{electric_board}或{electric_skillet}直接放在供电底座正上方，再把电网电缆接到供电底座的侧面或底面就能开工。实际配方和耗电量由上方厨具决定，拆掉底座后厨具会立刻暂停。",
            "电池槽和升级槽都集中在底座里。做自动化时，把漏斗或管道接在底座的底面或侧面，就能通过底座存取上方厨具里的物品。",
        ),
        (
            "Supplies power to one electric kitchen appliance placed on top and handles its battery, upgrades, and item transport.",
            "Place an {electric_pot}, {electric_board}, or {electric_skillet} directly on top of the base, then wire FE power to the sides or bottom of the base. The appliance on top determines the recipe and power draw, and removing the base pauses it immediately.",
            "Install batteries and upgrades inside the base. For automation, connect hoppers or item pipes to the base's bottom or sides to reach the slots of the appliance sitting above it.",
        ),
    ),
    "electric_pot": (
        (
            "接在供电底座上使用的自动厨锅，按农夫乐事原配方炖菜、自动盛碗并退回原料残留容器。",
            "把厨锅放在{kitchen_base}正上方。在右侧预设菜谱中点选菜品，按下方提示把食材放入左边 6 个缓存格，餐具放进餐具格。同种食材可以叠放。做番茄酱时，放入一叠 4 个番茄和 2 只碗就能连续做 2 份。",
            "默认从厨锅上方送入食材，从左侧送入餐具，从底座下方取出成品，从右侧取回余物。预设模式会等食材、餐具和输出空间都够了再开工。每批完成时统一消耗食材并装盘，烹饪时长沿用原配方。",
            "点“自由烹饪”可恢复按格配料，同种食材按配方份数分格放。缺少餐具时，煮好的菜先留在锅里，补上餐具就会盛出。切换菜谱前需结束当前批次并盛出余餐。",
        ),
        (
            "Runs Farmer's Delight cooking pot recipes automatically, serving finished dishes into containers and keeping leftover items.",
            "Place the pot on a {kitchen_base}. Select a dish on the right, then stock the six buffer slots and the separate container slot. You can stack identical ingredients. For example, one stack of 4 tomatoes and 2 bowls makes 2 servings of tomato sauce in consecutive batches.",
            "By default, feed ingredients from above and containers from the left. Collect meals below the base and remainders on the right. Presets wait for all ingredients, containers, and output space before drawing power. The pot uses the original cooking time and consumes supplies when it serves the batch.",
            "Choose Free cooking to place one ingredient per slot again. Finished food waits in the pot if you run out of containers. Finish the current batch and serve any remaining portions before changing recipes.",
        ),
    ),
    "electric_board": (
        (
            "按农夫乐事砧板配方自动切菜和拆解食材，工具附魔与概率副产物都会照常生效。",
            "放在{kitchen_base}正上方，再放入待切食材和配方对应的工具就能开始工作。机器只在完成切割时扣除工具耐久，工具上的时运等附魔以及概率掉落的副产物都会完整保留。用刀切{flax}可以得到 2 份{flax_fiber}，处理稻穗时记得给稻草留出输出槽位。",
        ),
        (
            "Automates Farmer's Delight cutting board recipes while keeping tool requirements, enchantments, and chance drops.",
            "Mount the board on a {kitchen_base} and load an ingredient along with the matching tool. Tool durability is spent only when a cut finishes, and enchantments such as Fortune plus chance-based drops work just as they do by hand. Cutting {flax} with a knife yields 2 {flax_fiber|flax fibers}, and cutting rice panicles needs extra output space for straw.",
        ),
    ),
    "electric_skillet": (
        (
            "一次煎烤一件食材，支持农夫乐事煎锅可用的全部营火配方。",
            "放在{kitchen_base}正上方就能供电运行。它比直接架营火快得多，比如把{corn}烤成{roasted_corn}，在营火上要等 600 刻（30 秒），用电煎锅只要 120 刻（6 秒）。只有烟熏炉才有的专属配方没法在这里加工。",
        ),
        (
            "Cooks one ingredient at a time using the campfire recipes supported by Farmer's Delight skillets.",
            "Place it on a {kitchen_base} to run. It cooks much faster than a campfire, turning {corn} into {roasted_corn} in 120 ticks (6 seconds) instead of 600 ticks (30 seconds). Recipes limited to smokers do not work in this skillet.",
        ),
    ),
    "can_shaper": (
        (
            "把锡质外壳或铁质外壳压制成可回收的空罐头。",
            "每次加工消耗 1 个锡质外壳或铁质外壳，耗时 80 刻（4 秒）产出 1 个{empty_can}。拿到空罐头后，把它和一件食材一起放进{mhera:solid_canner}就能装罐，比如放入金胡萝卜可以得到{can/minecraft/golden_carrot}。",
        ),
        (
            "Presses tin casings or iron casings into reusable empty cans.",
            "Each cycle consumes 1 tin or iron casing and takes 80 ticks (4 seconds) to press 1 {empty_can}. Load the empty can and a food item into a {mhera:solid_canner} to seal it, such as turning a golden carrot into {can/minecraft/golden_carrot}.",
        ),
    ),
    "juicer": (
        (
            "把水果、蔬菜等植物食材榨成果蔬汁，每批产出 250 mB。",
            "放入 2 串{grape}，就能榨出 250 mB {bottle/juice/cvera/grape|葡萄汁}，正好够装满一瓶。烤玉米、面包这类偏干的食材榨汁时还要额外加 125 mB 水。如果原料本身带着碗或木棍，机器会把它们退进余物格，记得留出空位。",
            "榨好的果汁可以送进{mhera:fluid_bottler}灌入玻璃瓶，或者通过{mhera:canner}直接装进{meal_flask}。",
        ),
        (
            "Presses fruit, vegetables, and other plant foods into 250 mB batches of juice.",
            "Pressing 2 {grape|grapes} produces 250 mB of {bottle/juice/cvera/grape|grape juice}, enough to fill one glass bottle. Dry foods such as roasted corn and bread also require 125 mB of water per batch. If an ingredient comes with a bowl or stick, leave room in the remainder slot for it.",
            "Route the juice to a {mhera:fluid_bottler} to fill glass bottles, or load it into a {meal_flask} using a {mhera:canner}.",
        ),
    ),
    "food_processor": (
        (
            "能在“制酱”和“干磨”两种模式间切换，分别用来打酱液和磨面粉。",
            "切到“制酱”模式后，可以放入植物食材、熟肉或熟鱼来打酱，不需要加水。比如 2 串葡萄能打出 250 mB {bottle/sauce/cvera/grape|葡萄酱}，再送进{mhera:chemical_reaction_pool}就能做{grape_roll_dough}。",
            "切到“干磨”模式后同样不用加水，每份小麦能磨出 1 份{wheat_flour}，每粒{sorghum}能磨出 1 份{sorghum_flour}。磨好的粉料从物品输出格取出，打好的酱料则从流体输出面抽取。",
        ),
        (
            "Switches between Purée mode for liquid sauces and Mill mode for dry flour.",
            "In Purée mode, load plant foods, cooked meat, or cooked fish with no water needed. For example, 2 grapes blend into 250 mB of {bottle/sauce/cvera/grape|grape purée}, which you can feed into a {mhera:chemical_reaction_pool} to make {grape_roll_dough}.",
            "In Mill mode, each wheat or {sorghum} grinds into 1 {wheat_flour} or {sorghum_flour} without water. Take flour from the item output slot and pipe purée out from the fluid port.",
        ),
    ),
    "porridge_cooker": (
        (
            "把 2 份同种谷物和 500 mB 水煮成一锅 500 mB 的粥，正好够盛两碗。",
            "放入 2 份{corn}、{sorghum}或农夫乐事的大米，再通入 500 mB 水，就能煮出 500 mB 粥。拿空碗右键出液面可以每次盛出 250 mB，也可以直接用管道把粥送去灌装{meal_flask}。",
            "如果装了森罗厨房，它的大米也能用来煮粥，但同一锅里的两份大米必须来自同一个模组，不能混放。",
        ),
        (
            "Cooks two matching grains and 500 mB of water into 500 mB of porridge, enough for two bowls.",
            "Add 2 {corn}, {sorghum}, or Farmer's Delight rice along with 500 mB of water to cook 500 mB of porridge. Right-click the fluid outlet with an empty bowl to scoop out 250 mB, or pipe the porridge out to fill a {meal_flask}.",
            "Rice from Kaleidoscope Cookery also works, as long as both portions in the batch come from the same mod.",
        ),
    ),
    "barrel": (
        (
            "不耗电的木质发酵桶，每批用 1,000 mB 水酿酒，酿到设定的目标品质后自动开阀出液。",
            "往酒桶里按配方精确放入原料和 1,000 mB 水就会自动密封发酵，比如 4 串{grape}配水能酿出 1,000 mB 红葡萄酒。每轮发酵耗时 6,000 刻（5 分钟），最多可以连续发酵三轮，品质依次升为标准、佳品和典藏，到达你设定的目标品质后酒桶会自动开阀。",
            "同一批酒只要取走了一部分，桶里剩下的酒就会锁定在当前品质，不会再继续升级。想一次多酿几批可以改用{iron_barrel}，而高粱和玉米酿出的酒醪不能直接饮用，需要送进{distiller}继续蒸馏。",
        ),
        (
            "A power-free wooden barrel that ferments one batch with 1,000 mB of water and opens automatically at the target grade.",
            "Load the exact ingredient amounts for a recipe along with 1,000 mB of water, such as 4 {grape|grapes} for 1,000 mB of red wine. Each fermentation round takes 6,000 ticks (5 minutes), progressing through Standard, Premium, and Reserve across three rounds. Once the batch reaches your chosen grade, the valve opens on its own.",
            "Drawing any liquid locks the grade of whatever stays in the barrel so it will not age further. Use an {iron_barrel} when you want to ferment multiple batches together, and send grain mash from sorghum or corn to a {distiller} to turn it into spirits.",
        ),
    ),
    "iron_barrel": (
        (
            "比普通酒桶更快、容量更大的铁皮酒桶，每轮只需 4,500 刻（3 分 45 秒），一次最多同时酿 4 批同种酒。",
            "使用前先在界面选好 1 到 4 批，再按对应倍数投入原料和水。比如一次酿 4 批红葡萄酒，就需要 16 串{grape}和 4,000 mB 水。多批酒会同步发酵，总耗时只取决于目标品质，不会因为批数增加而变慢。",
            "和{barrel}一样，只要开始取出酒液，桶里剩余酒液的品质就会立刻锁定；想换别的配方酿造前，也必须先把上一批完全排空。",
        ),
        (
            "Ferments one to four identical batches at once in 4,500 ticks (3 minutes 45 seconds) per round.",
            "Choose a batch count from 1 to 4 before loading, then supply that multiple of the ingredients and water. Four batches of red wine take 16 {grape|grapes} and 4,000 mB of water. Because all batches ferment together, only your target grade changes the total wait time.",
            "Just like a {barrel}, drawing any liquid locks the grade of the rest, and you need to drain the barrel completely before switching to another recipe.",
        ),
    ),
    "distiller": (
        (
            "把 1,000 mB 酒醪或红葡萄酒蒸馏成 500 mB 同品质的烈酒。",
            "高粱酒醪能蒸馏出高粱烧，玉米酒醪能蒸馏出玉米威士忌，红葡萄酒则能进一步蒸馏成葡萄白兰地。烈酒会直接继承原液的品质，所以想做{bottle/wine/brandy/reserve}，得先在{barrel}里把红葡萄酒陈化到典藏品质再送进来。",
            "每蒸馏一批产出 500 mB 烈酒，正好够灌装 2 瓶。如果想把酒提炼成燃料乙醇，可以把酿好或蒸馏好的酒送进{rectifier}。",
        ),
        (
            "Distills 1,000 mB of grain mash or red wine into 500 mB of spirits at the same grade.",
            "Sorghum mash distills into sorghum spirit, corn mash into corn whiskey, and red wine into brandy. Spirits inherit the grade of the input, so to make {bottle/wine/brandy/reserve}, age red wine to Reserve in a {barrel} before distilling it.",
            "Each batch yields 500 mB, enough for two bottles. To turn finished wine or spirits into fuel ethanol, feed them into a {rectifier}.",
        ),
    ),
    "rectifier": (
        (
            "从酿好的酒里提炼乙醇，每批处理 250 mB，产出量只看酒种不看品质。",
            "不同的酒能提炼出的乙醇量各不相同，比如每 250 mB 红葡萄酒能提炼 40 mB 乙醇，高粱烧则能提炼 100 mB。不论标准还是典藏，同种酒的乙醇产量都一样，提高品质只会延长喝下去的增益时间，所以打算做燃料的酒酿完第一轮就行。高粱和玉米酿出的酒醪不能直接精馏，要先经过{distiller}。",
            "攒够 1,000 mB 乙醇就能装满 1 个{ethanol_cell}或 1 只{ethanol_bucket}，拿去放进{mhera:semifluid_generator}发电。",
        ),
        (
            "Refines finished wine or spirits into ethanol in 250 mB batches, with yield set by the drink type.",
            "Ethanol yield depends on the drink. For example, red wine yields 40 mB per 250 mB, while sorghum spirit yields 100 mB. Standard and Reserve bottles of the same drink give the exact same amount of ethanol because aging only extends the drinking buff, so there is no need to age fuel batches past the first round. Grain mash cannot go straight in and has to pass through a {distiller} first.",
            "Collect 1,000 mB of ethanol to fill an {ethanol_cell} or an {ethanol_bucket} for a {mhera:semifluid_generator}.",
        ),
    ),
}
