# Clever Lists launcher icon options, a sibling of Clever Audiobook Player's lightbulb.
#   python3 options/lists.py && python3 options/render.py sheet.svg sheet.png   (from design/icon)
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from common import *

HERE = os.path.dirname(os.path.abspath(__file__))
LINE = '#64748B'


def checklist(ic, x, y, w, rows, gap=7.5, box=5, checked=2, line_col=LINE, box_col=ORANGE_D, check_col=ORANGE):
    """Rows of a checkbox and a line; the first `checked` rows are ticked."""
    for i in range(rows):
        cy = y + i * gap
        bx = x
        ic.add(rr(bx, cy - box / 2, box, box, 1.1), fill='#FFFFFF', stroke=box_col, width=1.1)
        if i < checked:
            ic.add(f'M{bx+1},{cy} L{bx+2.3},{cy+1.5} L{bx+box+1.2},{cy-2.6}', stroke=check_col, width=1.7, cap='round')
            ic.add(rr(bx + box + 2.5, cy - 1, w - box - 2.5, 2, 1), fill=line_col, alpha=0.55)
        else:
            ic.add(rr(bx + box + 2.5, cy - 1, w - box - 2.5, 2, 1), fill=line_col)


# Without the headphones the bare bulb is drawn larger, to fill the icon as much as the audiobook one.
BIG = dict(s=1.0, cx=54, cy=53.75, ty=54)


def bulb_start(ic, thread_on=True):
    bulb_outline(ic, thread_on)
    glass(ic)
    if thread_on:
        thread(ic)


# 1. A clipboard with a checklist behind the glass (the clip is the metal).
def o1():
    ic = Icon(**BIG)
    bulb_start(ic)
    ic.add(rr(42.5, 32, 23, 29, 2.2), fill=ORANGE)
    ic.add(rr(45, 35.5, 18, 23, 1), fill='#FFFFFF')
    checklist(ic, 46.5, 41, 14.5, 3, gap=6.5, box=4.4)
    tint(ic, rr(42.5, 32, 23, 29, 2.2))
    block(ic, 49, 29.5, 10, 5, 1.8, outline=False)
    ic.add('M50.3,30.6 H55', stroke='#FFFFFF', width=0.9, alpha=0.9, cap='round')
    reflect(ic); shine(ic)
    return ic


# 2. The filament is a glowing check mark on two support wires.
def o2():
    ic = Icon(**BIG)
    bulb_start(ic)
    ic.add('M49,67.5 L49.5,55', stroke='#475569', width=1.1, alpha=0.7, cap='round')
    ic.add('M59,67.5 L59,45.5', stroke='#475569', width=1.1, alpha=0.7, cap='round')
    T = 'M42,45 L50,53.5 L66,36'
    ic.add(T, stroke='#FFFFFF', width=10, alpha=0.35, cap='round')
    ic.add(T, stroke=ORANGE_D, width=5.2, cap='round')
    ic.add(T, stroke=ORANGE, width=3.6, cap='round')
    ic.add(T, stroke='#FFF3B0', width=1.5, cap='round')
    reflect(ic); shine(ic)
    return ic


# 3. The bulb rides in a silver shopping cart.
def o3():
    ic = Icon(s=0.84, cx=52, cy=52, ty=56)
    bulb_outline(ic, False)
    glass(ic)
    # handle and frame
    tube(ic, 'M20,31 H25.5 L31,53', 4.4, hi='M20.5,30.4 H25')
    basket = 'M29,52 H81 L75,71 H35 Z'
    ic.out(basket)
    ic.add(basket, fill=METAL[0])
    ic.add('M30.6,53 H79.4 L74,69.6 H35.8 Z', fill=METAL[1])
    for x in (41, 49.3, 57.6, 65.9):
        ic.add(rr(x, 56, 4.4, 10.5, 2.2), fill=PAD)
    ic.add('M32.5,54.6 H66', stroke=METAL[2], width=1.2, alpha=0.9, cap='round')
    tube(ic, 'M36,71 L38,76 H73', 3, outline=True)
    for cx in (41, 70):
        ic.out(circle(cx, 79.5, 3.6))
        ic.add(circle(cx, 79.5, 3.6), fill=PAD)
        ic.add(circle(cx, 79.5, 1.5), fill=METAL[1])
    reflect(ic); shine(ic)
    return ic


