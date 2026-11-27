"""Render the original native-vector mark as store-sized PNGs. No third-party art."""
from pathlib import Path
from PIL import Image, ImageDraw
root = Path(__file__).resolve().parents[1]
output = root / "deliverables/brand-assets/icons"
output.mkdir(parents=True, exist_ok=True)
for size in (512, 1024):
    scale = size * 3 / 108
    image = Image.new("RGBA", (size*3, size*3))
    draw = ImageDraw.Draw(image)
    def box(values): return tuple(round(v*scale) for v in values)
    def line(points, colour, width): draw.line([tuple(round(v*scale) for v in p) for p in points], fill=colour, width=round(width*scale), joint="curve")
    draw.rounded_rectangle(box((0,0,108,108)), radius=round(24*scale), fill="#172B42")
    draw.rectangle(box((29,29,79,79)), outline="#FAF8F3", width=round(5*scale))
    line(((29,41),(79,41)), "#FAF8F3", 5)
    for x in (41,67): line(((x,23),(x,35)), "#FAF8F3", 5)
    draw.ellipse(box((43,48,81,86)), fill="#259B85")
    line(((62,55),(62,68),(70,73)), "white", 4)
    image.resize((size,size), Image.Resampling.LANCZOS).save(output / f"shiftrovia-icon-{size}.png")
