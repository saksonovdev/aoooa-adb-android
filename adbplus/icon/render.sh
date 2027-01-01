#!/bin/sh
set -eu
cd "$(dirname "$0")"
out=../adbplus-res/drawable-xxxhdpi
mkdir -p "$out"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

# 96 dp at xxxhdpi. Keep the SVG canvas when hiding the background.
echo '#background { display: none; }' > "$tmp/transparent.css"
rsvg-convert -w 1536 adbplus.svg -o "$tmp/plus_badge.png"
rsvg-convert -w 1536 -s "$tmp/transparent.css" adbplus.svg -o "$tmp/plus_robot.png"
rsvg-convert -w 256 -h 256 adbplus.svg -o mcp.png
for asset in plus_badge plus_robot; do
    cwebp -quiet -lossless -resize 384 384 "$tmp/$asset.png" -o "$out/$asset.webp"
done
