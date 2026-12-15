"""Original 16-pixel cookware and docking hardware. All cuboids face north."""

from PIL import Image

# The last two rows of each side sheet are solid swatches for the smaller mechanical parts.
PALETTE = dict(zip(
    "KDLMSBWHcortaYgv",
    ("#1c202a", "#2c323e", "#424a58", "#637180", "#94a5b1", "#c9d5dd",
     "#f2f7f8", "#525862", "#65341f", "#9b502c", "#ce723a", "#f0ad5c",
     "#ff8129", "#ffdf73", "#9afb95", "#418274"),
))
PALETTE.update({"u": "#b67a43", "w": "#e3ad63", "x": "#86542e", "z": "#f2cf87",
                "j": "#8a341a", "f": "#d74b19", "p": "#628630", "q": "#aacf45"})

# Control base, gearcase vents and indicator lamps. UV addressing uses the same sheet for
# both machine states so small fittings keep their material when the actuator moves.
HARDWARE = [
    "DSBBBBBBBBBBBBSD",
    "MLKMSKLKLKKDDKLM",
    "DLLLLLLLLLLLLLLD",
    "LSSSBSSSSSSBSSSL",
    "MSDKDKDKDKDKDSBM",
    "DLMMMMMMMMMMMMLD",
    *["".join(PALETTE)[:16]] * 2,
]
IRON = [
    "DLLLLLLLLLLLLLDK", "LMSMHHHHHHHHMLDK", "LMHHHHLHHHHHMLDK", "LMHHHHHHHLHHHLDK",
    "LMHHHHHHHHHLLLDK", "LHHHLHHHLHHLLLDK", "DLHHHHHHHHHLLDDK", "KDDLLLLLLLLLDDKK",
]
WOOD = [
    "wzzwwwwzwzzwwwww", "uwuwwwuuwuuwwuuw", "xuuuuxuuuuxuuuux", "cxxxxxxxxxxxxxxc",
    "wuuwuwuwuuwwuuuw", "uwwuwwuuwuwuuuuw", "xuuuxuuuuxuuuxux", "cxxcxxxxcxxxxxxc",
]
GRAIN = [
    "xxxxxxxxxxxxxxxx", "xzzwwzwwwzzwwzzx", "xzwwwwuwwwuwwwux", "xwuxxxxxxxxxxwux",
    "xwuxwwwwuwuuxwux", "xwuxwuuwwwuuxwux", "xzuxwwuwuwuwxzux", "xwuxuuwwwwwuxwux",
    "xwuxwwwwwuuwxwux", "xzuxwwuuwwwuxwux", "xwuxuwuwwwuuxzux", "xwuxzzwwzzwwxwux",
    "xwuxxxxxxxxxxwux", "xwwwwuwwwwwuwzux", "xuuuuuuuuuuuuuux", "xxxxxxxxxxxxxxxx",
]
STEW = [
    "jjjjjjjjjjjjjjjj", "jjjjjjjjjjjjjjjj", "jjjffffffffffjjj", "jjffoaaaaaaoffjj",
    "jjfortaYYaqpofjj", "jjfaraqpaappaafj", "jjfoaaapaaaaorfj", "jjfarrraYartarfj",
    "jjfoYYaaaaaaorfj", "jjfoataapqqaarfj", "jjforraappaaofjj", "jjffoaaaaaaoffjj",
    "jjjffffffffffjjj", "jjjjjjjjjjjjjjjj", "jjjjjjjjjjjjjjjj", "jjjjjjjjjjjjjjjj",
]
PAN = [
    "KKKKKKKKKKKKKKKK", "KDDDDDDDDDDDDDDK", "KDKKKKKKKKKKKKDK", "KDKDLDLLLLDDDKDK",
    "KDKLLDDDDDDLDKDK", "KDKLDDDDDDDDDKDK", "KDKDDDLDDDDDDKDK", "KDKDDDDDDDLDDKDK",
    "KDKLDDDDDDDDDKDK", "KDKLDDDDLDDDDKDK", "KDKDDDDDDDDDDKDK", "KDKDDDDDDDDDDKDK",
    "KDKDDDDDDDDDDKDK", "KDKKKKKKKKKKKKDK", "KDDDDDDDDDDDDDDK", "KKKKKKKKKKKKKKKK",
]
DOCK = {
    "electric_pot": [
        "......DDDD......", "......SBBM......", "......MSML......", ".......SS.......",
        "...MSSSSSSSSM...", "..LKKKKKKKKKKL..", "orLMMMMMMMMMMLro", "coDSMLLLLLLHLDoc",
        "..DSMLLLLLLHLD..", "..DMMHHHHHHLLD..", "..KDLLLLLLLLDK..", "...DaaaaaaarD...",
    ],
    "electric_board": [
        "................", "....DSMMMMMLD...", "...SMMDDDDMMS...", "...MLoaaaarLM...",
        "...MLSSSSSBML...", "...MLBWWWWBML...", "...ML......ML...", "..uwzzwwzzwwuu..",
        ".uwuuwwuwwuwKwu.", ".uwwuwwwwuwwwuu.", ".xxuuuuuuuuuuxx.", "................",
    ],
    "electric_skillet": [
        "................", "...LMSL.........", "...MSoBMMM......", "...ML...LS......",
        "...DL...LS......", "........SM......", "..LMMMMMMMML....", ".MDKKKKKKKKDM...",
        ".LMMMMMMMMMMLor.", ".DLLLHHHLLLDDcrr", "..DDLLLLLLDD..co", "...DaaaaaarD....",
    ],
}


