# Shared parts for the Clever Lists icon options: the bulb, glass, thread, glow, outline and metal
# of Clever Audiobook Player (Clever Audiobooks' design/icon/make_launcher.py, LOOK), drawn with
# absolute shapes only (no skew, filters or relative gradients), so a chosen option converts to
# Android vector drawables the same way.
import math

GLASS = 'M44,68 C44,61 34,57 34,46 A20,20 0 1,1 74,46 C74,57 64,61 64,68 Z'
BAND = 'M28.67,46 A25.33,25.33 0 0,1 79.33,46'
TIP = 'M48,77.5 H60 L57,81.5 H51 Z'

# The audiobook icon's chosen look (contrast.py option 8).
BG_VIGNETTE = ('#22324C', '#060A13')
GLOW = ('#FDE047', 0.75, 0.32, 44)
GLASS_COL = ['#FFFBD1', '#FFD60A', '#F08C00']
THREAD = ('#475569', '#E2E8F0', '#FFFFFF', '#334155')
ORANGE, ORANGE_D = '#FF6B00', '#B83A00'
METAL = ('#64748B', '#F8FAFC', '#FFFFFF')
PAD = '#1E293B'
OUT, OUT_W = '#0B1120', 1.2


def rr(x, y, w, h, r):
    r = min(r, w / 2, h / 2)
    return (f'M{x+r:.2f},{y:.2f} H{x+w-r:.2f} A{r:.2f},{r:.2f} 0 0,1 {x+w:.2f},{y+r:.2f} V{y+h-r:.2f} '
            f'A{r:.2f},{r:.2f} 0 0,1 {x+w-r:.2f},{y+h:.2f} H{x+r:.2f} A{r:.2f},{r:.2f} 0 0,1 {x:.2f},{y+h-r:.2f} '
            f'V{y+r:.2f} A{r:.2f},{r:.2f} 0 0,1 {x+r:.2f},{y:.2f} Z')


def circle(cx, cy, r):
    return f'M{cx-r:.2f},{cy:.2f} A{r},{r} 0 1,0 {cx+r:.2f},{cy:.2f} A{r},{r} 0 1,0 {cx-r:.2f},{cy:.2f} Z'


def arc(cx, cy, r, a0, a1):
    """An arc from angle a0 to a1 (degrees, 0 = right, counter-clockwise, y up)."""
    p = lambda a: (cx + r * math.cos(math.radians(a)), cy - r * math.sin(math.radians(a)))
    (x0, y0), (x1, y1) = p(a0), p(a1)
    sweep = 0 if a1 > a0 else 1
    large = 1 if abs(a1 - a0) > 180 else 0
    return f'M{x0:.2f},{y0:.2f} A{r},{r} 0 {large},{sweep} {x1:.2f},{y1:.2f}'


def radial(cx, cy, r, stops):
    return ('radial', cx, cy, r, stops)


def linear(x1, y1, x2, y2, stops):
    return ('linear', x1, y1, x2, y2, stops)


class Icon:
    """Shapes in bulb coordinates, drawn scaled by s so that point (cx, cy) lands on (54, ty)."""

    def __init__(self, s=0.87, cx=54, cy=48, ty=55):
        self.s, self.tx, self.ty = s, 54 - s * cx, ty - s * cy
        self.outline, self.body = [], []

    def add(self, d, fill=None, stroke=None, width=0, alpha=1.0, cap=None, clip=False, move=None):
        self.body.append(dict(d=d, fill=fill, stroke=stroke, width=width, alpha=alpha, cap=cap, clip=clip, move=move))

    def out(self, d, stroke_w=None):
        """A dark edge behind everything: a filled shape, or (stroke_w) a stroke that wide plus the edge."""
        if stroke_w is None:
            self.outline.append(dict(d=d, fill=OUT, stroke=OUT, width=OUT_W * 2, alpha=1, cap='round', clip=False, move=None))
        else:
            self.outline.append(dict(d=d, fill=None, stroke=OUT, width=stroke_w + OUT_W * 2, alpha=1, cap='round', clip=False, move=None))

    def shapes(self):
        g = GLOW
        glow = dict(d=circle(54, 46, g[3]), fill=radial(54, 46, g[3], [(0, g[0], g[1]), (0.55, g[0], g[2]), (1, g[0], 0)]),
                    stroke=None, width=0, alpha=1, cap=None, clip=False, move=None)
        return [glow] + self.outline + self.body

    def svg(self, prefix='i'):
        defs, body = [f'<clipPath id="{prefix}glass"><path d="{GLASS}"/></clipPath>'], []
        for i, x in enumerate(self.shapes()):
            fill = paint(x['fill'], f'{prefix}g{i}', defs) if x['fill'] else 'none'
            a = f'fill="{fill}"'
            if x['fill'] and x['alpha'] < 1:
                a += f' fill-opacity="{x["alpha"]}"'
            if x['stroke']:
                a += (f' stroke="{x["stroke"]}" stroke-width="{x["width"]}"' + (f' stroke-opacity="{x["alpha"]}"' if x['alpha'] < 1 else '')
                      + (f' stroke-linecap="{x["cap"]}" stroke-linejoin="round"' if x['cap'] else ''))
            el = f'<path d="{x["d"]}" {a}/>'
            if x['move']:
                el = f'<g transform="translate({x["move"][0]} {x["move"][1]})">{el}</g>'
            if x['clip']:
                el = f'<g clip-path="url(#{prefix}glass)">{el}</g>'
            body.append(el)
        defs.append(f'<radialGradient id="{prefix}bg" gradientUnits="userSpaceOnUse" cx="54" cy="50" r="62">'
                    f'<stop offset="0" stop-color="{BG_VIGNETTE[0]}"/><stop offset="1" stop-color="{BG_VIGNETTE[1]}"/></radialGradient>')
        art = (f'<rect width="108" height="108" fill="url(#{prefix}bg)"/>'
               f'<g transform="translate({self.tx:.2f} {self.ty:.2f}) scale({self.s})">{"".join(body)}</g>')
        return ''.join(defs), art


