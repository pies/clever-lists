# The app icon (option 1 of options/lists.py, "Clipboard checklist", chosen 2026-11-29) as Android
# adaptive-icon vector drawables, plus an SVG preview made from the same shapes.
#   python3 make_launcher.py <res dir> [preview.svg]
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), 'options'))
from common import *
from lists import o1

RES = sys.argv[1] if len(sys.argv) > 1 else None
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else 'launcher_preview.svg'


def argb(c, a=1.0):
    return f'#{round(a * 255):02X}{c.lstrip("#").upper()}'


def vd_gradient(g, attr):
    items = ''.join(f'<item android:offset="{o}" android:color="{argb(c, a)}"/>' for o, c, a in g[-1])
    if g[0] == 'radial':
        _, cx, cy, r, _ = g
        head = f'<gradient android:type="radial" android:centerX="{cx}" android:centerY="{cy}" android:gradientRadius="{r}">'
    else:
        _, x1, y1, x2, y2, _ = g
        head = f'<gradient android:type="linear" android:startX="{x1:.2f}" android:startY="{y1}" android:endX="{x2:.2f}" android:endY="{y2}">'
    return f'<aapt:attr name="{attr}">{head}{items}</gradient></aapt:attr>'


def vd_path(s):
    attrs = [f'android:pathData="{s["d"]}"']
    inner = ''
    if s['fill']:
        if isinstance(s['fill'], tuple):
            inner += vd_gradient(s['fill'], 'android:fillColor')
        else:
            attrs.append(f'android:fillColor="{s["fill"]}"')
        if s['alpha'] < 1:
            attrs.append(f'android:fillAlpha="{s["alpha"]}"')
    if s['stroke']:
        attrs += [f'android:strokeColor="{s["stroke"]}"', f'android:strokeWidth="{s["width"]}"']
        if s['alpha'] < 1:
            attrs.append(f'android:strokeAlpha="{s["alpha"]}"')
        if s['cap']:
            attrs += [f'android:strokeLineCap="{s["cap"]}"', 'android:strokeLineJoin="round"']
    p = f'<path {" ".join(attrs)}>{inner}</path>' if inner else f'<path {" ".join(attrs)}/>'
    if s['move']:
        p = f'<group android:translateX="{s["move"][0]}" android:translateY="{s["move"][1]}">{p}</group>'
    if s['clip']:
        p = f'<group><clip-path android:pathData="{GLASS}"/>{p}</group>'
    return p


def vector(ic, body, comment):
    return (f'<?xml version="1.0" encoding="utf-8"?>\n<!-- {comment}\n     Made by design/icon/make_launcher.py; edit that, not this. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"\n'
            '    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n'
            f'  <group android:scaleX="{ic.s}" android:scaleY="{ic.s}" android:translateX="{ic.tx:.2f}" android:translateY="{ic.ty:.2f}">\n    '
            + '\n    '.join(body) + '\n  </group>\n</vector>\n')


def write_android(res):
    ic = o1()
    W = '#FFFFFFFF'
    fg = vector(ic, [vd_path(x) for x in ic.shapes()], 'Clever Lists: a lightbulb with a clipboard checklist behind the glass.')
    # Themed (one colour) icon: the bulb with the clipboard cut out, its three rows, and the thread.
    rows = ' '.join(rr(46.5, 41 + i * 6.5 - 2.2, 14.5, 4.4, 1.2) for i in range(3))
    mono = vector(ic, [
        f'<path android:fillColor="{W}" android:fillType="evenOdd" android:pathData="{GLASS} {rr(42.5, 32, 23, 29, 2.2)}"/>',
        f'<path android:fillColor="{W}" android:pathData="{rows}"/>',
        f'<path android:fillColor="{W}" android:pathData="{rr(44, 68, 20, 5, 2.5)} {rr(45, 73, 18, 4.5, 2.25)} {TIP}"/>',
    ], 'Themed-icon version: one colour, the clipboard cut out of the bulb.')
    inner, outer = BG_VIGNETTE
    bg = ('<?xml version="1.0" encoding="utf-8"?>\n<!-- Made by design/icon/make_launcher.py. -->\n'
          '<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"\n'
          '    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n'
          '  <path android:pathData="M0,0 H108 V108 H0 Z"><aapt:attr name="android:fillColor">'
          '<gradient android:type="radial" android:centerX="54" android:centerY="50" android:gradientRadius="62">'
          f'<item android:offset="0" android:color="{argb(inner)}"/><item android:offset="1" android:color="{argb(outer)}"/></gradient>'
          '</aapt:attr></path>\n</vector>\n')
    open(f'{res}/drawable/ic_launcher_foreground.xml', 'w').write(fg)
    open(f'{res}/drawable/ic_launcher_monochrome.xml', 'w').write(mono)
    open(f'{res}/drawable/ic_launcher_background.xml', 'w').write(bg)
    for name in ('ic_launcher', 'ic_launcher_round'):
        open(f'{res}/mipmap-anydpi-v26/{name}.xml', 'w').write(
            '<?xml version="1.0" encoding="utf-8"?>\n<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '    <background android:drawable="@drawable/ic_launcher_background" />\n'
            '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
            '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n</adaptive-icon>\n')


if __name__ == '__main__':
    if RES:
        write_android(RES)
    d, a = o1().svg('p')
    open(PREVIEW, 'w').write(f'<svg xmlns="http://www.w3.org/2000/svg" width="432" height="432" viewBox="0 0 108 108"><defs>{d}</defs>{a}</svg>')
    print('wrote', RES, PREVIEW)