# 4. Checkboxes and lines straight on the glass, no paper.
def o4():
    ic = Icon(**BIG)
    bulb_start(ic)
    for i, cy in enumerate((37, 46.5, 56)):
        ic.add(rr(41.5, cy - 3.3, 6.6, 6.6, 1.5), fill='#FFFFFF', stroke=ORANGE_D, width=1.4)
        if i < 2:
            tick(ic, f'M42.6,{cy-0.2} L44.6,{cy+2} L49.4,{cy-4.6}', 2.2)
        ic.add(rr(51.5, cy - 1.4, 16 - (4 if i == 2 else 0), 2.8, 1.4), fill=ORANGE_D, alpha=0.5 if i < 2 else 0.95)
    reflect(ic); shine(ic)
    return ic


# 5. An orange shopping bag with a tick behind the glass (where the book was).
def o5():
    ic = Icon(**BIG)
    bulb_start(ic)
    ic.add('M49,40 V36.5 A5,5 0 0,1 59,36.5 V40', stroke=METAL[0], width=2.6, cap='round')
    ic.add('M49,40 V36.5 A5,5 0 0,1 59,36.5 V40', stroke=METAL[1], width=1.3, cap='round', move=(-0.2, -0.3))
    ic.add(rr(43, 39, 22, 22, 2), fill=ORANGE)
    ic.add(rr(43, 39, 4, 22, 1.2), fill=ORANGE_D)
    ic.add(rr(43, 39, 22, 3, 1), fill=ORANGE_D, alpha=0.6)
    ic.add(circle(49, 43.8, 1), fill=PAD); ic.add(circle(59, 43.8, 1), fill=PAD)
    ic.add('M48.5,51 L52.5,55 L60,46.5', stroke='#FFFFFF', width=2.8, cap='round')
    tint(ic, rr(43, 39, 22, 22, 2))
    reflect(ic); shine(ic)
    return ic


# 6. A headset with a boom mic (voice input) over a checklist behind the glass.
def o6():
    ic = Icon()
    bulb_start(ic)
    ic.add(rr(44, 34, 20, 26, 1.8), fill='#FFFFFF')
    ic.add(rr(44, 34, 20, 3.5, 1.2), fill=ORANGE)
    checklist(ic, 46, 42.5, 15.5, 3, gap=6.2, box=4.4)
    tint(ic, rr(44, 34, 20, 26, 1.8))
    reflect(ic); shine(ic)
    headband(ic)
    tube(ic, 'M27,55 Q28,65 40,65.5', 2.6)
    ic.out(rr(38.5, 62.6, 7, 5.8, 2.9))
    ic.add(rr(38.5, 62.6, 7, 5.8, 2.9), fill=METAL[0])
    ic.add(rr(39.3, 63.3, 5.2, 4.2, 2.1), fill=PAD)
    cup(ic, 23); cup(ic, 72, right=True)
    return ic


# 7. The bulb sits in a basket; the basket's silver handle arcs over it like the headphone band.
def o7():
    ic = Icon(s=0.86, cx=54, cy=50, ty=55)
    bulb_outline(ic, False)
    glass(ic)
    reflect(ic); shine(ic)
    H = 'M28.67,58 V46 A25.33,25.33 0 0,1 79.33,46 V58'
    tube(ic, H, 5, hi='M30,40 A25.33,25.33 0 0,1 60,21.4')
    body = 'M29,58 H79 L73,79 H35 Z'
    ic.out(body)
    ic.add(body, fill=ORANGE_D)
    for i, y in enumerate((61.5, 66.5, 71.5, 76)):
        inset = (y - 58) * 6 / 21
        ic.add(rr(29 + inset + 1.2, y - 1.6, 50 - 2 * inset - 2.4, 3.2, 1.6), fill='#FF8A1F' if i % 2 == 0 else ORANGE)
    for x in (43, 54, 65):
        ic.add(f'M{x},{59.5} V{78}', stroke=ORANGE_D, width=1.4)
    ic.out(rr(26.5, 55.5, 55, 5.5, 2.75))
    ic.add(rr(26.5, 55.5, 55, 5.5, 2.75), fill='#FF8A1F')
    ic.add('M29,57 H70', stroke='#FFD8A8', width=1.1, alpha=0.9, cap='round')
    return ic


