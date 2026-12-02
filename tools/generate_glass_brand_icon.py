"""Generate only the in-app Glass vector and its light/dark preview (Pillow).

The shared @ geometry is read from the existing brand vector. Launcher and
widget resources are deliberately outside this generator's output paths.
"""
from copy import deepcopy
import math
from pathlib import Path
import xml.etree.ElementTree as ET

from PIL import Image, ImageDraw, ImageFont, ImageChops
from generate_launcher_icons import ANDROID, AAPT, SCALE, polygon

ROOT = Path(__file__).resolve().parents[1]
DRAWABLE = ROOT / "app/src/main/res/drawable"
OUTPUT = ROOT / "build/icon-preview"
OFFSETS = (0, .08, .24, .4, .54, .68, .8, .94, 1)


def gradient(kind, colors):
    attributes = {ANDROID + "type": kind}
    if kind == "sweep":
        attributes.update({ANDROID + "centerX": "54", ANDROID + "centerY": "54"})
        offsets = OFFSETS
    else:
        attributes.update({ANDROID + "startX": "35", ANDROID + "startY": "28",
                           ANDROID + "endX": "68", ANDROID + "endY": "79"})
        offsets = (0, .35, .58, .78, 1)
    node = ET.Element("gradient", attributes)
    for offset, color in zip(offsets, colors):
        ET.SubElement(node, "item", {ANDROID + "offset": str(offset), ANDROID + "color": color})
    return node


def make_vector():
    source = ET.parse(DRAWABLE / "bondmail_brand_foreground.xml").getroot()
    vector = ET.Element("vector", dict(source.attrib))
    group = ET.SubElement(vector, "group", dict(source.find("group").attrib))
    geometry = [path.get(ANDROID + "pathData") for path in source.iter("path")]

    def layer(width, brush, dx=0, dy=0):
        target = ET.SubElement(group, "group", {ANDROID + "translateX": str(dx),
                                               ANDROID + "translateY": str(dy)})
        for data in geometry:
            path = ET.SubElement(target, "path", {
                ANDROID + "fillColor": "@android:color/transparent",
                ANDROID + "strokeWidth": str(width), ANDROID + "strokeLineCap": "round",
                ANDROID + "strokeLineJoin": "round", ANDROID + "pathData": data,
            })
            if isinstance(brush, str):
                path.set(ANDROID + "strokeColor", brush)
            else:
                attr = ET.SubElement(path, AAPT + "attr", {"name": "android:strokeColor"})
                attr.append(deepcopy(brush))

    # The translucent lower rim provides depth without an opaque badge behind @.
    layer(6.5, "#24475678", dy=.65)
    layer(6.2, gradient("sweep", ("#E6C272", "#73BDA5", "#70BCA6", "#719EE0",
                                "#7C9FDF", "#D28D9B", "#E49C95", "#E8C77D", "#E6C272")))
    layer(5.15, gradient("sweep", ("#F4D994", "#A2DDC6", "#9AD9C6", "#9BBAF2",
                                 "#ABC3F3", "#EBB6C5", "#F5BCB5", "#F5DFA3", "#F4D994")),
          dx=-.18, dy=-.35)
    # Off-centre reflection leaves the saturated rim visible at the lower edge.
    layer(3.05, gradient("linear", ("#D9FFFFFF", "#77FFFFFF", "#12FFFFFF",
                                  "#4AFFFFFF", "#18FFFFFF")), dx=-.45, dy=-.9)
    layer(.65, gradient("linear", ("#F2FFFFFF", "#A6FFFFFF", "#00FFFFFF",
                                  "#15FFFFFF", "#00FFFFFF")), dx=-.6, dy=-2.15)
    return vector


def rgba(value):
    value = value.lstrip("#")
    if len(value) == 8:
        return tuple(int(value[i:i+2], 16) for i in (2, 4, 6, 0))
    return tuple(int(value[i:i+2], 16) for i in (0, 2, 4)) + (255,)


