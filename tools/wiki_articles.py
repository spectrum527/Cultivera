"""Editorial copy for Wikiera. A braced item path becomes a checked link to its article."""

# Each pair contains a search summary and one or more paragraphs on the entry page.
ARTICLES = {
    "field": (
        (
            "从野株取种，沿着葡萄的种植、榨汁和酿造路线认识农厨纪元。",
            "在森林寻找野葡萄，或找学徒农民购买{grape_seeds}。旁边立一段木栅栏，让藤蔓继续生长。成熟后右击采摘，留下根部等待下一茬。",
            "第一串{grape}可以留给{organic_chamber}作样本。用两串榨一瓶{bottle/juice/cvera/grape}，或攒四串酿一批{bottle/wine/red_wine/young}。",
            "在河边和沼泽寻找{hops_rhizome}，草甸和向日葵平原有{flax_seeds}。平原适合寻找{corn_kernels}，热带草原有可直接播种的{sorghum}。",
        ),
        (
            "Start with wild plants, then follow grapes from the field to the press or cellar.",
            "Find wild grapes in a forest or buy {grape_seeds} from an apprentice farmer. Put a wooden fence beside the vine. Pick it when ripe and leave the roots for the next harvest.",
            "Save one {grape} as a sample in the {organic_chamber}. Press two for a bottle of {bottle/juice/cvera/grape}, or ferment four for a batch of {bottle/wine/red_wine/young}.",
            "Look for a {hops_rhizome} near rivers and swamps, {flax_seeds} in meadows and sunflower plains, {corn_kernels} on plains and {sorghum} in savannas.",
        ),
    ),
    "grape_seeds": (
        (
            "从野葡萄取种，也能把一串葡萄拆成一粒种子。",
            "将一串{grape}放进合成栏，得到一粒葡萄籽。播种后在相邻格立木栅栏，或在正上方架绳。没有支撑时，藤蔓长到第 3 期就会停下。",
            "想留藤就右击采果。想迁移植株时挖掉根部，收回种子。",
        ),
        (
            "Find wild vines or turn a grape into a seed in the crafting grid.",
            "Craft one {grape} into a seed. Plant it on farmland with a wooden fence beside it or a rope directly above. An unsupported vine stops at stage 3.",
            "Use the ripe vine to pick its fruit. Break the root to recover the seed when moving the vine.",
        ),
    ),
    "grape": (
        (
            "一株成熟葡萄可反复采摘，每次收获 2 至 3 串。",
            "用{grape_seeds}种植。右击成熟藤蔓后，植株回到第 4 期。每串可直接食用，恢复 2 点饱食度和 1.2 点饱和度。",
            "两串可榨成{bottle/juice/cvera/grape}或打成{bottle/sauce/cvera/grape}。果酱用于制作{grape_roll_dough}。四串加 1,000 mB 水可酿{bottle/wine/red_wine/young}。",
        ),
        (
            "A ripe vine yields two or three grapes per picking.",
            "Grow a vine from {grape_seeds}. Picking it returns it to stage 4. Eating one grape restores 2 hunger and 1.2 saturation.",
            "Use two grapes for {bottle/juice/cvera/grape} or {bottle/sauce/cvera/grape}. The purée goes into {grape_roll_dough}. Four grapes and 1,000 mB of water make a batch of {bottle/wine/red_wine/young}.",
        ),
    ),
    "hops_rhizome": (
        (
            "在河流和沼泽附近采集野生啤酒花，取得根茎。",
            "也可以向学徒农民购买根茎。种在耕地上，旁边放木栅栏或上方架绳。第 3 期起必须有支撑，骨粉也不能跳过这一步。",
            "右击成熟藤蔓可以反复采收{hops}。挖掉根部才能收回根茎。",
        ),
        (
            "Collect wild hops near rivers and swamps to obtain a rhizome.",
            "Apprentice farmers also sell rhizomes. Plant one on farmland beside a wooden fence or beneath a rope. From stage 3 even bone meal requires that support.",
            "Pick the mature vine for repeated harvests of {hops}. Break the root to recover the rhizome.",
        ),
    ),
    "hops": (
        (
            "啤酒花给麦香啤酒提供香味，每批只需一份。",
            "用{hops_rhizome}种植。每次从成熟藤蔓上采得 1 至 3 份，采后回到第 4 期。",
            "在{barrel}中放入 1 份啤酒花、3 份小麦和 1,000 mB 水。第一轮完成即可取出{bottle/wine/wheat_beer/young}所需的酒液。",
        ),
        (
            "One portion of hops flavours a whole batch of wheat beer.",
            "Plant a {hops_rhizome}. Pick one to three portions from a ripe vine. It returns to stage 4 after picking.",
            "Seal one portion with three wheat and 1,000 mB of water in a {barrel}. The first round yields the beer for {bottle/wine/wheat_beer/young}.",
        ),
    ),
    "flax_seeds": (
        (
            "在草甸和向日葵平原寻找野生亚麻，也可向学徒农民购买。",
            "种在耕地或沃土耕地上。亚麻无需搭架，成熟后收割可得 2 至 3 份{flax}和 1 至 2 粒种子。留一粒复种。",
        ),
        (
            "Look for wild flax in meadows or sunflower plains, or buy seeds from an apprentice farmer.",
            "Plant on farmland or rich soil farmland. Flax needs no support. Harvest a mature plant for two or three {flax} stalks and one or two seeds. Save a seed for replanting.",
        ),
    ),
    "flax": (
        (
            "亚麻茎可手剥，也可以用刀切出双份纤维。",
            "播种{flax_seeds}并收割成熟植株。合成栏里每份茎可剥出 1 份{flax_fiber}。使用农夫乐事的砧板或配刀的{electric_board}，每份可得 2 份纤维。",
        ),
        (
            "Strip the stalk by hand or cut it with a knife for twice as much fibre.",
            "Grow and harvest {flax_seeds}. One stalk makes one {flax_fiber} in a crafting grid. Cut it with a knife on a Farmer’s Delight cutting board or an {electric_board} to obtain two.",
        ),
    ),
    "flax_fiber": (
        (
            "两份纤维可搓一根线，三份可编一条亚麻带。",
            "把{flax}放进合成栏手剥，或用刀切割。做线时两份纤维可以随意摆放，编{linen_strap}时将三份横排。",
        ),
        (
            "Two fibres make a string. Three in a row make a strap.",
            "Strip {flax} by hand or cut it with a knife. Place two fibres anywhere in the crafting grid for string, or three horizontally for a {linen_strap}.",
        ),
    ),
    "linen_strap": (
        (
            "将三份亚麻纤维横排，编成一条餐瓶用的背带。",
            "用三份{flax_fiber}合成。制作{meal_flask}时把背带放在顶行中央，正下方是排空的{mhera:fluid_cell}。",
        ),
        (
            "A woven strap for carrying a meal flask.",
            "Arrange three {flax_fiber} in a horizontal row. For a {meal_flask}, put the strap in the top centre above an empty {mhera:fluid_cell}.",
        ),
    ),
    "corn_kernels": (
        (
            "一根玉米拆成两粒种子，播种时要给茎秆留出上层空间。",
            "在平原或向日葵平原采集野玉米，也可向学徒农民购买。种在耕地上，第 4 期起占两格高。上方有障碍时会停在第 3 期。",
            "成熟后收获 1 至 2 根{corn}和 1 至 2 粒种子。",
        ),
        (
            "Split one ear into two kernels and leave room above each planting.",
            "Find wild corn in plains or sunflower plains, or trade with an apprentice farmer. From stage 4 corn takes two blocks of height. A blocked plant stops at stage 3.",
            "A mature plant yields one or two ears of {corn} and one or two kernels.",
        ),
    ),
    "corn": (
        (
            "鲜玉米可食用、烤制、煮粥，也能发酵成蒸馏用酒醪。",
            "用{corn_kernels}种植，成熟后收割。直接食用恢复 2 点饱食度和 1.2 点饱和度。在营火上烤成{roasted_corn}可恢复更多。",
            "两根可煮成两碗{bowl/corn_porridge}。四根可酿成{bottle/wine/corn_whiskey/young}所需的酒醪。还可用一根制备两份{corn_beef_patty_mix}。",
        ),
        (
            "Eat corn fresh, roast it, cook porridge or ferment it into mash.",
            "Grow ears from {corn_kernels}. A fresh ear restores 2 hunger and 1.2 saturation. Cooking it on a campfire makes more filling {roasted_corn}.",
            "Two ears make two servings of {bowl/corn_porridge}. Four supply the mash for {bottle/wine/corn_whiskey/young}. One ear goes into a batch of two {corn_beef_patty_mix}.",
        ),
    ),
    "sorghum": (
        (
            "高粱本身就是种子。每株成熟后收获 3 至 5 粒。",
            "在热带草原采集野高粱，或向学徒农民购买。种在耕地上，正上方要留空一格。收获后留一粒复种。",
            "在{food_processor}里干磨成{sorghum_flour}，或用两粒煮两碗{bowl/sorghum_porridge}。四粒高粱可发酵为{bottle/wine/sorghum_spirit/young}所需的酒醪。",
        ),
        (
            "Sow the grain itself. Each mature stalk yields three to five grains.",
            "Gather wild sorghum in a savanna or trade with an apprentice farmer. Plant on farmland with one clear block above. Save one grain for replanting.",
            "Mill the grain into {sorghum_flour} in the {food_processor}. Two grains make two servings of {bowl/sorghum_porridge}. Four can be fermented into mash for {bottle/wine/sorghum_spirit/young}.",
        ),
    ),
    "empty_can": (
        (
            "每个空罐封装一件食材，吃完还能再次使用。",
            "在{can_shaper}中压制锡质或铁质外壳。把空罐和食材放进{mhera:solid_canner}，或在{mhera:canner}中选择固体装罐。",
            "例如，一根金胡萝卜得到一份{can/minecraft/golden_carrot}。改用机电纪元的空锡罐时走另一条配方，需要 6 个空锡罐，产出 6 个满锡罐。",
        ),
        (
            "Seal one ingredient in a reusable can and recover the shell after eating.",
            "Form a tin or iron casing in the {can_shaper}. Load the can and food into a {mhera:solid_canner}, or select solid canning in the {mhera:canner}.",
            "One golden carrot yields one {can/minecraft/golden_carrot}. Machinera tin cans use a separate recipe that fills six tin cans from one golden carrot.",
        ),
    ),
    "meal_flask": (
        (
            "容量 8,000 mB，单次补足饱食度和饱和度，液量不足时不消耗。",
            "装配时用空的{mhera:fluid_cell}。在{mhera:canner}的灌装模式中注入一种果汁、酱或粥。换口味前先排空，酒液不能装入餐瓶。",
            "饱食度低于 20 时长按使用。按两项缺口中需要的较大液量扣除，向上取整到 1 mB。例如饱食度 14、饱和度 5 时，苹果汁需要 1,563 mB。饱食度已满时不会单独补充饱和度。",
            "安装 Curios 后放入功能头饰槽。潜行使用切换自动进食，外观槽不生效。原料的特殊效果仍会触发。",
        ),
        (
            "Holds 8,000 mB of one food. It only draws liquid when it can fill both hunger and saturation.",
            "Craft with an empty {mhera:fluid_cell}. In filling mode, use a {mhera:canner} to add juice, purée or porridge. Empty the flask before switching foods. It cannot hold alcohol.",
            "Hold use below 20 hunger. The larger of the two deficits determines the dose, rounded up to a whole mB. At 14 hunger and 5 saturation, apple juice costs 1,563 mB. Full hunger prevents a saturation-only dose.",
            "With Curios, equip it in a functional head slot. Sneak and use to toggle automatic feeding. Cosmetic slots have no effect. Food effects still apply.",
        ),
    ),
    "ethanol_cell": (
        (
            "一个单元装 1,000 mB 乙醇，完全消耗可发出 24,000 EU。",
            "让{rectifier}处理成酒，将乙醇装入{mhera:fluid_cell}。例如，每 250 mB 标准红葡萄酒可提取 40 mB 乙醇，装满一单元需要 25 份。",
            "把单元放入{mhera:semifluid_generator}，烧完返还空单元。24,000 EU 为毛发电量，计算净收益时还要扣除种植、蒸馏和精馏的耗电。",
        ),
        (
            "One full cell holds 1,000 mB of ethanol and generates 24,000 EU before processing costs.",
            "Feed finished wine into a {rectifier}, then fill a {mhera:fluid_cell}. Each 250 mB of Standard Red Wine yields 40 mB of ethanol, so a full cell takes 25 portions.",
            "The {mhera:semifluid_generator} returns the empty cell after burning the fuel. Subtract any cultivation, distillation and rectification costs to find the net energy yield.",
        ),
    ),
    "ethanol_bucket": (
        (
            "一桶装 1,000 mB 乙醇。",
            "等{rectifier}的输出槽积攒至少 1,000 mB 乙醇，手持空铁桶右键机器。一个{ethanol_cell}也能装下同样多的乙醇。",
            "手持乙醇桶右键{mhera:semifluid_generator}，注入乙醇后收回空铁桶。一桶乙醇可发出 24,000 EU。",
        ),
        (
            "Holds 1,000 mB of ethanol.",
            "Use an empty bucket on a {rectifier} once its output tank contains at least 1,000 mB of ethanol. An {ethanol_cell} holds the same amount.",
            "Use the filled bucket on a {mhera:semifluid_generator} to transfer the fuel and recover the empty bucket. One bucket of ethanol generates 24,000 EU.",
        ),
    ),
}

