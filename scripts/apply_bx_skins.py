#!/usr/bin/env python3
"""Skin 3D, pantalla Customize, capas y selector de versión bajo Launch Game.

Se ejecuta después de los demás scripts apply_bx_*.py.
"""
import re
import shutil
from pathlib import Path

SRC = Path(__file__).parent / "bx_skins"
MAIN = Path("vendor/zalith-launcher-1/ZalithLauncher/src/main")
RES = MAIN / "res"


def sub(path, old, new):
    text = path.read_text(encoding="utf-8")
    if text.count(old) != 1:
        raise SystemExit(f"{path.name}: expected one match for {old!r}, found {text.count(old)}")
    path.write_text(text.replace(old, new), encoding="utf-8")


pkg = MAIN / "java/com/movtery/zalithlauncher/ui/skin"
pkg.mkdir(parents=True, exist_ok=True)
for source in list(SRC.glob("*.kt")) + list(SRC.glob("*.java")):
    shutil.copy(source, pkg / source.name)
shutil.copy(SRC / "fragment_skin_customize.xml", RES / "layout/fragment_skin_customize.xml")
sub(RES / "values/strings.xml", "</resources>",
    (SRC / "strings.xml").read_text(encoding="utf-8") + "</resources>")

home = RES / "layout/fragment_launcher.xml"


def view(view_id, remove=(), **attrs):
    """Changes attributes in the opening tag of the view with this id."""
    text = home.read_text(encoding="utf-8")
    tags = [m for m in re.finditer(r"<[\w.]+\s[^<>]*?/?>", text) if f'"@+id/{view_id}"' in m.group()]
    if len(tags) != 1:
        raise SystemExit(f"fragment_launcher.xml: view {view_id} not found")
    tag = tags[0].group()
    for name in list(remove) + list(attrs):
        tag = re.sub(rf'\s+\w+:{name}="[^"]*"', "", tag)
    extra = "".join(
        f'\n                {"app" if n.startswith("layout_constraint") else "android"}:{n}="{v}"'
        for n, v in attrs.items())
    close = "/>" if tag.endswith("/>") else ">"
    tag = tag[:-len(close)].rstrip() + extra + close
    home.write_text(text[:tags[0].start()] + tag + text[tags[0].end():], encoding="utf-8")


# Derecha: Launch Game arriba y el selector de versión debajo.
view("version", remove=["layout_constraintStart_toStartOf"],
     layout_constraintWidth_percent="0.26",
     layout_constraintEnd_toEndOf="parent",
     layout_constraintStart_toStartOf="parent",
     layout_constraintHorizontal_bias="1")
view("play_button", remove=["layout_constraintStart_toEndOf", "layout_constraintBottom_toBottomOf"],
     layout_marginStart="0dp", layout_marginEnd="0dp", layout_marginBottom="8dp",
     layout_constraintWidth_percent="0.26",
     layout_constraintBottom_toTopOf="@id/version",
     layout_constraintStart_toStartOf="parent")

# Izquierda: vista previa de la skin y botón Customize.
# ---- Version settings with the new arrangement ----
shutil.copy(SRC.parent / "bx_layouts/fragment_version_config.xml", RES / "layout/fragment_version_config.xml")
for name, fill, stroke, radius in (("bx_section", "#B3181230", "#66B59BFF", 20), ("bx_field", "#CC2B2348", "#55FFFFFF", 14),
                                   ("bx_primary", "#FFB59BFF", "#FFFFFFFF", 16)):
    (RES / f"drawable/{name}.xml").write_text(
        f'<shape xmlns:android="http://schemas.android.com/apk/res/android"><corners android:radius="{radius}dp"/>'
        f'<solid android:color="{fill}"/><stroke android:width="1dp" android:color="{stroke}"/></shape>\n', encoding="utf-8")

SKIN = '''    <LinearLayout
        android:id="@+id/skin_layout"
        android:layout_width="0dp"
        android:layout_height="0dp"
        android:layout_marginStart="24dp"
        android:layout_marginTop="8dp"
        android:layout_marginBottom="12dp"
        android:orientation="vertical"
        app:layout_constraintWidth_percent="0.16"
        app:layout_constraintHeight_percent="0.56"
        app:layout_constraintVertical_bias="1"
        app:layout_constraintHorizontal_bias="0"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintTop_toBottomOf="@id/bx_top_bar"
        app:layout_constraintBottom_toBottomOf="parent">

        <com.movtery.zalithlauncher.ui.skin.SkinModelView
            android:id="@+id/skin_preview"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1" />

        <com.movtery.zalithlauncher.ui.view.AnimButton
            android:id="@+id/customize_button"
            android:layout_width="match_parent"
            android:layout_height="40dp"
            android:background="@drawable/bx_glass_panel"
            android:text="@string/skin_customize"
            android:textAllCaps="false" />
    </LinearLayout>

'''
# Antes del menú desplegable, para que este quede por encima.
text = home.read_text(encoding="utf-8")
at = text.rindex("<androidx.constraintlayout.widget.ConstraintLayout", 0, text.index('"@+id/launcher_menu"'))
at = text.rindex("\n", 0, at) + 1
home.write_text(text[:at] + SKIN + text[at:], encoding="utf-8")
# play_layout ocupa toda la pantalla y va después: la skin debe quedar delante para recibir los toques.
sub(home, 'android:id="@+id/skin_layout"', 'android:id="@+id/skin_layout"\n        android:translationZ="2dp"')

menu = MAIN / "java/net/kdt/pojavlaunch/fragments/MainMenuFragment.java"
sub(menu, "        binding.versionName.setSelected(true);\n",
    "        binding.customizeButton.setOnClickListener(v -> ZHTools.swapFragmentWithAnim(this,\n"
    "                com.movtery.zalithlauncher.ui.skin.SkinCustomizeFragment.class,\n"
    "                com.movtery.zalithlauncher.ui.skin.SkinCustomizeFragment.TAG, null));\n"
    "        com.movtery.zalithlauncher.ui.skin.SkinPreviewLoader.load(binding.skinPreview);\n"
    "        binding.versionName.setSelected(true);\n")
sub(menu, "if (accountViewWrapper != null) accountViewWrapper.refreshAccountInfo();\n",
    "if (accountViewWrapper != null) accountViewWrapper.refreshAccountInfo();\n"
    "        if (binding != null) com.movtery.zalithlauncher.ui.skin.SkinPreviewLoader.load(binding.skinPreview);\n")
for anim in ("BounceInDown", "FadeOutUp"):
    old = f"animPlayer.apply(new AnimPlayer.Entry(binding.launcherMenu, Animations.{anim}))"
    sub(menu, old, f"animPlayer.apply(new AnimPlayer.Entry(binding.skinLayout, Animations.{anim}))\n"
                   f"                .apply(new AnimPlayer.Entry(binding.launcherMenu, Animations.{anim}))")
