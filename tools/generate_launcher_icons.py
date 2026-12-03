"""Render launcher PNGs from the color VectorDrawable (requires Pillow).

Run from any directory: python tools/generate_launcher_icons.py
The themed vector shares the color vector's geometry. Original artwork and
notification assets are not modified.
"""

from pathlib import Path
import math
import re
import xml.etree.ElementTree as ET

from PIL import Image, ImageDraw, ImageFont, ImageColor

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app/src/main/res"
ANDROID = "{http://schemas.android.com/apk/res/android}"
AAPT = "{http://schemas.android.com/aapt}"
VECTOR = RES / "drawable/bondmail_launcher_color.xml"
SCALE = 16


def polygon(path):
    """Flatten the vector's absolute M/L/C/Z paths at export resolution."""
    tokens = iter(re.findall(r"[MLCZ]|-?\d+(?:\.\d+)?", path))
    points = []
    for command in tokens:
        if command in ("M", "L"):
            points.append((float(next(tokens)), float(next(tokens))))
        elif command == "C":
            start = points[-1]
            controls = [(float(next(tokens)), float(next(tokens))) for _ in range(3)]
            for step in range(1, 65):
                t = step / 64
                points.append(tuple(
                    (1-t)**3 * start[axis]
                    + 3*(1-t)**2*t * controls[0][axis]
                    + 3*(1-t)*t*t * controls[1][axis]
                    + t**3 * controls[2][axis]
                    for axis in (0, 1)
                ))
        elif command != "Z":
            raise ValueError(f"Unsupported path command: {command}")
    return [(round(x*SCALE), round(y*SCALE)) for x, y in points]


def render_art():
    art = Image.new("RGBA", (108*SCALE, 108*SCALE))
    group = ET.parse(VECTOR).getroot().find("group")
    pivot_x = float(group.get(ANDROID + "pivotX", "0")) * SCALE
    pivot_y = float(group.get(ANDROID + "pivotY", "0")) * SCALE
    scale_x = float(group.get(ANDROID + "scaleX", "1"))
    scale_y = float(group.get(ANDROID + "scaleY", "1"))
    for path in group.findall("path"):
        points = [(round((x-pivot_x)*scale_x+pivot_x), round((y-pivot_y)*scale_y+pivot_y))
                  for x, y in polygon(path.attrib[ANDROID + "pathData"])]
        mask = Image.new("L", art.size)
        draw = ImageDraw.Draw(mask)
        stroke_width = float(path.get(ANDROID + "strokeWidth", "0"))
        if stroke_width:
            width = round(stroke_width * SCALE * scale_x)
            draw.line(points, fill=255, width=width, joint="curve")
            # Android uses round caps on open paths and round joins on the bowl.
            radius = width / 2
            endpoints = [] if path.get(ANDROID + "pathData").rstrip().endswith("Z") else (points[0], points[-1])
            for x, y in endpoints:
                draw.ellipse((x-radius, y-radius, x+radius, y+radius), fill=255)
        else:
            draw.polygon(points, fill=255)
        gradient = path.find(f"{AAPT}attr/gradient")
        if gradient is not None:
            layer = sweep_gradient(gradient, art.size, mask.getbbox())
        else:
            color = path.get(ANDROID + ("strokeColor" if stroke_width else "fillColor"))
            layer = Image.new("RGBA", art.size, color)
        layer.putalpha(mask)
        art.alpha_composite(layer)
    return art


def sweep_gradient(gradient, size, bounds):
    """Match VectorDrawable's clockwise sweep, starting on the positive X axis."""
    center_x = float(gradient.get(ANDROID + "centerX")) * SCALE
    center_y = float(gradient.get(ANDROID + "centerY")) * SCALE
    stops = [(float(item.get(ANDROID + "offset")), ImageColor.getrgb(item.get(ANDROID + "color")))
             for item in gradient.findall("item")]
    # A small angular LUT keeps supersampled exports quick without extra dependencies.
    palette = []
    for i in range(4096):
        t = i / 4095
        left, right = next((a, b) for a, b in zip(stops, stops[1:]) if a[0] <= t <= b[0])
        fraction = (t-left[0]) / (right[0]-left[0])
        palette.append(tuple(round(a+(b-a)*fraction) for a, b in zip(left[1], right[1])) + (255,))
    layer = Image.new("RGBA", size)
    pixels = layer.load()
    x0, y0, x1, y1 = bounds
    for y in range(y0, y1):
        for x in range(x0, x1):
            angle = math.atan2(y+0.5-center_y, x+0.5-center_x) % math.tau
            pixels[x, y] = palette[round(angle / math.tau * 4095)]
    return layer