ARTICLES.update(
    {
        "wheat_flour": (
            (
                "小麦干磨的产物，与水混合可以做成面团。",
                "把{food_processor}调到干磨模式。每份小麦磨出 1 份面粉，无需加水。",
                "装有农夫乐事时，在{mhera:chemical_reaction_pool}里加入 2 份面粉和 250 mB 水，得到 2 份面团。可继续做{grape_roll_dough}或{corn_beef_patty_mix}。",
            ),
            (
                "Mill wheat without water, then hydrate the flour to make dough.",
                "Set the {food_processor} to milling mode. Each wheat yields one flour.",
                "With Farmer’s Delight, combine two flour and 250 mB of water in the {mhera:chemical_reaction_pool} for two wheat dough. Use the dough for {grape_roll_dough} or {corn_beef_patty_mix}.",
            ),
        ),
        "sorghum_flour": (
            (
                "一粒高粱干磨成一份粉，是制作高粱饼的第一步。",
                "将{sorghum}放入干磨模式的{food_processor}。攒够 2 份粉后，送进{mhera:chemical_reaction_pool}，加 250 mB 水制成 2 份{sorghum_dough}。",
            ),
            (
                "Mill one grain of sorghum into one portion of flour for flatbread.",
                "Use milling mode on the {food_processor} with {sorghum}. Mix two flour and 250 mB of water in the {mhera:chemical_reaction_pool} for two portions of {sorghum_dough}.",
            ),
        ),
        "sorghum_dough": (
            (
                "两份高粱粉和 250 mB 水可调出两份面团。",
                "在{mhera:chemical_reaction_pool}里给{sorghum_flour}加水。将一份面团放在营火上烘烤，得到一块{sorghum_flatbread}。",
            ),
            (
                "Mix two portions of sorghum flour and 250 mB of water for two portions of dough.",
                "Hydrate {sorghum_flour} in the {mhera:chemical_reaction_pool}. Bake each portion over a campfire for one {sorghum_flatbread}.",
            ),
        ),
        "tomato_noodle_mix": (
            (
                "用番茄汁、洋葱和生意面配成一份待煮的面料包。",
                "需要农夫乐事。在{mhera:chemical_reaction_pool}里放入 1 份生意面、1 个洋葱和 250 mB 农夫乐事番茄榨出的汁。这里用的是鲜汁，不能用番茄酱代替。",
                "将料包放进厨锅或{electric_pot}，另备 1 只碗盛出{tomato_noodles}。",
            ),
            (
                "Combine tomato juice, onion and raw pasta for one portion of noodles ready to cook.",
                "With Farmer’s Delight, add one raw pasta, one onion and 250 mB of juice pressed from its tomatoes to the {mhera:chemical_reaction_pool}. Use juice rather than tomato sauce.",
                "Cook the mix in a cooking pot or {electric_pot} and provide one bowl for {tomato_noodles}.",
            ),
        ),
        "corn_beef_patty_mix": (
            (
                "一根玉米、一份小麦面团和 250 mB 牛肉酱可以拌出两份馅。",
                "用{food_processor}把牛排打成{bottle/sauce/minecraft/cooked_beef}中的酱料。把酱液、{corn}和农夫乐事面团送入{mhera:chemical_reaction_pool}。每份馅可在营火上烤成一块{corn_beef_patty}。",
            ),
            (
                "One ear of corn, one wheat dough and 250 mB of beef purée make two patties ready to cook.",
                "Process cooked beef into {bottle/sauce/minecraft/cooked_beef} in the {food_processor}. Feed the liquid, {corn} and Farmer’s Delight wheat dough into the {mhera:chemical_reaction_pool}. Cook each portion on a campfire for a {corn_beef_patty}.",
            ),
        ),
        "grape_roll_dough": (
            (
                "把葡萄酱揉进面团，一次可做两个生坯。",
                "用{food_processor}把两串葡萄打成果酱。向{mhera:chemical_reaction_pool}输入 250 mB {bottle/sauce/cvera/grape}中的酱液和 2 份农夫乐事面团。每个生坯在营火上烤成一个{grape_roll}。",
            ),
            (
                "Fold grape purée into wheat dough to prepare two rolls at a time.",
                "Process two grapes into {bottle/sauce/cvera/grape} in a {food_processor}. Combine 250 mB of purée and two Farmer’s Delight wheat dough in a {mhera:chemical_reaction_pool}. Bake each portion over a campfire for a {grape_roll}.",
            ),
        ),
        "roasted_corn": (
            (
                "用营火烤熟玉米，恢复 5 点饱食度和 6 点饱和度。",
                "每根{corn}烤 600 刻。装有农夫乐事时，也可在{electric_skillet}上煎熟。烤好的玉米可做成{can/cvera/roasted_corn}。若要榨汁，每份还需 125 mB 水。",
            ),
            (
                "Campfire-roasted corn restores 5 hunger and 6 saturation.",
                "Roast one ear of {corn} for 600 ticks. With Farmer’s Delight, an {electric_skillet} also works. Use the cooked ear for {can/cvera/roasted_corn}, or add 125 mB of water to press it for juice.",
            ),
        ),
        "sorghum_flatbread": (
            (
                "一份高粱面团烤成一块饼，恢复 5 点饱食度和 5 点饱和度。",
                "把{sorghum_dough}放上营火，600 刻后即可取走。还可制成{can/cvera/sorghum_flatbread}，或在{food_processor}中打成{bottle/sauce/cvera/sorghum_flatbread}所用的酱。",
            ),
            (
                "One baked flatbread restores 5 hunger and 5 saturation.",
                "Bake {sorghum_dough} over a campfire for 600 ticks. Use the bread for {can/cvera/sorghum_flatbread}, or make {bottle/sauce/cvera/sorghum_flatbread} in the {food_processor}.",
            ),
        ),
        "tomato_noodles": (
            (
                "一碗番茄汤面恢复 8 点饱食度和 6 点饱和度，吃完返还碗。",
                "在农夫乐事厨锅或{electric_pot}中煮 1 份{tomato_noodle_mix}，烹饪时间为 200 刻。若锅中有面却取不出来，检查餐具格是否有空碗。",
            ),
            (
                "A serving restores 8 hunger and 6 saturation. Eating returns the bowl.",
                "Cook one {tomato_noodle_mix} for 200 ticks in a Farmer’s Delight cooking pot or an {electric_pot}. If the noodles stay in the pot, supply an empty bowl in the serving slot.",
            ),
        ),
        "corn_beef_patty": (
            (
                "每块恢复 6 点饱食度和 7 点饱和度。",
                "把{corn_beef_patty_mix}放在营火上加热 600 刻，或用{electric_skillet}加工。每份馅烤出一块肉饼，一批馅可烤两块。",
            ),
            (
                "Each cooked patty restores 6 hunger and 7 saturation.",
                "Cook {corn_beef_patty_mix} over a campfire for 600 ticks or use an {electric_skillet}. Each portion makes one patty, so one batch of mix makes two.",
            ),
        ),
        "grape_roll": (
            (
                "一个葡萄面包卷恢复 5 点饱食度和 4 点饱和度。",
                "把{grape_roll_dough}在营火上烤 600 刻，或交给{electric_skillet}。一批生坯能烤出两个面包卷，共用两串葡萄制成的 250 mB 果酱。",
            ),
            (
                "A grape roll restores 5 hunger and 4 saturation.",
                "Bake {grape_roll_dough} over a campfire for 600 ticks or use an {electric_skillet}. One batch makes two rolls from the 250 mB of purée supplied by two grapes.",
            ),
        ),
    }
)

