"""Draws the 16x16 item icons (tools/gen_icons.py <out_dir>). Paint letters (L P M D) go in the dye-tinted
layer; every other letter is a fixed-colour detail pixel. Run: python3 tools/gen_icons.py src/main/resources/assets/motorworks/textures/item"""
from PIL import Image
import sys, os
SHADE = {"L": 250, "P": 218, "M": 178, "D": 124}
DETAIL = {
    "K": (22, 22, 26), "k": (54, 54, 60),            # outline / tyre, tyre highlight
    "W": (222, 226, 232), "w": (142, 146, 154),      # rim light / dark
    "G": (182, 220, 240), "g": (112, 152, 184),      # glass light / dark
    "N": (52, 54, 62),                                 # pillar / interior
    "Y": (255, 244, 170), "R": (222, 38, 38), "A": (255, 160, 30),
    "C": (236, 238, 242), "c": (160, 164, 172),      # chrome light / dark
    "T": (40, 40, 46),                                 # black trim
    "S": (255, 214, 64), "b": (40, 110, 255), "r": (240, 40, 36),
    "o": (132, 92, 58), "O": (94, 64, 40),             # wood light / dark
    "X": (236, 236, 230),                              # white livery
}
W1 = "..KkkK....KkkK.."   # standard wheel rows
W2 = ".DKWwKDDDDKWwKD."
W3 = "..KwWK....KwWK.."
W4 = "...KK......KK..."
ART = {
 "sedan": ["................","................","................","................",
           ".....DDDDDDD....","....DLLLLLLLD...","...DGGgNGGGgD...","..DGGGgNGGGGgD..",
           "DLLLLLLLLLLLLLLD","RPPPPPCPPPPCPPPY","DPPKKKKPPPKKKKPA",
           "DMKkkKMMMMKkkKMD",W2,W3,W4,"................"],
 "hatchback": ["................","................","................","................",
           "...DDDDDDDD.....","..DLLLLLLLLD....","..DGgNGGgNGGD...","..DGgNGGgNGGGD..",
           ".DLLLLLLLLLLLLLD",".RPPPPCPPPCPPPPY",".DPKKKKPPKKKKPPA",
           ".DKkkKMMMMKkkKMD",".DKWwKDDDKWwKD..","..KwWK...KwWK...","...KK.....KK....","................"],
 "sports": ["................","................","................","................",
           "................",".PP..DDDDD......",".DLDDLLLLLLD....","..DGGgNGGGGgDD..",
           "DLLLLLLLLLLLLLLD","RPPPPPCPPPPPPPYY","DPPKKKKPPPKKKKPT",
           "DMKkkKMMMMKkkKMD",W2,W3,W4,"................"],
 "suv": ["................","................","................",".DDDDDDDDDD.....",
           ".DLLLLLLLLLD....",".DGGgNGGgNGGD...",".DGGgNGGgNGGGD..","DLLLLLLLLLLLLLLD",
           "RPPPPCPPPPCPPPPC","DPPPPPPPPPPPPPPY","TPKKKKPPPPKKKKPC",
           "TMKkkKMMMMKkkKMT",".TKWwKTTTTKWwKT.",W3,W4,"................"],
 "pickup": ["................","................","................","........DDDDD...",
           ".......DLLLLLD..",".......DGGgGGGD.","DDDDDDDDGGgGGGGD","DLLLLLLDLLLLLLLD",
           "RPPPPPPPPPCPPPPC","DPPPPPPPPPPPPPPY","CPKKKKPPPPKKKKPC",
           "CMKkkKMMMMKkkKMC",".DKWwKDDDDKWwKD.",W3,W4,"................"],
 "taxi": ["................","................","......TSSST.....","......TSSST.....",
           ".....DDDDDDD....","....DLLLLLLLD...","...DGGgNGGGgD...","..DGGGgNGGGGgD..",
           "DLLLLLLLLLLLLLLD","RPKXKXKXKXKXKPPY","DPPKKKKPPPKKKKPA",
           "DMKkkKMMMMKkkKMD",W2,W3,W4,"................"],
 "police": ["................","................","................","......rrTbb.....",
           ".....DDDDDDD....","....DLLLLLLLD...","...DGGgNGGGgD...","..DGGGgNGGGGgD..",
           "DLLLXXXXXXXXLLLD","RPPPXXXXXAXXPPPY","DPPKKKKXXXKKKKPA",
           "DMKkkKMMMMKkkKMD",W2,W3,W4,"................"],
 "wagon": ["................","................","................","................",
           ".DDDDDDDDDDD....",".DLLLLLLLLLLD...",".DGGgNGGgNGGgD..",".DGGgNGGgNGGGgD.",
           "DLLLLLLLLLLLLLLD","RPPPooOooOooPPPY","DPPKKKKoOoKKKKPA",
           "DMKkkKMMMMKkkKMD",W2,W3,W4,"................"],
 "van": ["................","................",".DDDDDDDDDD.....",".DLLLLLLLLLD....",
           ".DPPPPPPPPPLD...",".DPPPPPPPPPGGD..",".DPPPPPPPPNGGGD.","DPPPPPPPPPNGGGGD",
           "RPPPPPPPPPPPPCPC","DPPPPPPPPPPPPPPY","TPKKKKPPPPKKKKPC",
           "TMKkkKMMMMKkkKMT",".TKWwKTTTTKWwKT.",W3,W4,"................"],
 "offroader": ["................","................",".TTTTTT..TT.....",".T....T...T.....",
           ".T....T...TGD...",".T....T...TGGD..","KKK...T...TGGGD.","KWK.DDDDDDDDDDDD",
           "KkKLLLLLLLLLLLLD","RPPPPPPPPPPPPPPY","DPKKKKKPPKKKKKPC",
           "DKKkkkKMMKkkkKKD","TKWwwWKTTKWwwWKT",".KwWWwK..KwWWwK.","..KKKK....KKKK..","................"],
}
def build(outdir):
    for name, rows in ART.items():
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
        paint = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); det = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in SHADE:
                    v = SHADE[ch]; paint.putpixel((x, y), (v, v, v, 255))
                elif ch in DETAIL:
                    det.putpixel((x, y), DETAIL[ch] + (255,))
                elif ch != ".":
                    raise ValueError(f"{name}: unknown pixel {ch!r}")
        paint.save(os.path.join(outdir, f"{name}_paint.png")); det.save(os.path.join(outdir, f"{name}_detail.png"))
if __name__ == "__main__":
    build(sys.argv[1])
