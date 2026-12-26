"""Shared bits of the Bedrock builder: paths, file writing, a small letter set, and turning Java space into Bedrock space."""
import json, os, re, shutil, uuid
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); JAVA = os.path.join(HERE, '../src/main/resources'); A = JAVA + '/assets/motorworks'; D = JAVA + '/data/motorworks'
OUT = os.path.join(HERE, 'out'); MIN = [1, 26, 10]; NS = 'motorworks'
LANG = json.load(open(A + '/lang/en_us.json'))
src = open(os.path.join(HERE, '../src/main/java/com/motorworks/Palette.java')).read()
COLORS = [int(x, 16) for x in re.findall(r'0x([0-9A-F]{6})', src[src.index('RGB = {'):])]
COLOR_NAMES = re.findall(r'"([^"]+)"', src[src.index('NAMES = {'):src.index('RGB = {')])
def uid(name): return str(uuid.uuid5(uuid.UUID('6ba7b811-9dad-11d1-80b4-00c04fd430c8'), 'https://github.com/Scouted444/motorworks/bedrock/' + name))
def dump(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f: json.dump(obj, f, separators=(',', ':')) if len(json.dumps(obj)) > 6000 else json.dump(obj, f, indent=1)
def text(path, s):
    os.makedirs(os.path.dirname(path), exist_ok=True); open(path, 'w').write(s)
def save(path, im):
    os.makedirs(os.path.dirname(path), exist_ok=True); im.save(path)
GLYPHS = dict(zip('ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-', '''
01110100011000111111100011000110001 11110100011000111110100011000111110 01110100011000010000100001000101110 11110100011000110001100011000111110
11111100001000011110100001000011111 11111100001000011110100001000010000 01110100011000010111100011000101110 10001100011000111111100011000110001
01110001000010000100001000010001110 00111000100001000010000101001001100 10001100101010011000101001001010001 10000100001000010000100001000011111
10001110111010110101100011000110001 10001110011010110011100011000110001 01110100011000110001100011000101110 11110100011000111110100001000010000
01110100011000110001101011001001101 11110100011000111110101001001010001 01111100001000001110000010000111110 11111001000010000100001000010000100
10001100011000110001100011000101110 10001100011000110001100010101000100 10001100011000110101101011010101010 10001100010101000100010101000110001
10001100010101000100001000010000100 11111000010001000100010001000011111 01110100011001110101110011000101110 00100011000010000100001000010001110
01110100010000100010001000100011111 11111000100010000010000011000101110 00010001100101010010111110001000010 11111100001111000001000011000101110
00110010001000011110100011000101110 11111000010001000100010000100001000 01110100011000101110100011000101110 01110100011000101111000010001001100
00000000000000011111000000000000000'''.split()))
def lettering(s, rgb, w, h):
    """letters centred on a clear w x h picture"""
    im = np.zeros((h, w, 4), np.uint8); im[..., :3] = rgb; x = (w-(len(s)*6-1))//2; y = (h-7)//2
    for c in s:
        g = GLYPHS.get(c)
        if g: im[y:y+7, x:x+5, 3] = np.array(list(g), int).reshape(7, 5)*255
        x += 6
    return im