# 8. A bold tick in the bulb and silver "voice" arcs on both sides, where the earcups were.
def o8():
    ic = Icon()
    bulb_start(ic)
    tick(ic, 'M43,46 L51,54 L65.5,37.5', 5.4, edge='#FFFFFF')
    reflect(ic, 0.25); shine(ic)
    for a, r, w in ((150, 25.5, 4.2), (153, 32, 3.6)):
        span = 30 if r < 30 else 24
        tube(ic, arc(54, 46, r, 180 - span, 180 + span), w, hi=arc(54, 46, r, 180 - span + 4, 180 - 4), hi_w=1)
        tube(ic, arc(54, 46, r, span, -span), w, hi=arc(54, 46, r, span - 4, 4), hi_w=1)
    return ic


OPTIONS = [
    ('1. Clipboard checklist', o1),
    ('2. Check-mark filament', o2),
    ('3. Bulb in a cart', o3),
    ('4. Ticks on the glass', o4),
    ('5. Shopping bag', o5),
    ('6. Headset + checklist', o6),
    ('7. Bulb in a basket', o7),
    ('8. Tick + voice arcs', o8),
]


def masked(ic, key, size, x, y, shape):
    d, a = ic.svg(prefix=key)
    if shape == 'full':
        # The whole 108 canvas with the 66 safe circle and the 72 visible square.
        return (f'<svg x="{x}" y="{y}" width="{size}" height="{size}" viewBox="0 0 108 108"><defs>{d}</defs>{a}'
                '<rect x="18" y="18" width="72" height="72" fill="none" stroke="#F43F5E" stroke-width="0.6" stroke-dasharray="2 2"/>'
                '<circle cx="54" cy="54" r="33" fill="none" stroke="#22D3EE" stroke-width="0.6" stroke-dasharray="2 2"/></svg>')
    m = '<circle cx="54" cy="54" r="36"/>' if shape == 'c' else '<rect x="18" y="18" width="72" height="72" rx="20"/>'
    return (f'<svg x="{x}" y="{y}" width="{size}" height="{size}" viewBox="18 18 72 72"><defs>{d}<clipPath id="{key}m">{m}</clipPath></defs>'
            f'<g clip-path="url(#{key}m)">{a}</g></svg>')


if __name__ == '__main__':
    cells = []
    CW, CH = 420, 400
    for n, (name, f) in enumerate(OPTIONS):
        col, row = n % 4, n // 4
        x, y = 20 + col * CW, 70 + row * CH
        ic = f()
        cells.append(masked(ic, f'a{n}', 260, x, y, 's'))
        cells.append(masked(ic, f'b{n}', 110, x + 280, y, 'full'))
        cells.append(masked(ic, f'c{n}', 48, x + 280, y + 140, 'c'))
        cells.append(masked(ic, f'd{n}', 48, x + 340, y + 140, 's'))
        cells.append(masked(ic, f'e{n}', 32, x + 280, y + 205, 'c'))
        cells.append(f'<text x="{x}" y="{y + 300}" font-family="sans-serif" font-size="24" font-weight="bold" fill="#F1F5F9">{name}</text>')
    W, H = 20 + 4 * CW, 70 + 2 * CH
    title = ('<text x="20" y="44" font-family="sans-serif" font-size="26" fill="#F1F5F9">Clever Lists icon options</text>'
             '<text x="420" y="44" font-family="sans-serif" font-size="16" fill="#94A3B8">big: squircle mask · right: full 108 canvas (blue = 66 safe circle, red = 72 visible) · 48 px circle + squircle · 32 px</text>')
    open(os.path.join(HERE, '..', 'sheet.svg'), 'w').write(
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}"><rect width="{W}" height="{H}" fill="#2B2B2B"/>{title}{"".join(cells)}</svg>')
