"""Draws the 16x16 hand-tool icons, their recipes and models. Run from the repo root: python3 tools/gen_tool_icons.py"""
from PIL import Image
import json, os
A = "src/main/resources/assets/motorworks/"
C = {
 "k": (28, 29, 33), "d": (52, 55, 62), "m": (92, 97, 106), "g": (140, 146, 156), "l": (196, 201, 208), "w": (238, 240, 243),
 "o": (201, 138, 28), "O": (150, 98, 18), "r": (176, 40, 30), "R": (120, 24, 18), "p": (232, 223, 200), "P": (191, 179, 150),
 "i": (42, 37, 32), "e": (157, 176, 138), "E": (104, 124, 88), "n": (44, 62, 40), "b": (74, 110, 160), "B": (48, 74, 114),
 "y": (240, 200, 70), "s": (255, 70, 50),
}
ART = {
"showroom_catalogue": [
"................",
"..rrrrrrrrrrr...",
"..rRRRRRRRRRrP..",
"..rpppppppppRpP.",
"..rppiiiiiipRpP.",
"..rpibbbbbbiRpP.",
"..riiiiiiiiiRpP.",
"..riyiiiiiyiRpP.",
"..rpkkpppkkpRpP.",
"..rpppppppppRpP.",
"..rRRRRRRRRRRpP.",
"..rrrrrrrrrrRpP.",
"..rppprrppprRpP.",
"..rrrrrrrrrrRpP.",
"...PPPPPPPPPPPP.",
"................"],
"rim_wrench": [
"................",
".kkkk......kkkk.",
".klwk......kwlk.",
".kglkk....kklgk.",
"..kglkk..kklgk..",
"...kglkkkklgk...",
"....kgllllgk....",
".....kgwwgk.....",
".....kgwwgk.....",
"....kgllllgk....",
"...kglkkkklgk...",
"..kglkk..kklgk..",
".kglkk....kklgk.",
".kmgk......kgmk.",
".kkkk......kkkk.",
"................"],
"key_fob": [
"................",
"......kggk......",
".....kg..gk.....",
".....kg..gk.....",
"....kkkggkkk....",
"....kddddddk....",
"....kdmmmmdk....",
"....kdmwwmdk....",
"....kdmmmmdk....",
"....kddddddk....",
"....kdmmmmdk....",
"....kdmssmdk....",
"....kdmmmmdk....",
"....kddddddk....",
".....kkkkkk.....",
"................"],
"diagnostic_scanner": [
"....k.....k.....",
"....g.....g.....",
"..ookkkkkkkkoo..",
"..oddddddddddo..",
"..kdnnnnnnnndk..",
"..kdneeeeeendk..",
"..kdnennnEendk..",
"..kdneeeeeendk..",
"..kdnennEeendk..",
"..kdneeeeeendk..",
"..kdnnnnnnnndk..",
"..kddddddddddk..",
"..kdydmrmdbddk..",
"..oddddddddddo..",
"..ookkkkkkkkoo..",
"................"],
"radar_gun": [
"................",
"................",
"..kkkkkkkkkkkk..",
".kggggdddddddkk.",
".klwwlgdkkkkkdk.",
".klwwlgdkssskdk.",
".klwwlgdkssskdk.",
".klwwlgdkkkkkdk.",
".kggggdddddddkk.",
"..kkkkkkdmmdkk..",
".......kdmmdk...",
"......kkdmmdk...",
"........kdmmdk..",
"........kdmmdk..",
"........kkkkkk..",
"................"],
}
SPRAY = [   # P/p paint cup, everything else the gun
"................","......kkkk......",".....kLLHHk.....",".....kLLHHk.....",".....kLLMMk.....","......kMMk......","..kkkkkggkkkk...","kylgggglllllgk..",
"..kkkkkkgmmmgk..",".......kkgmgk...","......k.kgmgk...","......k.kgmgk...",".......kkgmmk...","........kgmmk...","........kmyk....","........kkkk...."]
def put(im, rows, table, name):
    for y, row in enumerate(rows):
        assert len(row) == 16, (name, y, row, len(row))
        for x, c in enumerate(row):
            if c != "." and c in table: im.putpixel((x, y), table[c] + (255,))
os.makedirs(A + "textures/item", exist_ok=True)
for name, rows in ART.items():
    im = Image.new("RGBA", (16, 16)); put(im, rows, C, name); im.save(A + f"textures/item/{name}.png")
    json.dump({"parent": "minecraft:item/handheld" if name in ("rim_wrench",) else "minecraft:item/generated", "textures": {"layer0": f"motorworks:item/{name}"}}, open(A + f"models/item/{name}.json", "w"), indent=2)
cup = {"L": (255, 255, 255), "H": (220, 220, 220), "M": (178, 178, 178)}
im = Image.new("RGBA", (16, 16)); put(im, SPRAY, cup, "cup"); im.save(A + "textures/item/spray_gun_cup.png")
im = Image.new("RGBA", (16, 16)); put(im, SPRAY, C, "gun"); im.save(A + "textures/item/spray_gun.png")
json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "motorworks:item/spray_gun_cup", "layer1": "motorworks:item/spray_gun"}}, open(A + "models/item/spray_gun.json", "w"), indent=2)
RECIPES = {
 "showroom_catalogue": (["PPP", "PEP", "PPP"], {"P": "minecraft:paper", "E": "minecraft:emerald"}),
 "spray_gun": ([" B ", "IIR", " I "], {"B": "minecraft:glass_bottle", "I": "minecraft:iron_ingot", "R": "minecraft:redstone"}),
 "rim_wrench": (["I I", " I ", "I I"], {"I": "minecraft:iron_ingot"}),
 "key_fob": (["N", "R", "I"], {"N": "minecraft:iron_nugget", "R": "minecraft:redstone_torch", "I": "minecraft:iron_ingot"}),
 "diagnostic_scanner": (["IGI", "RCR", "IQI"], {"I": "minecraft:iron_ingot", "G": "minecraft:glass_pane", "R": "minecraft:redstone", "C": "minecraft:comparator", "Q": "minecraft:quartz"}),
 "radar_gun": (["ASI", " RI", " I "], {"A": "minecraft:amethyst_shard", "S": "minecraft:spyglass", "I": "minecraft:iron_ingot", "R": "minecraft:repeater"}),
}
for name, (pat, key) in RECIPES.items():
    json.dump({"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pat, "key": {k: {"item": v} for k, v in key.items()},
               "result": {"item": f"motorworks:{name}", "count": 1}}, open(f"src/main/resources/data/motorworks/recipes/{name}.json", "w"), indent=2)