def sheets(name, sprite, pixels):
    def emit(suffix, rows):
        assert len(rows) % 16 == 0 and all(len(row) == 16 and set(row) <= PALETTE.keys() | {"."} for row in rows)
        img = Image.new("RGBA", (16, len(rows)))
        pixels(img, rows, PALETTE)
        sprite("block/" + name + suffix, img)

    board = name == "electric_board"
    emit("", ["." * 16] * 2 + DOCK[name] + HARDWARE[:2])
    emit("_side", (WOOD if board else IRON) + HARDWARE)
    emit("_top", GRAIN if board else PAN)
    frames = []
    for phase in range(8):
        base = GRAIN if board else PAN if name == "electric_skillet" else STEW
        frame = [list(row) for row in base]
        if board:
            # A moving amber indicator follows the actuator, clear of the cutting surface.
            frame[0] = list("KDDDDDDDDDDDDDDK")
            light = (2, 5, 8, 11, 12, 9, 6, 3)[phase]
            frame[0][light:light+2] = "Yt"
        else:
            # Stagger bubbles in the broth and glints of hot oil in the pan.
            for n, (x, y) in enumerate(((4, 6), (8, 9), (11, 5), (6, 10), (10, 8))):
                t = (phase + n * 3) % 8
                if t < 4:
                    frame[y][x] = ("tYYa" if base is STEW else "orYa")[t]
                if t == 2:
                    frame[y-1][x+1] = "Y" if base is STEW else "t"
        frames.extend("".join(row) for row in frame)
    emit("_active", frames)


