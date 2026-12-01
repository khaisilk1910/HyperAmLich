#!/usr/bin/env python3
"""Remove *retired* icon-changing files from repositories updated by ZIP overlay.

Only old application icon components and the retired icon-shaped 1x1 widget
are deleted. The native ten calendar widgets and /assets/zodiac mascots are
intentionally never modified. Safe to run repeatedly before Android compilation.
"""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
main=root/'android/app/src/main'
java=main/'java/com/hyperlicham/app'
retired_classes=(
    'LunarDynamicIcon.java','LunarIconPinReceiver.java',
    'LunarIconRefreshReceiver.java','LunarIconDataProvider.java',
    'LunarIconTileArtwork.java','LunarIconTileProvider.java',
    'LauncherAppIcon.java',
)
active=[p for p in java.glob('*.java') if p.name not in retired_classes]
xml=(main/'AndroidManifest.xml').read_text(encoding='utf-8')
for name in retired_classes:
    symbol=name.removesuffix('.java')
    if symbol in xml or any(symbol in p.read_text(encoding='utf-8') for p in active):
        raise SystemExit('Cannot retire referenced component: '+name)
remove=[java/name for name in retired_classes]
remove.extend((main/'res/drawable-nodpi').glob('launcher_jade_*.png'))
remove.extend((main/'res/drawable-nodpi').glob('launcher_ivory_*.png'))
remove.extend([
 main/'res/drawable-nodpi/widget_preview_icon_tile.png',
 main/'res/xml/widget_info_icon_tile.xml',
 main/'assets/hyperlicham_lunar_dynamic.mtz',
 main/'assets/dynamic-icon-v073.css',
 root/'docs/dynamic-lunar-icon-v073-demo.html',
 root/'docs/icon_jade_v073.png',
 root/'docs/icon_ivory_v073.png',
 root/'docs/icon_goat_v073.png',
 root/'docs/CHANGES_0_7_5.md',
 root/'scripts/patch-icon-ui-v074.py',
 root/'scripts/create-launcher-alias-icons.py',
 root/'scripts/cleanup-retired-dynamic-icon.py',
 root/'scripts/check-v076-static-icon-layout.py',
 root/'CHANGELOG-v0.7.3.md',
])
for p in remove:
    if p.is_file():
        p.unlink()
        print('Removed retired icon artifact:',p.relative_to(root))
# These assets are necessary for the 11 widget styles and app UI; never remove:
for p in (main/'assets/zodiac').glob('*.webp'):
    assert p.is_file()
assert len(list((main/'assets/zodiac').glob('*.webp')))==12
print('PASS legacy icon clean-up; all 12 lunar zodiac mascots retained')
