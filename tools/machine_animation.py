"""Eight-frame instrument windows for the eleven full-block Cultivera machines.

The windows use local coordinates 0..9 by 0..7 within the existing front bezel. The static
panels, illuminated switches, family stripes, and cookware sheets live in generate_assets.py.
"""

from PIL import Image, ImageDraw

TIMING = {
    "organic_chamber": 5, "soil_enricher": 4, "kitchen_base": 3,
    "can_shaper": 3, "juicer": 3, "food_processor": 2, "porridge_cooker": 4,
    "barrel": 7, "iron_barrel": 5, "distiller": 4, "rectifier": 3,
}

INK, IRON, RIM, WHITE = "#202d3c", "#667d8d", "#b5ced6", "#eef7ea"
LEAF, LIME, MINT = "#488649", "#9cd853", "#d4f780"
RUST, COPPER, GOLD, LIGHT = "#91492d", "#df7b3c", "#ffbf44", "#fff29b"
WATER, ICE, TEAL = "#4aa4c6", "#adf4fa", "#38b6ae"
WINE, FRUIT, FOAM = "#80364e", "#cc5871", "#ffb493"


def window(path, t):
    image = Image.new("RGBA", (10, 8), INK)
    draw = ImageDraw.Draw(image)

    def dot(x, y, color):
        draw.point((x, y), color)

    def bar(x1, y1, x2, y2, color):
        draw.line((x1, y1, x2, y2), color)

    def fill(x1, y1, x2, y2, color):
        draw.rectangle((x1, y1, x2, y2), color)

    if path == "organic_chamber":
        # Two jets water the two leaves as they unfurl.
        bar(0, 0, 9, 0, IRON)
        for x, offset in ((1, 0), (8, 4)):
            bar(x-1, 0, x+1, 0, ICE)
            y = (t + offset) % 8
            if 0 < y <= 6:
                dot(x, y, WATER)
                dot(x, y-1, ICE)
        h = (4, 4, 3, 3, 2, 2, 2, 3)[t]
        bar(4, 6, 4, h, LEAF)
        for i in range(2):
            x, y = (3, h+1) if i else (5, h)
            d = -1 if i else 1
            bar(x, y, x+d, y, LIME)
            bar(x+d, y-1, x+2*d, y-1, LIME if t < 4 else MINT)
            dot(x+d, y, LEAF)
        bar(2, 6, 7, 6, COPPER)
        bar(0, 7, 9, 7, RUST)
        dot(4, 6, LIME)
        dot(5, 7, GOLD)
    elif path == "soil_enricher":
        # Two helical flights on a vertical mixer fold green matter into the soil.
        fill(0, 5, 9, 7, "#67422e")
        bar(3, 0, 6, 0, RIM)
        fill(4, 1, 5, 6, IRON)
        for y in (2, 5):
            shift = (0, 1, 2, 1, 0, -1, -2, -1)[t]
            bar(2, y, 7, y, IRON)
            bar(2, y + shift // 2, 7, y - shift // 2, RIM)
            dot(4 + shift, y, WHITE)
        for i in range(8):
            x = (3*i + t) % 10
            y = 7 - (i + t // 2) % 3
            dot(x, y, (GOLD, LIME, COPPER, LEAF)[i % 4])
        dot(1, (t + 2) % 6, LIME)
        dot(8, t % 6, MINT)
    elif path == "kitchen_base":
        for x in (0, 9):
            bar(x, 0, x, 7, RUST)
            for y in range(8):
                if (t + y) % 4 < 2:
                    dot(x, y, GOLD if (t + y) % 4 else LIGHT)
        for y, (a, b) in enumerate(((5, 6), (4, 5), (3, 5), (2, 7), (2, 7),
                                    (4, 6), (4, 5), (3, 4))):
            bar(a, y, b, y, (WHITE, LIGHT, GOLD, COPPER, COPPER, GOLD, GOLD, LIGHT)[(y+t) % 8])
    elif path == "can_shaper":
        # The blank enters flat, the die descends and a seamed can rises out of it.
        y = (1, 2, 3, 4, 4, 3, 2, 1)[t]
        fill(4, 0, 5, y, IRON)
        bar(4, 0, 4, y, RIM)
        bar(1, y, 8, y, RIM)
        bar(2, y+1, 7, y+1, GOLD if y == 4 else IRON)
        bar(0, 7, 9, 7, IRON)
        if t < 4:
            bar(1, 6, 8, 6, WHITE)
        else:
            fill(3, y+1, 6, 6, IRON)
            bar(3, y+1, 3, 6, RIM)
            bar(4, y+1, 4, 6, WHITE)
            for seam in (y+1, 6):
                bar(2, seam, 7, seam, RIM)
        if y == 4:
            for x in (0, 9):
                dot(x, t, LIGHT)
                dot(x, 6, COPPER)
    elif path == "juicer":
        y = (0, 0, 1, 2, 2, 2, 1, 0)[t]
        fill(4, 0, 5, y, IRON)
        bar(2, y, 7, y, RIM)
        fill(3, y+1, 6, 3, COPPER)
        bar(4, y+1, 5, y+1, GOLD)
        for x in (1, 8):
            bar(x, 1, x, 4, RIM)
        bar(1, 7, 8, 7, GOLD)
        dot(2 + t % 6, 7, LIGHT)
        bar(2, 4, 7, 4, IRON)
        bar(4, 4, 5, 4, GOLD)
        for x in (3, 6):
            bar(x, 5, x, 7, ICE)
        drop = (t-3) % 8
        if drop < 4:
            dot(4 + drop % 2, 4 + drop, LIGHT)
        if t >= 5:
            bar(4, 6, 5, 6, COPPER)
    elif path == "food_processor":
        # A four-bladed impeller seen through the round mixing chamber.
        draw.ellipse((0, 0, 9, 7), outline=TEAL)
        ring = ((4, 0), (7, 1), (9, 3), (8, 5), (5, 7), (2, 6), (0, 4), (1, 2))
        for i in range(4):
            x, y = ring[(i*2 + t) % 8]
            bar(4 + int(x >= 5), 3 + int(y >= 4), x, y, WHITE if i == 0 else RIM)
        for i, color in enumerate((COPPER, LIME, GOLD)):
            x, y = ring[(i*2 + 7 - t) % 8]
            dot(x, y, color)
        fill(4, 3, 5, 4, GOLD)
        dot(4, 3, LIGHT)
    elif path == "porridge_cooker":
        for i, x in enumerate((2, 5, 8)):
            for y in range(3):
                p = (t + y + i*3) % 8
                if p != 7:
                    dot(x - int(2 <= p < 5), y, RIM if p < 5 else WHITE)
        fill(1, 4, 8, 6, IRON)
        bar(0, 4, 9, 4, RIM)
        bar(2, 4, 7, 4, GOLD)
        for x in (2, 4, 7):
            if (x+t) % 5 < 2:
                dot(x, 3, LIGHT)
        bar(2, 6, 7, 6, RIM)
        bar(2, 7, 7, 7, COPPER)
        dot(2 + t % 6, 7, LIGHT)
    elif path in ("barrel", "iron_barrel"):
        # Airlock and a sight glass with alternating rising CO2 bubbles.
        iron = path == "iron_barrel"
        frame, shade = (WHITE, IRON) if iron else (GOLD, RUST)
        if iron:
            draw.ellipse((0, 0, 9, 7), fill=INK, outline=shade)
            draw.ellipse((1, 0, 8, 7), outline=frame)
        else:
            fill(1, 0, 8, 7, shade)
            fill(2, 1, 7, 6, INK)
            bar(2, 0, 7, 0, frame)
            bar(1, 1, 1, 6, COPPER)
            bar(2, 7, 7, 7, COPPER)
        fill(3, 3, 6, 6, WINE)
        bar(3, 3, 6, 3, FRUIT)
        for x, lag in ((3, 0), (5, 3), (6, 6)):
            y = 6 - (t + lag) % 8
            if 0 < y <= 6:
                dot(x, y, FOAM if y > 2 else WHITE)
        if iron:
            dot(1, 3, ICE)
            dot(8, 4, IRON)
        else:
            dot(4, 0, WHITE if t in (2, 6) else FOAM)
    elif path == "distiller":
        # Copper boiler at left, descending condensation and a receiving flask at right.
        fill(0, 4, 4, 6, RUST)
        bar(0, 4, 4, 4, COPPER)
        bar(1, 3, 3, 3, COPPER)
        bar(1, 5, 1, 6, GOLD)
        bar(1, 7, 3, 7, LIGHT if t % 3 else COPPER)
        bar(2, 2, 2, 0, COPPER)
        bar(2, 0, 8, 0, COPPER)
        bar(8, 0, 8, 2, RIM)
        dot(*((2, 2), (2, 1), (2, 0), (3, 0), (4, 0), (5, 0), (6, 0), (7, 0))[t], LIGHT)
        for x in (6, 9):
            bar(x, 5, x, 7, RIM)
        bar(7, 7, 8, 7, WATER)
        if t < 5:
            dot(8, 2+t, ICE)
        if t in (5, 6):
            bar(7, 6, 8, 6, ICE)
    elif path == "rectifier":
        # Rising vapour and returning condensate travel in opposite directions.
        for x, color, highlight, step in ((2, COPPER, LIGHT, 1), (7, TEAL, ICE, -1)):
            fill(x-1, 0, x+1, 7, color)
            for y in range(8):
                if (step*t + y) % 4 < 2:
                    dot(x, y, highlight)
            for y in (1, 4, 7):
                bar(x-2, y, x+2, y, IRON)
                dot(x-1, y, RIM)
        bar(3, 0, 6, 0, RIM)
        dot(2 + (t if t < 5 else 10 - t), 0, WHITE)
        dot(2 if t < 4 else 7, 7, LIGHT if t < 4 else WHITE)
    else:
        raise ValueError(f"No running display for {path}")
    return image


def strip(path, frame):
    """Build an animation strip from the generated appliance chassis and instrument panels."""
    strip = Image.new("RGBA", (16, 128))
    panels = [window(path, phase) for phase in range(8)]
    for phase, panel in enumerate(panels):
        strip.paste(frame, (0, phase*16))
        strip.paste(panel, (3, phase*16 + (4 if path.endswith("barrel") else 3)))
    if len({panel.tobytes() for panel in panels}) < 8:
        raise ValueError(f"Too few distinct motion frames for {path}")
    return strip
