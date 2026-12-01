#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels d'Étals en pagaille, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage de Kobo, le singe commis mascotte (le même dessin que dans le jeu, voir
ui/components/Mascot.kt) : pas de texte, lisible à 48 px. `--saison` ajoute la variante de fin d'année.
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

INK = "#4A2B1A"
FUR = "#8A5A33"
FUR_DARK = "#5E3A1E"
FACE = "#EBCB9F"
SUN = "#FFC53D"
DANGER = "#C8372D"
ACTION = "#145C93"
ACTION_LIGHT = "#4FA8E8"


def kobo(saison: bool = False) -> str:
    """Le visage de Kobo dans un repère de 100 x 100 (mêmes cotes que Mascot.kt, humeur joyeuse,
    tête recentrée et agrandie : l'icône ne garde que le visage)."""
    if saison:
        cap = (
            f'<path d="M30 20Q50 -12 74 4Q66 10 70 20Z" fill="{DANGER}"/>'
            '<circle cx="74" cy="5" r="5.500" fill="#FFF8EC"/>'
            '<rect x="29" y="15" width="42" height="9" rx="4.500" fill="#FFF8EC"/>'
        )
    else:
        cap = (
            f'<rect x="32" y="13" width="36" height="11" rx="5" fill="{SUN}"/>'
            f'<path d="M32 14A18 7 0 0 1 68 14Z" fill="{SUN}"/>'
            + "".join(f'<circle cx="{37 + i * 8.5}" cy="17" r="2.200" fill="{DANGER}"/>' for i in range(4))
        )
    ears = "".join(
        f'<circle cx="{x}" cy="44" r="12" fill="{FUR_DARK}"/><circle cx="{x}" cy="44" r="7" fill="{FACE}"/>' for x in (19, 81)
    )
    eyes = "".join(
        f'<circle cx="{x}" cy="43" r="6.200" fill="#fff"/><circle cx="{x}" cy="43" r="3.400" fill="{INK}"/>'
        f'<circle cx="{x - 1.2}" cy="41.600" r="1.200" fill="#fff"/>'
        for x in (40, 60)
    )
    return (
        ears
        + f'<circle cx="50" cy="46" r="30" fill="{FUR_DARK}"/><circle cx="50" cy="46" r="28.500" fill="{FUR}"/>'
        f'<circle cx="40" cy="42" r="12.500" fill="{FACE}"/><circle cx="60" cy="42" r="12.500" fill="{FACE}"/>'
        f'<ellipse cx="50" cy="59" rx="19" ry="12" fill="{FACE}"/>'
        + cap
        + eyes
        + f'<circle cx="47" cy="55" r="1.600" fill="{FUR_DARK}"/><circle cx="53" cy="55" r="1.600" fill="{FUR_DARK}"/>'
        f'<path d="M42 60Q50 67 58 60" stroke="{INK}" stroke-width="2.600" fill="none" stroke-linecap="round"/>'
    )


def fond(shape: str) -> str:
    """Fond indigo en dégradé, avec un halo clair derrière Kobo."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{ACTION_LIGHT}"/><stop offset="1" stop-color="{ACTION}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Kobo centré (le visage va de y = 1 à y = 76), à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy + 11 * scale}) scale({scale})">{kobo(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + pose(0.86, saison, 1.5))


def premier_plan() -> str:
    """Icône adaptative : Kobo dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.56, dy=0.8))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Kobo seul, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein(inner_scale: float = 0.78) -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + pose(inner_scale, dy=1.5))


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, ACTION)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((premier_plan(), round(108 * k), RES / f"mipmap-{name}/ic_launcher_foreground.webp"))
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    jobs.append((plein(), 1024, IOS / "AppIcon.appiconset/AppIcon-512@2x.png"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    jobs.append((icone(), 512, VITRINE / "icone-512.png"))
    jobs.append((icone(), 48, VITRINE / "icone-48.png"))
    jobs.append((icone(saison=True), 512, VITRINE / "icone-saison-512.png"))
    jobs.append((icone(saison=True), 48, VITRINE / "icone-saison-48.png"))
    rendre(jobs)
    print(f"{len(jobs)} images écrites")
