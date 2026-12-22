#!/usr/bin/env python3
"""iconos.py — arma los íconos de la app desde dos PNG cuadrados de 512 px, que deja `node herramientas/logo/logo.mjs <carpeta>` de tocatoca.
   python3 herramientas/iconos.py <quien>-lleno.png <quien>-adaptable.png
   El «lleno» va en ic_launcher.png; el «adaptable» (el dibujo entra en el círculo del medio) es el que Android 8 o más recorta a su forma."""
import os, sys
from PIL import Image
lleno, adaptable = (Image.open(p).convert("RGBA") for p in sys.argv[1:3])
raiz = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
for d, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
    os.makedirs(os.path.join(raiz, f"mipmap-{d}"), exist_ok=True)
    lleno.resize((px, px), Image.LANCZOS).save(os.path.join(raiz, f"mipmap-{d}", "ic_launcher.png"))
    adaptable.convert("RGB").resize((px * 9 // 4, px * 9 // 4), Image.LANCZOS).save(os.path.join(raiz, f"mipmap-{d}", "ic_launcher_dibujo.webp"), quality=88)
print("Íconos listos.")
