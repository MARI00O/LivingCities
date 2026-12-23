#!/usr/bin/env bash
# Synthesizes original LivingCities sound effects with FFmpeg (no external samples).
# Usage (from the project root): bash tools/soundgen/generate_sounds.sh
set -euo pipefail
OUT="src/main/resources/assets/livingcities/sounds"
mkdir -p "$OUT"
# Two short sine tones (1320 Hz then 1760 Hz) with fades: a friendly terminal "beep-beep". Mono, 44.1 kHz.
ffmpeg -y -loglevel error \
  -f lavfi -i "sine=frequency=1320:sample_rate=44100:duration=0.07" \
  -f lavfi -i "sine=frequency=1760:sample_rate=44100:duration=0.09" \
  -filter_complex "[0]afade=t=in:d=0.005,afade=t=out:st=0.05:d=0.02,apad=pad_dur=0.03[a];[1]afade=t=in:d=0.005,afade=t=out:st=0.06:d=0.03[b];[a][b]concat=n=2:v=0:a=1,volume=0.6" \
  -ac 1 -c:a libvorbis -q:a 5 "$OUT/diagnostic_beep.ogg"
echo "wrote $OUT/diagnostic_beep.ogg"

# Cash register: a short mechanical "clack" (filtered noise burst) followed by a bright two-tone bell. Mono, 44.1 kHz.
ffmpeg -y -loglevel error \
  -f lavfi -i "anoisesrc=color=brown:sample_rate=44100:duration=0.06:amplitude=0.8" \
  -f lavfi -i "sine=frequency=2093:sample_rate=44100:duration=0.45" \
  -f lavfi -i "sine=frequency=2637:sample_rate=44100:duration=0.45" \
  -filter_complex "[0]highpass=f=600,afade=t=out:st=0.02:d=0.04,apad=pad_dur=0.02[clack];[1][2]amix=inputs=2:normalize=0,afade=t=in:d=0.004,afade=t=out:st=0.05:d=0.4,volume=0.35[bell];[clack][bell]concat=n=2:v=0:a=1,volume=0.8" \
  -ac 1 -c:a libvorbis -q:a 5 "$OUT/cash_register.ogg"
echo "wrote $OUT/cash_register.ogg"
