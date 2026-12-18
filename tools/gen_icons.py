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
 "arc": ["................","................","................","................",
           "................",".....TTTTTTT....","....DGGgNGGgD...","...DGGGgNGGGgD..",
           ".DLLLLLLLLLLLLLD","RRPPPPPTPPPPTPPY","DPPKKKKPPPKKKKPD",
           "DMKkkKMMMMKkkKMD",".DKTkKDDDDKTkKD.","..KkTK....KkTK..",W4,"................"],
 "apex": ["................","................","................","................",
           "................","................","TTTT..DDDDD.....",".TT.DDLLLLLDD...",
           ".DPPPDGGgNGGgDDD","DLLLLLLLLLLLLLLL","RPPKKKKTTPKKKKPY",
           "DPKkkKkTTTKkkKPD","DMKTkKMMMMKTkKMD",".TKkTKTTTTKkTKT.",W4,"................"],
}
ART["coupe"] = ["................","................","................","................",
           "................","......DDDDD.....",".....DGGgNGD....","....DGGGgNGGD...",
           ".DLLLLLLLLLLLLLD","RPPPPPCPPPPPPPPY","DPPKKKKPPPKKKKPA",
           "DMKkkKMMMMKkkKMD",W2,W3,W4,"................"]
ART["minivan"] = ["................","................","................","...DDDDDDDDDD...",
           "..DLLLLLLLLLLD..","..DGgNGGgNGGgD..",".DGGgNGGgNGGGgD.",".DPPPPPPPPPPPPPD",
           "RPPPPCPPPPCPPPPY","DPPPPPPPPPPPPPPA","DPPKKKKPPPKKKKPD",
           "DMKkkKMMMMKkkKMD",W2,W3,W4,"................"]
ART["box_truck"] = ["................","XXXXXXXXXX......","XXXXXXXXXX......","XXXXXXXXXX......",
           "XXXXXXXXXX......","XXXXXXXXXXDDDD..","XXXXXXXXXXDGGgD.","XXXXXXXXXXDGGGgD",
           "XXXXXXXXXXLLLLLD","XbbbbbbbbXPPPPPY","XXXXXXXXXXPPPPPA","TTKKKKTTTTKKKKTD",
           ".KkkkkK..KkkkkK.",".KWwwWK..KWwwWK.","..KwWK....KwWK..","...KK......KK..."]
ART["school_bus"] = ["................","................","SSSSSSSSSSSSS...","SGgSGgSGgSGgS...",
           "SGgSGgSGgSGgS...","SSSSSSSSSSSSSS..","TTTTTTTTTTTTTSS.","SSSSSSSSSSSSSSSS",
           "TTTTTTTTTTTTTTSY","SSSSSSSSSSSSSSSS","RSSSSSSSSSSSSSSA","TKKKKTTTTTTKKKKT",
           ".KkkkK....KkkkK.",".KWwwK....KWwwK.","..KwK......KwK..","................"]
ART["rv"] = ["................","XXXXXXXXXXXXX...","XXXXXXXXXXXXXXX.","XTTXXXXTTXXXXXX.",
           "XTTXXXXTTXXXXXX.","XXXXXXXXXXXXX...","XbbbbbbbbbbXDDD.","XXXXXXXXXXXXDGgD",
           "XXXTTXXXXXXXLLLD","XXXTTXXXXXXXPPPY","RXXTTXXXXXXXPPPA","TKKKKTTTTTTKKKKD",
           ".KkkkK....KkkkK.",".KWwwK....KWwwK.","..KwK......KwK..","................"]

ART["utility_trailer"] = ["................","................","................","................",
           "................","................","................","................",
           "LLLLLLLLLL......","PooooooooP......","PPPPPPPPPP......","PPPPPPPPPP......",
           "RTTTKKKTTTTTTTTT","...KkkkK.....TT.","...KWwWK.....TT.","....KKK.....TTTT"]
ART["camper_trailer"] = ["................","................","................","XXXXXXXXXXXX....",
           "XXXXXXXXXXXXX...","XGgXXXXXXGgXX...","XGgXXXXXXGgXX...","XXXXXXXXXXXXX...",
           "PPPPPPPPPPPPP...","XXXXXXXXXXXXXX..","XXXXXXXXXXXXXX..","XXXXXXXXXXXXXX..",
           "RXXXKKKXXXXXXTTT","TTTKkkkKTTT..TT.","...KWwWK.....TT.","....KKK.....TTTT"]
ART["car_hauler"] = ["................","................","................","................",
           "................","................","................","..............L.",
           "C.............P.","C.............P.","LLLLLLLLLLLLLLL.","PooooooooooooooT",
           "RTKKKTTKKKTTTTTT","..KkkK.KkkK..TT.","..KWwK.KWwK..TT.","...KK...KK..TTTT"]

