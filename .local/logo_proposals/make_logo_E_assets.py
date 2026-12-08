#!/usr/bin/env python3
"""Genera los recursos del logo E (cara de Zowi, birrete y cielo con nubes) en app/src/main/res.

Uso: python3 .local/logo_proposals/make_logo_E_assets.py   (necesita rsvg-convert)
Produce: ic_launcher.png (mipmap y drawable, 5 densidades), capas del icono adaptativo
(ic_launcher_background/foreground en drawable-nodpi + mipmap-anydpi-v26/ic_launcher.xml) y
tv_banner.png (xhdpi 640x360, xxhdpi 960x540).
"""
import os, subprocess, tempfile

RES = os.path.join(os.path.dirname(__file__), '..', '..', 'app', 'src', 'main', 'res')
RES = os.path.abspath(RES)

def cloud(cx, cy, s=1.0, fill="#ffffff", shade="#d6ecfb"):
    parts = [(-70, 0, 34), (-30, -22, 44), (22, -30, 50), (68, -6, 36), (0, 0, 40)]
    out = f'<g transform="translate({cx} {cy}) scale({s})">'
    out += f'<rect x="-104" y="6" width="208" height="30" rx="15" fill="{shade}"/>'
    for x, y, r in parts:
        out += f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}"/>'
    out += f'<rect x="-104" y="-6" width="208" height="34" rx="17" fill="{fill}"/></g>'
    return out

DEFS = '''<clipPath id="head"><rect x="106" y="168" width="300" height="272" rx="58"/></clipPath>
<linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2f8fe0"/><stop offset=".6" stop-color="#8fd0f7"/><stop offset="1" stop-color="#d9f1ff"/></linearGradient>
<linearGradient id="teal" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#26b5a6"/><stop offset="1" stop-color="#1c9d90"/></linearGradient>'''

def robot():
    eyes = ''.join(f'<circle cx="{x}" cy="268" r="33" fill="#3d3d3d"/><circle cx="{x-9}" cy="258" r="9" fill="#6a6a6a" opacity=".75"/>' for x in (200, 312))
    mouth = ''.join(f'<circle cx="{256+dx}" cy="{392+dy}" r="7" fill="#ffffff" stroke="#bdbdbd" stroke-width="1.5"/>'
                    for dx, dy in ((-39, -14), (-26, -6), (-13, 2), (0, 10), (13, 2), (26, -6), (39, -14)))
    head = '''<g clip-path="url(#head)"><rect x="106" y="168" width="300" height="272" fill="url(#teal)"/>
<rect x="106" y="338" width="300" height="102" fill="#d6d6d6"/><rect x="106" y="428" width="300" height="12" fill="#b5b5b5"/>
<rect x="106" y="336" width="300" height="4" fill="#12857a" opacity=".5"/></g>'''
    cap = '''<polygon points="256,56 446,122 256,188 66,122" fill="#16324a"/><rect x="186" y="150" width="140" height="48" rx="10" fill="#16324a"/>
<polygon points="256,56 446,122 256,188 66,122" fill="none" stroke="#244b6b" stroke-width="3"/>
<line x1="426" y1="128" x2="426" y2="204" stroke="#ffd166" stroke-width="9" stroke-linecap="round"/><circle cx="426" cy="214" r="15" fill="#ffd166"/>'''
    return head + eyes + mouth + cap

def svg(body, w=512, h=512, vb="0 0 512 512"):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" width="{w}" height="{h}"><defs>{DEFS}</defs>{body}</svg>'

def full_icon():  # icono clásico (esquinas redondeadas)
    return svg('<clipPath id="c"><rect width="512" height="512" rx="112"/></clipPath><g clip-path="url(#c)">'
               '<rect width="512" height="512" fill="url(#sky)"/>' + cloud(70, 92, .55) + cloud(455, 250, .7) + cloud(52, 330, .62) +
               '<ellipse cx="262" cy="452" rx="150" ry="14" fill="#2b6f9e" opacity=".18"/>' + robot() +
               cloud(150, 486, 1.05) + cloud(390, 492, 1.15) + cloud(262, 508, .9) + '</g>')

def adaptive_bg():  # capa de fondo: cielo y nubes, sin esquinas (la máscara la pone el sistema)
    return svg('<rect width="512" height="512" fill="url(#sky)"/>' + cloud(90, 140, .6) + cloud(440, 215, .7) + cloud(75, 300, .6) +
               cloud(120, 410, 1.0) + cloud(270, 432, 1.0) + cloud(405, 415, 1.1))

def adaptive_fg():  # capa de primer plano: Zowi con birrete, dentro de la zona segura
    return svg('<g transform="translate(256 252) scale(0.68) translate(-256 -248)">' + robot() + '</g>')

def banner(w, h):
    s = h / 270.0
    icon = 160 * s
    x0, y0 = 46 * s, (h - icon) / 2
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}"><defs>{DEFS}'
            '<linearGradient id="bgb" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#0f3d24"/><stop offset="1" stop-color="#1b6635"/></linearGradient></defs>'
            f'<rect width="{w}" height="{h}" fill="url(#bgb)"/>'
            f'<g transform="translate({x0} {y0}) scale({icon/512})">' + full_icon().split('</defs>')[1].replace('</svg>', '') + '</g>'
            f'<text x="{x0+icon+28*s}" y="{h/2+14*s}" font-family="DejaVu Sans, Noto Sans, sans-serif" font-weight="bold" font-size="{38*s}" fill="#ffffff">Zowi App</text></svg>')

def render(svg_text, out, w, h):
    with tempfile.NamedTemporaryFile('w', suffix='.svg', delete=False) as f:
        f.write(svg_text); name = f.name
    os.makedirs(os.path.dirname(out), exist_ok=True)
    subprocess.check_call(['rsvg-convert', '-w', str(w), '-h', str(h), name, '-o', out])
    os.unlink(name)

dens = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}
icon = full_icon()
for d, px in dens.items():
    for kind in ('mipmap', 'drawable'):
        render(icon, f'{RES}/{kind}-{d}-v4/ic_launcher.png', px, px)
render(adaptive_bg(), f'{RES}/drawable-nodpi/ic_launcher_background.png', 432, 432)
render(adaptive_fg(), f'{RES}/drawable-nodpi/ic_launcher_foreground.png', 432, 432)
os.makedirs(f'{RES}/mipmap-anydpi-v26', exist_ok=True)
open(f'{RES}/mipmap-anydpi-v26/ic_launcher.xml', 'w').write('''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
</adaptive-icon>
''')
render(banner(640, 360), f'{RES}/drawable-xhdpi-v4/tv_banner.png', 640, 360)
render(banner(960, 540), f'{RES}/drawable-xxhdpi-v4/tv_banner.png', 960, 540)
print('ok')
