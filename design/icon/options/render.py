# Renders an SVG to PNG with librsvg (ImageMagick's own SVG renderer gets nested <svg> wrong).
#   python3 options/render.py in.svg out.png
import sys, gi
gi.require_version('Rsvg', '2.0')
from gi.repository import Rsvg
import cairo

h = Rsvg.Handle.new_from_file(sys.argv[1])
ok, w, hh = h.get_intrinsic_size_in_pixels()
surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, int(w), int(hh))
r = Rsvg.Rectangle(); r.x, r.y, r.width, r.height = 0, 0, w, hh
h.render_document(cairo.Context(surf), r)
surf.write_to_png(sys.argv[2])