def render(vector):
    """Supersampled preview of this vector's translated strokes and gradients."""
    art = Image.new("RGBA", (56*SCALE, 56*SCALE))
    for group in vector.find("group"):
        dx = float(group.get(ANDROID + "translateX"))
        dy = float(group.get(ANDROID + "translateY"))
        for path in group:
            points = [(round(((x/SCALE + dx-54)*.9+28)*SCALE),
                       round(((y/SCALE + dy-54)*.9+28)*SCALE))
                      for x, y in polygon(path.get(ANDROID + "pathData"))]
            mask = Image.new("L", art.size)
            draw = ImageDraw.Draw(mask)
            width = round(float(path.get(ANDROID + "strokeWidth"))*.9*SCALE)
            draw.line(points, fill=255, width=width, joint="curve")
            if not path.get(ANDROID + "pathData").endswith("Z"):
                for x, y in (points[0], points[-1]):
                    r = width/2
                    draw.ellipse((x-r, y-r, x+r, y+r), fill=255)
            brush = path.find(f"{AAPT}attr/gradient")
            if brush is None:
                paint = Image.new("RGBA", art.size, rgba(path.get(ANDROID + "strokeColor")))
            else:
                stops = [(float(item.get(ANDROID + "offset")), rgba(item.get(ANDROID + "color")))
                         for item in brush]
                palette = []
                for i in range(2048):
                    t = i/2047
                    a, b = next((a, b) for a, b in zip(stops, stops[1:]) if a[0] <= t <= b[0])
                    f = (t-a[0])/(b[0]-a[0])
                    palette.append(tuple(round(v+(w-v)*f) for v, w in zip(a[1], b[1])))
                paint = Image.new("RGBA", art.size)
                pixels = paint.load()
                x0, y0, x1, y1 = mask.getbbox()
                for y in range(y0, y1):
                    for x in range(x0, x1):
                        ux = (x/SCALE-28)/.9+54-dx
                        uy = (y/SCALE-28)/.9+54-dy
                        if brush.get(ANDROID + "type") == "sweep":
                            t = math.atan2(uy-54, ux-54) % math.tau / math.tau
                        else:
                            t = max(0, min(1, ((ux-35)*33+(uy-28)*51)/(33**2+51**2)))
                        pixels[x, y] = palette[round(t*2047)]
            paint.putalpha(ImageChops.multiply(mask, paint.getchannel("A")))
            art.alpha_composite(paint)
    return art


def main():
    ET.register_namespace("android", ANDROID[1:-1])
    ET.register_namespace("aapt", AAPT[1:-1])
    vector = make_vector()
    ET.indent(vector, space="    ")
    ET.ElementTree(vector).write(DRAWABLE / "bondmail_brand_glass.xml", encoding="utf-8", xml_declaration=True)
    art = render(vector)
    OUTPUT.mkdir(parents=True, exist_ok=True)
    art.resize((512, 512), Image.Resampling.LANCZOS).save(OUTPUT / "bondmail-glass-transparent.png")
    preview = Image.new("RGB", (960, 500), "#EEF1F7")
    draw = ImageDraw.Draw(preview)
    draw.rectangle((480, 0, 960, 500), fill="#1B2030")
    font = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 19)
    small = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 16)
    for left, ink in ((0, "#536078"), (480, "#BDC7DA")):
        draw.text((left+38, 26), "GLASS  /  SOFT FOUR COLORS", fill=ink, font=font)
        tile = art.resize((270, 270), Image.Resampling.LANCZOS)
        preview.paste(tile, (left+105, 90), tile)
        for x, size in ((100, 56), (215, 40), (320, 28)):
            tile = art.resize((size, size), Image.Resampling.LANCZOS)
            preview.paste(tile, (left+x, 400+(56-size)//2), tile)
            draw.text((left+x, 466), f"{size}px", fill=ink, font=small)
    preview.save(OUTPUT / "bondmail-glass-preview.png")
    print(OUTPUT / "bondmail-glass-preview.png")


if __name__ == "__main__":
    main()