def icon(art, size, shape="square", background="white"):
    # Adaptive launchers expose the central 72/108 of the full foreground layer.
    inset = 18*SCALE
    visible = art.crop((inset, inset, 90*SCALE, 90*SCALE))
    canvas = Image.new("RGBA", visible.size, background)
    canvas.alpha_composite(visible)
    if shape != "square":
        mask = Image.new("L", canvas.size)
        draw = ImageDraw.Draw(mask)
        bounds = (0, 0, canvas.width-1, canvas.height-1)
        if shape == "circle":
            draw.ellipse(bounds, fill=255)
        else:
            draw.rounded_rectangle(bounds, radius=canvas.width*0.23, fill=255)
        canvas.putalpha(mask)
    return canvas.resize((size, size), Image.Resampling.LANCZOS)


def main():
    ET.register_namespace("android", ANDROID[1:-1])
    ET.register_namespace("aapt", AAPT[1:-1])
    mono = ET.parse(VECTOR)
    for path in mono.getroot().iter("path"):
        for child in list(path):
            path.remove(child)
        path.set(ANDROID + ("strokeColor" if path.get(ANDROID + "strokeWidth") else "fillColor"), "#FFFFFFFF")
    ET.indent(mono, space="    ")
    mono.write(RES / "drawable/bondmail_launcher_monochrome.xml",
               encoding="utf-8", xml_declaration=True)
    # Compact foreground used by in-app branding; shares the launcher paths.
    brand = ET.parse(VECTOR)
    for attribute in ("width", "height"):
        brand.getroot().set(ANDROID + attribute, "56dp")
    for attribute in ("viewportWidth", "viewportHeight"):
        brand.getroot().set(ANDROID + attribute, "56")
    brand.getroot().find("group").set(ANDROID + "translateX", "-26")
    brand.getroot().find("group").set(ANDROID + "translateY", "-26")
    # Only in-app branding reverses yellow/blue; launcher artwork stays unchanged.
    brand_colors = {"#4285F4": "#FBBC04", "#FBBC04": "#4285F4"}
    for item in brand.getroot().iter("item"):
        color = item.get(ANDROID + "color")
        if color in brand_colors:
            item.set(ANDROID + "color", brand_colors[color])
    ET.indent(brand, space="    ")
    brand.write(RES / "drawable/bondmail_brand_foreground.xml", encoding="utf-8", xml_declaration=True)
    art = render_art()
    icon(art, 512).save(RES / "drawable-nodpi/bondmail_icon_color.png")
    for density, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                          ("xxhdpi", 144), ("xxxhdpi", 192)):
        target = RES / f"mipmap-{density}"
        icon(art, size, "rounded").save(target / "ic_launcher_bondmail.png")
        icon(art, size, "circle").save(target / "ic_launcher_bondmail_round.png")

    preview = Image.new("RGB", (860, 360), "#EDF0F5")
    for x, shape in ((40, "circle"), (330, "rounded")):
        tile = icon(art, 250, shape)
        preview.paste(tile, (x, 55), tile)
    for y, size in ((65, 96), (185, 48)):
        tile = icon(art, size, "circle")
        preview.paste(tile, (690 + (96-size)//2, y), tile)
    output = ROOT / "build/icon-preview"
    output.mkdir(parents=True, exist_ok=True)
    preview.save(output / "bondmail-color.png")
    # Sample dynamic colors illustrate the identical silhouettes in themed mode.
    themed = Image.new("RGBA", art.size, "#244E43")
    themed.putalpha(art.getchannel("A"))
    comparison = Image.new("RGB", (860, 660), "#EDF0F5")
    comparison.paste(preview, (0, 0))
    for x, shape in ((40, "circle"), (330, "rounded")):
        tile = icon(themed, 250, shape, "#C6EBDD")
        comparison.paste(tile, (x, 365), tile)
    for y, size in ((375, 96), (495, 48)):
        tile = icon(themed, size, "circle", "#C6EBDD")
        comparison.paste(tile, (690 + (96-size)//2, y), tile)
    font = ImageFont.load_default(size=18)
    draw = ImageDraw.Draw(comparison)
    draw.text((40, 16), "COLOR", font=font, fill="#556070")
    draw.text((40, 326), "M3 THEMED / SAMPLE PALETTE", font=font, fill="#556070")
    comparison.save(output / "bondmail-unified.png")
    print(f"Generated color assets and preview: {output}")


if __name__ == "__main__":
    main()
