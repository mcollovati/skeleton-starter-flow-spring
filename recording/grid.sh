#!/bin/bash
# Usage: grid.sh <video.mp4> t1 t2 t3 t4 -> 2x2 grid of the frames at those seconds, in frames/
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
F=$HERE/node_modules/ffmpeg-static/ffmpeg
D=$HERE/frames; mkdir -p "$D"
V=$1; shift; N=$(basename "$V" .mp4); i=0
for t in "$@"; do $F -loglevel error -y -ss $t -i "$V" -frames:v 1 -vf scale=800:-1 "$D/g$i.png"; i=$((i+1)); done
$F -loglevel error -y -i "$D/g0.png" -i "$D/g1.png" -i "$D/g2.png" -i "$D/g3.png" -filter_complex "[0][1][2][3]xstack=inputs=4:layout=0_0|w0_0|0_h0|w0_h0" "$D/$N-grid.png"
rm -f "$D"/g?.png
echo "$D/$N-grid.png"
