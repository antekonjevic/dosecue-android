#!/usr/bin/env bash
# Renders the raster app icons from docs/brand/app-icon.svg (macOS: Swift + AppKit, see render-svg.swift).
#
#  - mipmap-*/ic_launcher(_round).png: launchers on Android 7.x (API 24-25), which predate
#    adaptive icons. Android 8+ uses the vector adaptive icon in mipmap-anydpi-v26 instead.
#  - docs/brand/play-store-icon.png: 512x512 listing icon (Google Play applies its own mask).
#
# Re-run after changing the artwork; the vector drawables must be kept in sync by hand.
set -euo pipefail
cd "$(dirname "$0")/.."

src=docs/brand/app-icon.svg
res=app/src/main/res
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

# Legacy icons show the adaptive icon's visible area (the central 72x72), shaped like the old
# launcher icons: a rounded square and a circle.
visible='viewBox="18 18 72 72"'
art=$(sed -n '/<rect/,/<\/g>/p' "$src")
cat > "$work/square.svg" <<SVG
<svg xmlns="http://www.w3.org/2000/svg" $visible width="72" height="72">
  <clipPath id="c"><rect x="18" y="18" width="72" height="72" rx="12"/></clipPath>
  <g clip-path="url(#c)">$art</g>
</svg>
SVG
cat > "$work/round.svg" <<SVG
<svg xmlns="http://www.w3.org/2000/svg" $visible width="72" height="72">
  <clipPath id="c"><circle cx="54" cy="54" r="36"/></clipPath>
  <g clip-path="url(#c)">$art</g>
</svg>
SVG
cat > "$work/store.svg" <<SVG
<svg xmlns="http://www.w3.org/2000/svg" $visible width="72" height="72">$art</svg>
SVG

render() { # svg, size, output
  swift scripts/render-svg.swift "$1" "$2" "$3"
}

for density in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
  dir="$res/mipmap-${density%%:*}"; size=${density##*:}
  mkdir -p "$dir"
  rm -f "$dir"/ic_launcher*.webp
  render "$work/square.svg" "$size" "$dir/ic_launcher.png"
  render "$work/round.svg" "$size" "$dir/ic_launcher_round.png"
done
render "$work/store.svg" 512 docs/brand/play-store-icon.png
echo "Icons generated."