def paint(p, gid, defs):
    if not isinstance(p, tuple):
        return p
    stops = ''.join(f'<stop offset="{o}" stop-color="{c}" stop-opacity="{a}"/>' for o, c, a in p[-1])
    if p[0] == 'radial':
        defs.append(f'<radialGradient id="{gid}" gradientUnits="userSpaceOnUse" cx="{p[1]}" cy="{p[2]}" r="{p[3]}">{stops}</radialGradient>')
    else:
        defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{p[1]}" y1="{p[2]}" x2="{p[3]}" y2="{p[4]}">{stops}</linearGradient>')
    return f'url(#{gid})'


# ---------- the bulb ----------
def bulb_outline(ic, thread=True):
    ic.out(GLASS)
    if thread:
        for d in (rr(44, 68, 20, 5, 2.5), rr(45, 73, 18, 4.5, 2.25), TIP):
            ic.out(d)


def glass(ic):
    g = GLASS_COL
    ic.add(GLASS, fill=radial(54, 44.9, 26.6, [(0, g[0], 1), (0.5, g[1], 1), (1, g[2], 1)]))


def thread(ic):
    td, tm, th, tt = THREAD
    for x, y, w, h in ((44, 68, 20, 5), (45, 73, 18, 4.5)):
        ic.add(rr(x, y, w, h, h / 2), fill=td)
        ic.add(rr(x + 0.6, y + 0.3, w - 1.4, h - 1.2, (h - 1.2) / 2), fill=tm)
        ic.add(f'M{x+2},{y+1.1} H{x+w*0.55}', stroke=th, width=0.9, alpha=0.9, cap='round')
    ic.add(TIP, fill=tt)


def tint(ic, d, alpha=0.1):
    """Content behind the glass gets a little of the glass colour."""
    ic.add(d, fill=GLASS_COL[1], alpha=alpha)


def reflect(ic, strength=0.35):
    k = math.tan(math.radians(-8))
    q = [(x + k * y, y) for x, y in [(41, 26), (48, 26), (41, 62), (35, 62)]]
    xs = [p[0] for p in q]
    ic.add('M' + ' L'.join(f'{x:.2f},{y:.2f}' for x, y in q) + ' Z',
           fill=linear(min(xs), 44, max(xs), 44, [(0, '#FFFFFF', 0), (0.5, '#FFFFFF', strength), (1, '#FFFFFF', 0)]), clip=True)


def shine(ic, s=0.75):
    ic.add('M39,40 A16,16 0 0,1 52,30', stroke='#FFFFFF', width=3, alpha=s, cap='round')
    ic.add(circle(38, 45, 1.6), fill='#FFFFFF', alpha=min(1, s + 0.05))


# ---------- metal (tube-shaded, like the headphones) ----------
def tube(ic, d, w=6, hi=None, hi_w=1.4, outline=True):
    """A silver tube along path d; hi: an optional highlight path along its upper edge."""
    bd, bm, bh = METAL
    if outline:
        ic.out(d, w)
    ic.add(d, stroke=bd, width=w, cap='round')
    ic.add(d, stroke=bm, width=w - 2, cap='round', move=(-0.3, -0.6))
    if hi:
        ic.add(hi, stroke=bh, width=hi_w, alpha=0.9, cap='round', move=(-0.4, -1.0))


def block(ic, x, y, w, h, r, outline=True):
    """A silver block with a rim and a highlight."""
    bd, bm, bh = METAL
    if outline:
        ic.out(rr(x, y, w, h, r))
    ic.add(rr(x, y, w, h, r), fill=bd)
    ic.add(rr(x + 0.7, y + 0.5, w - 2, h - 2, max(0.5, r - 0.7)), fill=bm)


def cup(ic, x, right=False, y=35):
    bd, bm, bh = METAL
    block(ic, x, y, 13, 22, 6)
    ic.add(f'M{x+1.9},{y+12} V{y+6} Q{x+1.9},{y+2} {x+6},{y+1.6}', stroke=bh, width=1.2, alpha=0.9, cap='round')
    px = x + (4.5 if right else 3.5)
    ic.add(rr(px, y + 4, 5, 14, 2.5), fill=PAD)
    ic.add(rr(px + 0.8, y + 5, 1.2, 9, 0.6), fill='#FFFFFF', alpha=0.25)


def headband(ic):
    tube(ic, BAND, 6, hi='M30,40 A25.33,25.33 0 0,1 60,21.4')


def tick(ic, d, w, col=ORANGE, under=ORANGE_D, edge=None):
    """A check mark: a dark copy just below, then the colour."""
    if edge:
        ic.add(d, stroke=edge, width=w + 2.4, cap='round')
    ic.add(d, stroke=under, width=w, cap='round', move=(0, 0.8))
    ic.add(d, stroke=col, width=w, cap='round')
