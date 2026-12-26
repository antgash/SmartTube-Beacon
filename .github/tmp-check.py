# usage: check.py <png> <x just left of the row start, inside the possible leftover> <x in the empty gap> <mode>
import sys
from PIL import Image
im = Image.open(sys.argv[1]).convert('RGB'); a, b, mode = int(sys.argv[2]), int(sys.argv[3]), sys.argv[4]
ys = range(200, 1040)
if mode == 'cards':  # a picture is there at all: many colours inside the first card
    n = len({im.getpixel((b + 200, y)) for y in ys}); print('colours', n); sys.exit(0 if n > 60 else 1)
bad = sum(max(abs(p - q) for p, q in zip(im.getpixel((a, y)), im.getpixel((b, y)))) > 12 for y in ys)
print('rows with a leftover', bad); sys.exit(0 if bad < 8 else 1)