ART["sport_bike"] = ["................", "................", "................", "................", "...........GG...", "..........GGPP..", ".......PPPPPPPP.", "RPPPLLLPPPPPPPY.", ".TTTTTTTPPPPPP..", "...cc.NNNNN.cT..", "..KKKK.NNN.KKKK.", ".KkWWkK.c.KkWWkK", ".KWwwWK...KWwwWK", ".KkWWkK...KkWWkK", "..KKKK.....KKKK.", "................"]
ART["cruiser"] = ["................", "................", "................", ".............CC.", "....C........CC.", "....C...PPP..C..", "....CLLPPPPPC...", "..PPLLLLTTTCC...", ".PPPNNNcccCYC...", "..cccccccc.C....", ".KKKK.NNN..KKKK.", "KkWWkK.c..KkWWkK", "KWwwWK....KWwwWK", "KkWWkK....KkWWkK", ".KKKK......KKKK.", "................"]
ART["dirt_bike"] = ["................", "................", "..............T.", "............TTT.", ".............A..", "PPP....PPPP.XA..", ".PPPLLLLPPPPXA..", "..PPTTTTTPP.AP..", "....cc.NNN..A...", "...KKKK.N..KKKK.", "..KkkkkK..KkkkkK", "..KkWWkK..KkWWkK", "..KkWWkK..KkWWkK", "..KkkkkK..KkkkkK", "...KKKK....KKKK.", "................"]
ART["speedboat"] = ["................", "................", "................", "................", "................", "........GG......", "..LLLLLLGGLLLL..", "..PPPPPPPPPPPPPP", "..PPPPPPPPPPPPP.", "..XXXXXXXXXXXX..", "..XXXXXXXXXXX...", "...XXXXXXXXX....", "..T.............", "..T.............", "................", "................"]
ART["sailboat"] = [".......c........", ".......cX.......", "......XcXX......", ".....XXcXXX.....", "....XXXcXXXX....", "...XXXXcXXXXX...", "..XXXXXcXXXXXX..", ".XXXXXXcXXXXXXX.", "....TTTcTTT.....", "......LLLL......", "..PPPPPPPPPPPPP.", "..PPPPPPPPPPPP..", "...XXXXXXXXXX...", "......TT........", "......TT........", "................"]
ART["yacht"] = ["................", "................", ".......c........", "......TTT.......", ".....XXXXXX.....", ".....XGGGGX.....", "..c.cXGGGGXc.c..", ".cccccXXXXXcccc.", "XXXXXXXXXXXXXXXX", "PPPPPPPPPPPPPPP.", "XXXXXXXXXXXXXX..", ".XXXXXXXXXXXX...", "..XXXXXXXXX.....", "................", "................", "................"]
ART["jet_ski"] = ["................", "................", "................", "................", "................", "..........TTT...", "...........T....", "....TTTTT..T....", "...PPPPPPPPPP...", "..PPPPPPPPPPPPP.", "..PPPPPPPPPPPP..", "..XXXXXXXXXXX...", "...XXXXXXXX.....", "................", "................", "................"]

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


