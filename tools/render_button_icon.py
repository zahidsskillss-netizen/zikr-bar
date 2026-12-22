"""Home-page icon of the dhikr button: the black and gold ring counter with its small print removed and a big 33."""
import cv2, numpy as np
from PIL import Image, ImageDraw
D = 'app/src/main/res/drawable-nodpi/'
im = Image.open(D + 'tasbih_p13.png').convert('RGBA')
W, H = im.size
a = np.array(im)
k = W / 472
# 1. the small print on the black face cannot be read at this size: paint it away
mask = np.zeros((H, W), np.uint8)
for x0, y0, x1, y1 in ((164, 168, 246, 196), (376, 168, 424, 196), (264, 172, 360, 218), (300, 346, 398, 378)):
    mask[int(y0 * k):int(y1 * k), int(x0 * k):int(x1 * k)] = 255
rgb = cv2.inpaint(a[:, :, :3].copy(), mask, 5, cv2.INPAINT_TELEA)
a[:, :, :3] = np.where(mask[:, :, None] > 0, rgb, a[:, :, :3])
im = Image.fromarray(a)
# 2. a clean screen with large seven-segment digits
S = 4
L = Image.new('RGBA', (300 * S, 110 * S), (0, 0, 0, 0))
d = ImageDraw.Draw(L)
for y in range(110 * S):
    t = y / (110 * S)
    d.line([(0, y), (300 * S, y)], fill=(int(222 - 30 * t), int(240 - 26 * t), int(222 - 34 * t), 255))
def digit(x):  # a 3
    w, h, t, c = 58 * S, 86 * S, 15 * S, (18, 30, 22, 255)
    y = 12 * S
    for yy in (y, y + (h - t) // 2, y + h - t):
        d.rounded_rectangle((x, yy, x + w, yy + t), 5 * S, fill=c)
    d.rounded_rectangle((x + w - t, y, x + w, y + h), 5 * S, fill=c)
digit(86 * S); digit(164 * S)
src = np.float32([[0, 0], [300 * S, 0], [300 * S, 110 * S], [0, 110 * S]])
dst = np.float32([[150, 62], [380, 62], [399, 152], [170, 148]]) * k
M = cv2.getPerspectiveTransform(src, dst)
lay = cv2.warpPerspective(np.array(L), M, (W, H), flags=cv2.INTER_AREA)
im.alpha_composite(Image.fromarray(lay))
im = im.resize((round(W * 288 / H), 288), Image.LANCZOS)
im.save(D + 'btn_icon.webp', quality=92, method=6)
