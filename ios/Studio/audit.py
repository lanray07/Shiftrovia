"""Audit a rendered bilingual or multilingual gallery against the exact simulator revision."""
import argparse
import csv
import hashlib
import json
from pathlib import Path
from PIL import Image, ImageChops, ImageStat

folder = Path(__file__).resolve().parent
order = "home calendar earnings overtime payslips comparison upcoming voice".split()


def translations(name):
    rows = {}
    for line in (folder / name).read_text(encoding="utf8").splitlines():
        language, *copy = line.split("|")
        assert language not in rows and len(copy) == 8 and all(copy)
        rows[language] = copy
    return rows


def read(path, digest, dims):
    assert hashlib.sha256(path.read_bytes()).hexdigest() == digest, path
    with Image.open(path) as image:
        assert image.format == "PNG" and image.size == dims, path
        if "A" in image.getbands():
            assert image.getchannel("A").getextrema() == (255,255), path
        return image.convert("RGB")


def audit(root, revision, locales):
    titles, captions = translations("headlines.txt"), translations("captions.txt")
    records = []
    for device, dims in [("iPhone",(1320,2868)), ("iPad",(2064,2752))]:
        for code in locales:
            raw = root/"Screens"/device/code
            rendered = root/"Compositions"/device/code
            key = code if code in titles else code.split("-")[0]
            sources = json.loads((raw/"manifest.json").read_text(encoding="utf8"))
            frames = json.loads((rendered/"draft.json").read_text(encoding="utf8"))
            assert len(sources) == len(frames) == len({s["sha256"] for s in sources}) == 8
            assert {s["name"] for s in frames} == {name+".png" for name in order}
            for item in sorted(frames,key=lambda s:s["output"]):
                i = order.index(Path(item["name"]).stem)
                assert item["output"] == f"{i+1:02d}-"+item["name"]
                assert item["revision"] == revision and item["model"].startswith(device)
                assert item["locale"] == code and item["headingVH"] > 2.4
                assert (item["heading"],item["caption"]) == (titles[key][i],captions[key][i])
                assert any(all(item[k] == s[k] for k in s) for s in sources)
                screen = read(raw/item["name"],item["sha256"],dims)
                frame = read(rendered/item["output"],item["outputHash"],dims)
                # The HTML centres the entire 65% scale capture at y=32%.
                # Ignore rounded corners and compare the visible body at reduced resolution.
                w,h = dims
                crop = frame.crop((round(.175*w),round(.32*h),round(.825*w),round(.97*h)))
                size = (192,320)
                def body(image):
                    return image.resize(size,Image.Resampling.BOX).crop((6,12,186,308))
                actual = body(screen)
                delta = ImageStat.Stat(ImageChops.difference(actual,body(crop))).mean
                assert max(delta) < 4 and max(ImageStat.Stat(actual).stddev) > 5, (device,code,item["output"],delta)
                records.append([device,code,item["output"],w,h,revision,item["sha256"],item["outputHash"],
                                round(max(delta),3),round(item["headingVH"],2),"Pass","Pending native review"])
    with (root/"ScreenshotChecks.csv").open("w",newline="",encoding="utf8") as stream:
        writer = csv.writer(stream)
        writer.writerow(["Device","Locale","File","Width","Height","Commit","Capture hash","Output hash",
                         "Image difference","Heading vh","Technical checks","Language approval"])
        writer.writerows(records)
    print(len(records),"matched frames, maximum mean channel difference",max(r[8] for r in records))


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("gallery",type=Path)
    parser.add_argument("revision")
    options = parser.parse_args()
    listing = folder.parent/"Reports/ListingDrafts.json"
    if not listing.exists():
        listing = folder/"ListingDrafts.json"
    codes = [r["interfaceLocale"] for r in json.loads(listing.read_text(encoding="utf8"))]
    assert len(codes) == len(set(codes)) == 22
    audit(options.gallery, options.revision, codes)