# ---------------------------------------------------------------- upgrade kits and the road surveyor (single layer)
KIT_COLORS = {
    "K": (22, 22, 26), "k": (60, 60, 68), "S": (190, 194, 202), "s": (130, 134, 142), "W": (236, 238, 242),
    "R": (200, 40, 40), "r": (130, 20, 24), "Y": (250, 210, 60), "y": (190, 140, 30), "B": (60, 140, 255),
    "b": (30, 70, 150), "G": (60, 200, 110), "g": (30, 110, 60), "C": (90, 240, 240), "c": (30, 160, 170),
    "O": (150, 100, 60), "o": (100, 64, 36), "P": (230, 230, 220), "M": (255, 120, 210), "T": (40, 46, 58),
}
KIT_ART = {
    "engine_kit": ["................", "....SSSSSS......", "....SsssssS.....", "..KKSSSSSSSKK...", ".KkkkkkkkkkkkK..",
                   ".KkSSkSSkSSkkK..", ".KkSSkSSkSSkkKRR", ".KkkkkkkkkkkkKRr", ".KkkkkkkkkkkkK..", ".KKKKKKKKKKKKK..",
                   "...KK.....KK....", "..YYYY...YYYY...", "..yyyy...yyyy...", "................", "................", "................"],
    "tyre_kit": ["................", ".....KKKKKK.....", "...KKkkkkkkKK...", "..KkkKKKKKKkkK..", "..KkKKSSSSKKkK..",
                 ".KkKKSsssSSKKkK.", ".KkKSsWWWWsSKkK.", ".KkKSsWKKWsSKkK.", ".KkKSsWKKWsSKkK.", ".KkKSsWWWWsSKkK.",
                 ".KkKKSsssSSKKkK.", "..KkKKSSSSKKkK..", "..KkkKKKKKKkkK..", "...KKkkkkkkKK...", ".....KKKKKK.....", "................"],
    "sport_suspension_kit": ["................", "......SSSS......", "......sKKs......", ".....RRRRRR.....", "......RrrR......",
                             ".....RRRRRR.....", "......RrrR......", ".....RRRRRR.....", "......RrrR......", ".....RRRRRR.....",
                             "......SKKS......", "......SSSS......", "....KKKKKKKK....", "....KkkkkkkK....", "....KKKKKKKK....", "................"],
    "lift_kit": ["......GG........", ".....GGGG.......", "....GGGGGG......", "......GG........", "......GG...SSSS.",
                 "......GG...sKKs.", "...........YYYY.", "..........YyyyY.", "...........YYYY.", "..........YyyyY.",
                 "...........YYYY.", "..........YyyyY.", "...........SKKS.", "...........SSSS.", ".........KKKKKKK", "................"],
    "stock_suspension_kit": ["................", "......SSSS......", "......sKKs......", ".....SSSSSS.....", "......SssS......",
                             ".....SSSSSS.....", "......SssS......", ".....SSSSSS.....", "......SssS......", ".....SSSSSS.....",
                             "......SKKS......", "......SSSS......", "....KKKKKKKK....", "....KkkkkkkK....", "....KKKKKKKK....", "................"],
    "neon_kit": ["................", "................", "................", "..M..C..M..C..M.", "................",
                 ".KKKKKKKKKKKKKK.", ".KCCCCCCCCCCCCK.", ".KccccccccccccK.", ".KKKKKKKKKKKKKK.", "................",
                 "...c..c..c..c...", "..C..C..C..C..C.", "...c..c..c..c...", "................", "................", "................"],
    "window_tint": ["................", ".SSSSSSSSSSSSSS.", ".STTTTTTTTTTTTS.", ".STTTTTkTTTTTTS.", ".STTTTkTTTTTTTS.",
                    ".STTTkTTTTTTTTS.", ".STTkTTTTTTTkTS.", ".STkTTTTTTTkTTS.", ".STTTTTTTTkTTTS.", ".STTTTTTTkTTTTS.",
                    ".STTTTTTkTTTTTS.", ".STTTTTTTTTTTTS.", ".SSSSSSSSSSSSSS.", "................", "................", "................"],
    "70s_body_kit": ["................", "....WWWWWW......", "...WbbbbbbW.....", "..WbbbbbbbbW....", ".WSPPPPPPPPSW...",
                     "WWWWWWWWWWWWWWW.", "WOOOOOOOOOOOOOW.", "WSSSSSSSSSSSSSW.", "WWWWWWWWWWWWWWW.", ".KK.......KK....",
                     "KWWK.....KWWK...", ".KK.......KK....", "................", "....YYY.YYY.....", "......Y.Y.Y.....", ".....Y..YYY....."],
    "classic_body_kit": ["................", "....WWWWWW......", "...WSSSSSSW.....", "..WSPPPPPPSW....", ".WSPPPPPPPPSW...",
                         "WWWWWWWWWWWWWWW.", "WOOOOOOOOOOOOOW.", "WOOOOOOOOOOOOOW.", "WWWWWWWWWWWWWWW.", ".KK.......KK....",
                         "KSSK.....KSSK...", ".KK.......KK....", "................", "....YY..YY......", "...Y..Y....Y....", "....YY..YY......"],
    "2000s_body_kit": ["................", "....SSSSSS......", "...SBBBBBBS.....", "..SBBBBBBBBS....", ".SBBBBBBBBBBS...",
                       "SSSSSSSSSSSSSSS.", "SbbbbbbbbbbbbbS.", "SbbbbbbbbbbbbbS.", "SSSSSSSSSSSSSSS.", ".KK.......KK....",
                       "KWWK.....KWWK...", ".KK.......KK....", "................", "...YYY..YYY.....", "...Y.....Y......", "...YYY..YYY....."],
    "modern_body_kit": ["................", "....KKKKKK......", "...KCCCCCCK.....", "..KCCCCCCCCK....", ".KCCCCCCCCCCK...",
                        "KKKKKKKKKKKKKKK.", "KcBBBBBBBBBBBcK.", "KbbbbbbbbbbbbbK.", "KKKKKKKKKKKKKKK.", ".KK.......KK....",
                        "KkkK.....KkkK...", ".KK.......KK....", "................", "..WWWWWW.WWWWWW.", "................", "................"],
    "road_surveyor": ["................", "...OOOOOOOOO....", "...OPPPPPPPO....", "...OPKKKKKPO....", "...OPPPPPPPO....",
                      "...OPYYyyYPO....", "...OPYPPPYPO....", "...OPYPPPyPO....", "...OPyyYYyPO....", "...OPPPPPPPO....",
                      "...OPPPRPPPO....", "...OPPRRRPPO....", "...OPPPRPPPO....", "...OOOOOOOOO....", "......SSS.......", "................"],
}


def build_kits(outdir):
    for name, rows in KIT_ART.items():
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != ".":
                    im.putpixel((x, y), KIT_COLORS[ch] + (255,))
        im.save(os.path.join(outdir, f"{name}.png"))


if __name__ == "__main__":
    build_kits(sys.argv[1])
