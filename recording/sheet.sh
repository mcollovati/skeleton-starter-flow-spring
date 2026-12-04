#!/bin/bash
# Usage: sheet.sh <video.mp4> [every-seconds] -> contact sheets in frames/
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
F=$HERE/node_modules/ffmpeg-static/ffmpeg; V=$1; E=${2:-6}; N=$(basename "$V" .mp4)
OUT=$HERE/frames; mkdir -p "$OUT"; rm -f "$OUT/$N"-*.png
$F -loglevel error -y -i "$V" -vf "fps=1/$E,scale=800:450,tile=2x3" "$OUT/$N-%02d.png"
ls "$OUT/$N"-*.png
