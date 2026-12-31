"""Makes src/main/resources/drophud/items.tsv from the wiki data in the minebounds-drops repository.

Usage: python3 scripts/items.py <folder of minebounds-drops>
"""
import json
import pathlib
import sys

source = pathlib.Path(sys.argv[1]) / "src/main/resources/mineboundsdrops"
data = json.loads((source / "drops.json").read_text(encoding="utf-8"))
tooltips = json.loads((source / "tooltips.json").read_text(encoding="utf-8"))
best = {}  # By item: N of the best "1 in N" of any mob.

for mob in data["mobs"]:
    for drop in mob["drops"]:
        start, _, number = drop["odds"].partition("1 in ")
        # "1 in 6 to 12" counts as 6. "Almost always" and "always" count as 1.
        n = float(number.split(" to ")[0].replace(",", "")) if number and not start else 1.0
        best[drop["item"]] = min(n, best.get(drop["item"], n))

lines = [f"# Name, rarity (0 Common to 4 Hyper Rare), best odds as 1 in N (0: no mob drops it). Wiki, {data['read']}"]
lines += [f"{i['name']}\t{tooltips[i['slug']]['rarity']}\t{best.get(i['slug'], 0):g}"
          for i in sorted(data["items"], key=lambda i: i["name"])]
out = pathlib.Path(__file__).parent.parent / "src/main/resources/drophud/items.tsv"
out.parent.mkdir(exist_ok=True)
out.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
print(len(lines) - 1, "items")
