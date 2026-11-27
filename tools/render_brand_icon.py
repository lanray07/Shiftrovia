"""Render the original native-vector mark as store-sized PNGs. No third-party art."""
from pathlib import Path
from PIL import Image, ImageDraw
root = Path(__file__).resolve().parents[1]
output = root / "deliverables/brand-assets/icons"
output.mkdir(parents=True, exist_ok=True)
for variant, sizes in (("premium", (512,1024)), ("amazon", (114,512))):
 for size in sizes:
     scale = size * 3 / 108
     image = Image.new("RGBA", (size*3, size*3))
     draw = ImageDraw.Draw(image)
     def box(values): return tuple(round(v*scale) for v in values)
     def line(points, colour, width): draw.line([tuple(round(v*scale) for v in p) for p in points], fill=colour, width=round(width*scale), joint="curve")
     draw.rounded_rectangle(box((0,0,108,108)), radius=round(24*scale) if variant=="premium" else 0, fill="#172B42")
     draw.rounded_rectangle(box((27,29,81,80)), radius=round(5*scale), outline="#FAF8F3", width=round(5*scale))
     line(((27,42),(81,42)), "#FAF8F3", 5)
     for x in (40,67): line(((x,23),(x,35)), "#FAF8F3", 5)
     line(((35,63),(42,56),(47,60)), "#D9B77D", 4)
     draw.ellipse(box((42,44,88,90)), fill="#172B42")
     draw.ellipse(box((46,48,84,86)), fill="#83D7C3")
     line(((65,55),(65,67),(73,72)), "#172B42", 4.5)
     image.resize((size,size), Image.Resampling.LANCZOS).save(output / f"shiftrovia-{variant}-{size}.png")