MACHINES = {
    "organic_chamber": (
        (
            "保留样本和泥土，用水和电培育更多作物。",
            "在两个保留格各放一份普通样本和泥土。每轮用水 250 mB，另加 100 mB {mhera:fertilizer_slurry}可将净产量从 1 份提高到 3 份。装有环保纪元时也可用培养液。两种增效液共用一个槽，换液前先排空。",
            "以{grape}为例，300 刻内普通批次耗 4,800 EU，增效批次耗 14,400 EU。自动模式在开工时决定用量，中途补液只影响下一批。等待增效模式会等到液量充足。",
        ),
        (
            "Grow extra crops with water and EU while keeping the sample and dirt.",
            "Place one plain sample and one dirt in their dedicated slots. Each cycle uses 250 mB of water for one copy. Add 100 mB of {mhera:fertilizer_slurry} for three. Ecolera culture medium also works. Empty the booster tank before changing fluids.",
            "A {grape} takes 300 ticks and costs 4,800 EU for one copy or 14,400 EU for three. Automatic mode locks the dose at the start. A later top-up helps the next batch. The wait mode pauses until a full dose is available.",
        ),
    ),
    "soil_enricher": (
        (
            "用泥土和有机料生产农夫乐事的沃土。",
            "放入 1 块泥土和 1 份腐肉或骨粉，每 1,800 刻产出 1 块沃土。开工时另有 100 mB {mhera:fertilizer_slurry}或环保纪元的培养液，可产出 2 块。",
            "这里会消耗泥土，无需供水。想保留泥土复制样本时，请使用{organic_chamber}。",
        ),
        (
            "Convert dirt and organic matter into Farmer’s Delight rich soil.",
            "One dirt and one rotten flesh or bone meal yield one rich soil every 1,800 ticks. A 100 mB dose of {mhera:fertilizer_slurry} or Ecolera culture medium doubles the yield.",
            "The machine consumes the dirt and needs no water. Use the {organic_chamber} to grow copies while keeping the dirt.",
        ),
    ),
    "kitchen_base": (
        (
            "为正上方的一台厨具供电，并集中管理电池、升级和自动进出料。",
            "在底座上放一台{electric_pot}、{electric_board}或{electric_skillet}。底座接入电网，厨具决定用电量和配方。移走底座后，厨具暂停工作。",
            "将电池和升级装进底座。在下方接入物流，通过底座访问上方厨具的物品槽。",
        ),
        (
            "Power one kitchen appliance directly above and manage its battery, upgrades and automation.",
            "Fit an {electric_pot}, {electric_board} or {electric_skillet} on top. Connect the base to the EU grid. The appliance determines the recipe and draw. Removing the base pauses processing.",
            "Install the battery and upgrades in the base. Connect item transport underneath to reach the appliance slots.",
        ),
    ),
    "electric_pot": (
        (
            "自动执行农夫乐事厨锅配方，按份分装并保留余物。",
            "放在{kitchen_base}上方。六个原料格按配方分别放料，烹饪时间沿用原配方。例如两个番茄要分开放，再放入一只碗盛番茄酱。",
            "缺餐具时成品留在锅内，补齐后自动分装。用{tomato_noodle_mix}做{tomato_noodles}时记得备碗。",
        ),
        (
            "Cook Farmer’s Delight recipes and portion the result into the required serving containers.",
            "Place on a {kitchen_base}. Distribute ingredients among six slots. The pot uses the original recipe time. For tomato sauce, place a tomato in each of two slots and supply a bowl.",
            "Cooked food waits inside until the right container arrives. Stock bowls when turning {tomato_noodle_mix} into {tomato_noodles}.",
        ),
    ),
    "electric_board": (
        (
            "按农夫乐事切割配方处理食材，保留工具要求、概率副产物与附魔。",
            "装在{kitchen_base}上方，放入一份材料和相应工具。完成切割时才扣耐久。刀切{flax}可得两份{flax_fiber}，处理稻穗时要为稻草留出位置。",
        ),
        (
            "Run Farmer’s Delight cutting recipes with their tools, enchantments and chance drops.",
            "Mount it on a {kitchen_base}. Supply the ingredient and matching tool. Durability is spent when the cut finishes. A knife yields two {flax_fiber} from one {flax}. Leave space for straw when cutting rice panicles.",
        ),
    ),
    "electric_skillet": (
        (
            "逐件处理农夫乐事煎锅接受的营火配方。",
            "放在{kitchen_base}上方。以{corn}为例，营火上需 600 刻，电煎锅只需 120 刻即可得到{roasted_corn}。只有烟熏配方的食材无法在此加工。",
        ),
        (
            "Cook one ingredient at a time using the campfire recipes accepted by Farmer’s Delight skillets.",
            "Place on a {kitchen_base}. Turning {corn} into {roasted_corn} takes 120 ticks here instead of 600 over a campfire. Smoking-only recipes cannot run in this skillet.",
        ),
    ),
    "can_shaper": (
        (
            "把锡质或铁质外壳压成可回收的空罐头。",
            "每次消耗 1 个外壳，80 刻后产出 1 个{empty_can}。将空罐与一件食材送入{mhera:solid_canner}封装。若使用金胡萝卜，可制成{can/minecraft/golden_carrot}。",
        ),
        (
            "Press a tin or iron casing into a reusable empty can.",
            "One casing makes one {empty_can} in 80 ticks. Feed the shell and one ingredient into the {mhera:solid_canner}. A golden carrot makes one {can/minecraft/golden_carrot}.",
        ),
    ),
    "juicer": (
        (
            "将果蔬榨成汁，每份原料组合产 250 mB。",
            "两串{grape}可榨出一瓶{bottle/juice/cvera/grape}所需的汁液。烤玉米、面包等较干原料还要补水 125 mB。原料带碗或木棍时，请为余物留出空位。",
            "把汁液送到{mhera:fluid_bottler}装进玻璃瓶，或装入{meal_flask}。",
        ),
        (
            "Press plant ingredients into 250 mB portions of juice.",
            "Press two grapes to fill one bottle of {bottle/juice/cvera/grape}. Dry ingredients such as roasted corn and bread also need 125 mB of water. Leave space for any returned bowl or stick.",
            "Route the juice to a {mhera:fluid_bottler} for glass bottles or fill a {meal_flask}.",
        ),
    ),
    "food_processor": (
        (
            "在打酱与干磨之间切换，分别输出酱液和粉料。",
            "打酱时放入植物食材、熟肉或熟鱼。例如用两串{grape}打出 250 mB 葡萄酱，再送入{mhera:chemical_reaction_pool}制作{grape_roll_dough}。",
            "干磨无需加水。每份小麦或{sorghum}产出 1 份{wheat_flour}或{sorghum_flour}。粉料从物品槽取出，酱料从出液面抽取。",
        ),
        (
            "Switch between purée and milling modes for liquid or solid output.",
            "Purée plants, cooked meat or fish. Two grapes yield 250 mB of {bottle/sauce/cvera/grape} for making {grape_roll_dough} in the {mhera:chemical_reaction_pool}.",
            "Mill one wheat or one {sorghum} without water to get one {wheat_flour} or {sorghum_flour}. Collect flour from the output slot and purée from the fluid outlet.",
        ),
    ),
    "porridge_cooker": (
        (
            "用两份同种谷物和 500 mB 水煮出两碗粥。",
            "选用{corn}、{sorghum}或农夫乐事的大米。每锅出粥 500 mB。用碗右击出液面，每次盛出 250 mB，也能用管道送进{meal_flask}。",
            "装有森罗厨房时也能用该模组的大米，两份大米须来自同一种原料。",
        ),
        (
            "Cook two matching grains with 500 mB of water to make two bowls of porridge.",
            "Use {corn}, {sorghum} or rice from Farmer’s Delight. Each batch yields 500 mB. Use a bowl on the outlet to draw 250 mB, or pipe the porridge to a {meal_flask}.",
            "Kaleidoscope Cookery rice also works. Use rice from a single source for both portions.",
        ),
    ),
    "barrel": (
        (
            "一批酒用水 1,000 mB，按目标品质自动开阀。",
            "按配方放入精确数量的原料。例如 4 串{grape}加水可酿 1,000 mB 红葡萄酒。每轮 6,000 刻，第一轮为标准，第二轮为佳品，第三轮为典藏。",
            "从同一批酒中取出一部分后，余酒品质固定。需要同时酿多批时改用{iron_barrel}。酒醪要送进{distiller}。",
        ),
        (
            "Ferment one batch with 1,000 mB of water. The outlet opens at the selected grade.",
            "Match the ingredient quantities exactly. Combine 4 × {grape} with water for 1,000 mB of red wine. Each round takes 6,000 ticks. One, two and three rounds give Standard, Premium and Reserve.",
            "Drawing any liquid fixes the grade of the rest. Use an {iron_barrel} for larger batches and a {distiller} to finish mash.",
        ),
    ),
    "iron_barrel": (
        (
            "每轮 4,500 刻，一次可酿 1 至 4 批同种酒液。",
            "先选批数，再按倍数供料。四批红葡萄酒需要 16 串{grape}和 4,000 mB 水。四批同时发酵，时间只由目标品质决定。",
            "与{barrel}一样，取液会锁定余酒的品质。先排空上一批再换料。",
        ),
        (
            "Ferment one to four identical batches together in 4,500 ticks per round.",
            "Select the batch count before loading. Four batches of red wine require 16 × {grape} and 4,000 mB of water. The batches ferment together, so only the chosen grade changes the time.",
            "As with a {barrel}, drawing liquid locks the grade. Empty the previous batch before changing ingredients.",
        ),
    ),
    "distiller": (
        (
            "把 1,000 mB 酒醪或红葡萄酒蒸馏为 500 mB 同品质烈酒。",
            "高粱酒醪制高粱烧，玉米酒醪制玉米威士忌，红葡萄酒制白兰地。若想得到{bottle/wine/brandy/reserve}，应先在{barrel}中将红葡萄酒酿到典藏。",
            "每批成品够装两瓶。要提取乙醇，请将成酒送入{rectifier}。",
        ),
        (
            "Turn 1,000 mB of mash or red wine into 500 mB of spirits of the same grade.",
            "Sorghum mash gives sorghum spirit, corn mash gives whiskey and red wine gives brandy. To make {bottle/wine/brandy/reserve}, age red wine for three rounds in a {barrel} first.",
            "Each batch fills two bottles. Feed finished spirits to a {rectifier} to recover ethanol.",
        ),
    ),
    "rectifier": (
        (
            "每次精馏 250 mB 成酒，乙醇产量取决于酒种。",
            "标准和典藏红葡萄酒每份都产 40 mB 乙醇，高粱烧每份产 100 mB。提高品质只会延长饮用增益。酒醪要先经{distiller}处理。",
            "每 1,000 mB 乙醇可装满一个{ethanol_cell}或一只{ethanol_bucket}，供{mhera:semifluid_generator}使用。",
        ),
        (
            "Extract ethanol from 250 mB of finished wine or spirits at a time.",
            "Standard and Reserve Red Wine both yield 40 mB per portion. Sorghum spirit yields 100 mB. Aging only extends the drinking effect. Process mash in a {distiller} first.",
            "Collect 1,000 mB to fill an {ethanol_cell} or an {ethanol_bucket} for the {mhera:semifluid_generator}.",
        ),
    ),
}