class Appliance:
    def __init__(self, name, active):
        self.name = name
        self.active = active
        self.parts = []

    @staticmethod
    def face(material):
        if isinstance(material, tuple):
            return {"texture": "#" + material[0], "uv": list(material[1:])}
        u = list(PALETTE)[:16].index(material)
        return {"texture": "#side", "uv": [u, 14, u + 1, 15]}

    def box(self, a, b, body, top=None, front=None, end=None):
        assert all(-16 <= i < j <= 32 for i, j in zip(a, b)), (a, b)
        faces = dict.fromkeys(("up", "down", "north", "south", "east", "west"), self.face(body))
        if top:
            faces["up"] = self.face(top)
        if front:
            faces["north"] = self.face(front)
        if end:
            faces["east"] = faces["west"] = self.face(end)
        self.parts.append({"from": a, "to": b, "faces": faces})

    def base(self):
        b = self.box
        b((1.5, 0, 1.5), (14.5, 0.5, 14.5), "K")
        b((1, 0.5, 1), (15, 2.5, 15), ("side", 0, 11, 16, 14), "M", ("side", 0, 8, 16, 11))
        b((1, 2.5, 1), (15, 3, 15), "L", "S")
        b((2, 1, 0.9), (4, 2, 1), "g" if self.active else "v")
        for x in (11, 12.5):
            b((x, 1, 0.9), (x+1, 2, 1), "Y" if self.active else "r")
        if self.name != "electric_board":
            for x in (1.5, 13.5):
                for z in (1.5, 13.5):
                    b((x, 3, z), (x+1, 3.15, z+1), "M", "L")

    def pot(self):
        b = self.box
        b((2.5, 3, 2.5), (13.5, 4, 13), "a" if self.active else "D", "L")
        b((2, 4, 2), (14, 8, 13), ("side", 0, 1, 16, 8), ("top", 2, 2, 14, 13))
        # Recessed well with a bright rolled lip and two copper-wrapped lifting handles.
        for x, z, w, d in ((2, 2, 12, 1), (2, 12, 12, 1), (2, 3, 1, 9), (13, 3, 1, 9)):
            b((x, 8, z), (x+w, 10, z+d), ("side", 0, 1, 16, 4))
            b((x, 10, z), (x+w, 11, z+d), "D", "M")
        for x in (0, 14):
            b((x, 8, 5), (x+2, 9, 10), "c", "r")
            b((x+.25, 9, 5.5), (x+1.75, 9.5, 9.5), "o", "t")
        # A rear column suspends the motor and paddle above the open pot.
        b((6.5, 3, 13), (9.5, 14, 15.5), "L", "S", end="M")
        b((7, 5, 15.5), (9, 12, 16), "o", "t")
        b((6.5, 13, 7), (9.5, 15, 13), "M", "B")
        b((6, 12, 5), (10, 15, 9), ("side", 1, 11, 9, 14), "S")
        b((6.5, 15, 5.5), (9.5, 15.5, 8.5), "o", "t")
        # KitchenMotion draws the moving tools on active appliances only.
        b((7.5, 10 if self.active else 8, 6.5), (8.5, 12, 7.5), "B", "W")
        if self.active:
            b((3, 8, 3), (13, 9, 12), ("top", 0, 0, 1, 1), ("top", 3, 3, 13, 12))
        else:
            b((7, 8, 6), (11, 9, 8), "o", "t")

    def board(self):
        b = self.box
        # Four planks leave a real handle slot at the near end of the board.
        b((6, 3, 2), (10, 3.1, 3), "K")
        for x, z, u, v in ((1, 1, 15, 2), (1, 2, 6, 3), (10, 2, 15, 3), (1, 3, 15, 12)):
            b((x, 3, z), (u, 4.5, v), ("side", x, 0, u, 4), ("top", x, z, u, v))
        for x in (1, 13):
            b((x, 3, 12), (x+2, 10, 15), "M", "B", "S")
            b((x+.5, 4, 11.75), (x+1.5, 9, 12), "D")
        b((3, 8, 12.5), (13, 9.5, 14.5), "D", "S", "B")
        b((3, 6, 13), (13, 7, 14), "o", "t")
        if self.active:
            b((3, 6, 12.9), (13, 7, 13), "L", front=("top", 1, 0, 15, 1))
        b((6, 7, 12), (10, 11, 15), ("side", 0, 11, 8, 14), "S")
        b((7, 9, 6), (9, 10.5, 12), "L", "B")
        b((6.5, 8.5, 5), (9.5, 11, 8), "o", "t", "r")
        if self.active:
            return
        y = 6
        b((7.5, y+2, 6), (8.5, 8.5, 7), "S")
        b((4.5, y+1.5, 5.75), (11.5, y+2.25, 7.25), "L", "S")
        b((4.5, y+.5, 6), (11.5, y+1.5, 7), "M", "S", "B")
        b((4.5, y, 6), (11.5, y+.5, 7), "W")

    def skillet(self):
        b = self.box
        b((2.5, 3, 4.5), (13.5, 4, 14.5), "a" if self.active else "D", "L")
        b((2, 4, 5), (14, 5, 15), "D", ("top", 1, 1, 15, 15))
        for x, z, w, d in ((2, 5, 12, 1), (2, 14, 12, 1), (2, 6, 1, 8), (13, 6, 1, 8)):
            b((x, 5, z), (x+w, 7, z+d), ("side", 0, 4, 16, 8), "M")
        # Turn the handle across the front corner to keep a useful grip inside the block.
        start = len(self.parts)
        b((7, 5.5, 3), (9, 6.8, 5.5), "M", "B")
        b((7, 5.75, -1), (9, 7.25, 3), "c", "r", "o")
        b((7.5, 7.25, -.5), (8.5, 7.35, .5), "c")
        for part in self.parts[start:]:
            part["rotation"] = {"angle": 45, "axis": "y", "origin": [8, 6, 5.5]}
        # Side-mounted turner with an articulated copper joint.
        b((.5, 3, 10), (2, 10, 14), ("side", 0, 11, 8, 14), "B", "S")
        b((.5, 10, 10), (3, 11, 14), "o", "t")
        b((2, 9, 11), (8.5, 10, 13), "L", "S")
        b((6.5, 8.5, 10), (9, 11, 13), "L", "B", "r")
        if self.active:
            return
        z = 10
        b((7, 6, z), (8, 8.5, 11), "M", "S")
        b((6, 5.5, z-2), (9, 6, z+1), "S", "B")

    def model(self):
        self.base()
        BUILDERS[self.name](self)
        path = "cvera:block/" + self.name
        return {
            "parent": "minecraft:block/block",
            "textures": {"particle": path + "_side", "side": path + "_side",
                         "top": path + ("_active" if self.active else "_top")},
            "elements": self.parts,
            "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 1, 0], "scale": [.66]*3}},
        }


BUILDERS = {"electric_pot": Appliance.pot, "electric_board": Appliance.board,
            "electric_skillet": Appliance.skillet}
