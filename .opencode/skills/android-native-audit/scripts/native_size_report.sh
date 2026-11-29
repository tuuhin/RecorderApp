#!/usr/bin/env bash
# Measures every .so this project ships: in-repo CMake modules, third-party
# native libraries merged into the APK, and the totals per ABI.
#
# Read-only. Never invokes Gradle unless --build is passed.
#
# Usage:
#   scripts/native_size_report.sh                       # markdown to stdout
#   scripts/native_size_report.sh --out report.md
#   scripts/native_size_report.sh --build               # build first, then measure
#   scripts/native_size_report.sh --baseline base.tsv   # diff against a snapshot
#   scripts/native_size_report.sh --write-baseline base.tsv
#   scripts/native_size_report.sh --apk path/app.apk --abi arm64-v8a
#   scripts/native_size_report.sh --json

set -euo pipefail

SCRIPT_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
ROOT=$(cd "$SCRIPT_DIR/../../../.." && pwd)

OUT=""
APK=""
ABI_FILTER=""
DO_BUILD=0
JSON_MODE=0
BASELINE=""
WRITE_BASELINE=""
REGRESSION_PCT=5

while [ $# -gt 0 ]; do
  case "$1" in
    --root) ROOT=$2; shift 2 ;;
    --out) OUT=$2; shift 2 ;;
    --apk) APK=$2; shift 2 ;;
    --abi) ABI_FILTER=$2; shift 2 ;;
    --build) DO_BUILD=1; shift ;;
    --json) JSON_MODE=1; shift ;;
    --baseline) BASELINE=$2; shift 2 ;;
    --write-baseline) WRITE_BASELINE=$2; shift 2 ;;
    --regression-pct) REGRESSION_PCT=$2; shift 2 ;;
    -h|--help) awk 'NR > 1 && /^set -/ {exit} NR > 1' "${BASH_SOURCE[0]}"; exit 0 ;;
    *) echo "unknown argument: $1" >&2; exit 2 ;;
  esac
done

cd "$ROOT"

# ---------------------------------------------------------------- NDK tooling
pinned_ndk() {
  [ -f gradle/libs.versions.toml ] || return 0
  awk -F'"' '/^android-ndk[[:space:]]*=/ {print $2; exit}' gradle/libs.versions.toml
}

find_ndk() {
  if [ -n "${ANDROID_NDK_ROOT:-}" ]; then echo "$ANDROID_NDK_ROOT"; return; fi
  if [ -n "${ANDROID_NDK_HOME:-}" ]; then echo "$ANDROID_NDK_HOME"; return; fi
  local sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
  if [ -z "$sdk" ] && [ -f local.properties ]; then
    sdk=$(awk -F'=' '/^sdk\.dir/ {print $2; exit}' local.properties)
  fi
  [ -n "$sdk" ] || sdk="$HOME/Library/Android/sdk"
  local pin; pin=$(pinned_ndk)
  if [ -n "$pin" ] && [ -d "$sdk/ndk/$pin" ]; then echo "$sdk/ndk/$pin"; return; fi
  ls -d "$sdk"/ndk/* 2>/dev/null | sort -V | tail -1
}

NDK=$(find_ndk || true)
NDK_BIN=""
if [ -n "$NDK" ]; then
  for host in darwin-x86_64 darwin-arm64 linux-x86_64; do
    [ -x "$NDK/toolchains/llvm/prebuilt/$host/bin/llvm-readelf" ] && NDK_BIN="$NDK/toolchains/llvm/prebuilt/$host/bin" && break
  done
fi

have() { [ -x "$NDK_BIN/$1" ]; }

# ------------------------------------------------------------------- helpers
fbytes() { wc -c < "$1" | tr -d ' '; }

human() {
  awk -v b="$1" 'BEGIN {
    sign = (b < 0) ? "-" : "";
    if (b < 0) b = -b;
    if (b >= 1048576) printf "%s%.2f MB", sign, b / 1048576;
    else if (b >= 1024) printf "%s%.0f KB", sign, b / 1024;
    else printf "%s%d B", sign, b;
  }'
}

pct() { awk -v a="$1" -v b="$2" 'BEGIN { if (b == 0) print "0.0"; else printf "%.1f", (a * 100) / b }'; }

json_str() { printf '%s' "$1" | sed 's/\\/\\\\/g; s/"/\\"/g'; }

# min LOAD alignment of a .so, in hex; empty when llvm-readelf is unavailable
load_align() {
  have llvm-readelf || return 0
  "$NDK_BIN/llvm-readelf" -lW "$1" 2>/dev/null |
    awk '/^[[:space:]]*LOAD/ {print $NF}' |
    sort -u | sort -n | head -1
}

align_ok() { # $1 = align hex, 16 KB gate
  case "$1" in
    0x4000|0x8000|0x10000|0x20000) echo "yes" ;;
    "") echo "n/a" ;;
    *) echo "NO" ;;
  esac
}

debug_bytes() {
  have llvm-size || { echo 0; return; }
  "$NDK_BIN/llvm-size" -A "$1" 2>/dev/null |
    awk '$1 ~ /^\.debug/ {s += $2} END {printf "%d", s + 0}'
}

exports() {
  have llvm-nm || { echo "n/a"; return; }
  "$NDK_BIN/llvm-nm" -D --defined-only "$1" 2>/dev/null | wc -l | tr -d ' '
}

jni_exports() {
  have llvm-nm || { echo "n/a"; return; }
  "$NDK_BIN/llvm-nm" -D --defined-only "$1" 2>/dev/null | grep -c ' Java_' | tr -d ' '
}

# ------------------------------------------------------------- module lookup
# A module owns native code when it ships a CMakeLists (or a jniLibs folder).
modules() {
  find . -maxdepth 6 -path ./.git -prune -o \
    \( -path "*/src/main/cpp/CMakeLists.txt" -o -path "*/src/main/jniLibs" -o -path "*/src/*/jniLibs" \) -print 2>/dev/null |
    sed -e 's|^\./||' -e 's|/src/.*$||' |
    sort -u
}

gradle_path() { echo ":$1" | sed 's|/|:|g'; }

libs_for() { # $1 module dir, $2 build type
  local base="$1/build/intermediates"
  if [ -d "$base/stripped_native_libs/$2" ]; then
    echo "$base/stripped_native_libs/$2"
  elif [ -d "$base/merged_native_libs/$2" ]; then
    echo "$base/merged_native_libs/$2"
  elif [ -d "$base/merged_native_libs" ]; then
    echo "$base/merged_native_libs"
  fi
}

abi_of() { # prints ABIs present for a module's release libs
  local dir="$1"
  [ -n "$dir" ] || return 0
  find "$dir" -mindepth 3 -maxdepth 4 -type d -path "*/out/lib/*" 2>/dev/null |
    sed 's|.*/lib/||' | sort -u
}

# ------------------------------------------------------------------- collect
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

: > "$TMP/modules.tsv"   # module, lib, abi, stripped, merged, exports, jni, align
: > "$TMP/apk.tsv"       # abi, lib, bytes, method
: > "$TMP/meta.tsv"

if [ "$DO_BUILD" -eq 1 ]; then
  echo "building release native libs..." >&2
  tasks=$(
    for m in $(modules); do
      echo "$(gradle_path "$m"):mergeReleaseNativeLibs"
    done
    echo ":app:assembleRelease"
  )
  echo "$tasks" | sort -u | tr '\n' ' ' >&2
  echo >&2
  echo "$tasks" | sort -u | xargs ./gradlew --quiet
fi

for m in $(modules); do
  gp=$(gradle_path "$m")
  stamp=""
  stripped_dir=$(ls -d "$m"/build/intermediates/stripped_native_libs/*/ 2>/dev/null | head -1)
  merged_dir=$(ls -d "$m"/build/intermediates/merged_native_libs/*/ 2>/dev/null | head -1)

  merged_so=$(find "$merged_dir" -name '*.so' 2>/dev/null | head -1)
  if [ -n "$merged_so" ]; then
    stamp=$(date -r "$merged_so" '+%Y-%m-%d %H:%M' 2>/dev/null || echo "?")
  else
    stamp="not built"
  fi
  echo -e "$gp\t$stamp" >> "$TMP/meta.tsv"

  for abi in $(abi_of "$merged_dir"); do
    [ -n "$ABI_FILTER" ] && [ "$abi" != "$ABI_FILTER" ] && continue
    for so in $(find "$merged_dir" -path "*/lib/$abi/*.so" 2>/dev/null | sort); do
      name=$(basename "$so")
      stripped_so=$(find "$stripped_dir" -path "*/lib/$abi/$name" 2>/dev/null | head -1)
      [ -n "$stripped_so" ] || stripped_so="$so"
      sb=$(fbytes "$stripped_so")
      mb=$(fbytes "$so")
      al=$(load_align "$stripped_so")
      printf '%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\n' \
        "$gp" "$name" "$abi" "$sb" "$mb" "$(exports "$stripped_so")" "$(jni_exports "$stripped_so")" "$al" >> "$TMP/modules.tsv"
    done
  done
done

# ------------------------------------------------------------------- APK/AAB
[ -n "$APK" ] || APK=$(ls app/build/outputs/apk/release/*.apk 2>/dev/null | head -1 || true)

APK_BYTES=0
if [ -n "$APK" ] && [ -f "$APK" ]; then
  APK_BYTES=$(fbytes "$APK")
  unzip -lv "$APK" 2>/dev/null | awk 'NF && $8 ~ /^lib\/.*\.so$/ {print $8, $1, $2}' |
    while read -r path bytes method; do
      abi=$(echo "$path" | cut -d/ -f2)
      [ -n "$ABI_FILTER" ] && [ "$abi" != "$ABI_FILTER" ] && continue
      printf '%s\t%s\t%s\t%s\n' "$abi" "$(basename "$path")" "$bytes" "$method" >> "$TMP/apk.tsv"
    done
fi

# ---------------------------------------------------------------- rendering
native_total=$(awk -F'\t' '{s += $3} END {printf "%d", s + 0}' "$TMP/apk.tsv")
module_lib_bytes=$(awk -F'\t' '{s += $4} END {printf "%d", s + 0}' "$TMP/modules.tsv")

if [ "$JSON_MODE" -eq 1 ]; then
  out=-
  {
    printf '{"root":"%s","ndk":"%s","apk":"%s","apkBytes":%s,"nativeBytes":%s,"moduleLibBytes":%s,' \
      "$(json_str "$ROOT")" "$(json_str "${NDK:-}")" "$(json_str "${APK:-}")" \
      "${APK_BYTES:-0}" "${native_total:-0}" "${module_lib_bytes:-0}"
    printf '"modules":['
    first=1
    while IFS=$'\t' read -r mod lib abi sb mb ex jn al; do
      [ $first -eq 1 ] || printf ','
      first=0
      printf '{"module":"%s","lib":"%s","abi":"%s","stripped":%s,"preStrip":%s,"exports":%s,"jniExports":%s,"loadAlign":"%s"}' \
        "$(json_str "$mod")" "$(json_str "$lib")" "$(json_str "$abi")" "$sb" "$mb" "${ex:-0}" "${jn:-0}" "${al:-}"
    done < "$TMP/modules.tsv"
    printf '],"apkLibs":['
    first=1
    while IFS=$'\t' read -r abi lib bytes method; do
      [ $first -eq 1 ] || printf ','
      first=0
      printf '{"abi":"%s","lib":"%s","bytes":%s,"method":"%s"}' \
        "$(json_str "$abi")" "$(json_str "$lib")" "$bytes" "$(json_str "$method")"
    done < "$TMP/apk.tsv"
    printf ']}'
  } > "$TMP/report.json"
  if [ -n "$OUT" ]; then cp "$TMP/report.json" "$OUT"; else cat "$TMP/report.json"; fi
  echo
  exit 0
fi

render() {
  echo "# Native size report"
  echo
  echo "Generated: $(date '+%Y-%m-%d %H:%M')  "
  echo "Root: \`$ROOT\`  "
  echo "NDK: \`${NDK:-not found}\`"
  echo

  if [ "$native_total" -gt 0 ]; then
    abi_count=$(cut -f1 "$TMP/apk.tsv" | sort -u | wc -l | tr -d ' ')
    echo "## Headline"
    echo
    echo "| Metric | Value |"
    echo "|---|---|"
    echo "| APK | \`$(basename "$APK")\` — $(human "$APK_BYTES") |"
    scope=""
    [ -n "$ABI_FILTER" ] && scope=" (filtered to $ABI_FILTER)"
    echo "| Native bytes in APK$scope | $(human "$native_total") ($(pct "$native_total" "$APK_BYTES")% of APK) |"
    echo "| ABIs shipped | $abi_count |"
    echo "| In-repo native libs (stripped) | $(human "$module_lib_bytes") |"
    echo "| In-repo native libs (pre-strip) | $(human "$(awk -F'\t' '{s += $5} END {printf "%d", s + 0}' "$TMP/modules.tsv")") — debug symbols removed at strip |"
    echo
  fi

  echo "## Modules with native code"
  echo
  echo "| Module | Last native build |"
  echo "|---|---|"
  while IFS=$'\t' read -r gp stamp; do
    echo "| \`$gp\` | $stamp |"
  done < "$TMP/meta.tsv"
  echo

  if [ -s "$TMP/modules.tsv" ]; then
    echo "## Per-module sizes (stripped vs pre-strip)"
    echo
    echo "| Module | Library | ABI | Stripped | Pre-strip | Debug % | Exports | JNI | 16 KB |"
    echo "|---|---|---|---|---|---|---|---|---|"
    while IFS=$'\t' read -r mod lib abi sb mb ex jn al; do
      dbg=$(awk -v a="$sb" -v b="$mb" 'BEGIN { if (b == 0) printf "0.0"; else printf "%.0f", ((b - a) * 100) / b }')
      echo "| \`$mod\` | $lib | $abi | $(human "$sb") | $(human "$mb") | ${dbg}% | $ex | $jn | $(align_ok "$al") |"
    done < "$TMP/modules.tsv"
    echo
    echo "Per-ABI totals for in-repo libs:"
    echo
    echo "| ABI | Stripped | Pre-strip | Libraries |"
    echo "|---|---|---|---|"
    awk -F'\t' '{k = $3; s[k] += $4; m[k] += $5; n[k] += 1} END {for (k in s) printf "%s\t%d\t%d\t%d\n", k, s[k], m[k], n[k]}' "$TMP/modules.tsv" |
      sort | while IFS=$'\t' read -r abi s m n; do
        echo "| $abi | $(human "$s") | $(human "$m") | $n |"
      done
    echo
  else
    echo "## Per-module sizes"
    echo
    echo "No native build outputs found. Run with \`--build\`, or:"
    echo
    echo '```bash'
    echo "./gradlew :app:assembleRelease"
    echo '```'
    echo
  fi

  if [ -s "$TMP/apk.tsv" ]; then
    echo "## Shipped .so files (from APK)"
    echo
    echo "| ABI | Library | Size | Packaging |"
    echo "|---|---|---|---|"
    while IFS=$'\t' read -r abi lib bytes method; do
      echo "| $abi | $lib | $(human "$bytes") | $method |"
    done < <(sort -t$'\t' -k1,1 -k3,3nr "$TMP/apk.tsv")
    echo
    echo "Per-ABI native total:"
    echo
    echo "| ABI | Native bytes |"
    echo "|---|---|"
    awk -F'\t' '{s[$1] += $3} END {for (k in s) printf "%s\t%d\n", k, s[k]}' "$TMP/apk.tsv" | sort |
      while IFS=$'\t' read -r abi s; do echo "| $abi | $(human "$s") |"; done
    echo
  fi

  if [ -s "$TMP/delta.md" ]; then
    cat "$TMP/delta.md"
  fi
}

if [ -n "$BASELINE" ] && [ -f "$BASELINE" ]; then
  {
    echo "## Delta vs baseline (\`$BASELINE\`)"
    echo
    echo "| Module | Library | ABI | Baseline | Now | Delta |"
    echo "|---|---|---|---|---|---|"
    awk -F'\t' -v reg="$REGRESSION_PCT" '
      NR == FNR { old[$1 "\t" $2 "\t" $3] = $4; next }
      {
        key = $1 "\t" $2 "\t" $3
        prev = (key in old) ? old[key] + 0 : 0
        d = $4 - prev
        p = (prev > 0) ? (d * 100) / prev : 0
        flag = (prev > 0 && p > reg) ? " **REGRESSION**" : ""
        printf "%s\t%s\t%s\t%d\t%d\t%d\t%s\n", $1, $2, $3, prev, $4, d, flag
      }
    ' "$BASELINE" "$TMP/modules.tsv" |
      while IFS=$'\t' read -r mod lib abi prev now d flag; do
        echo "| \`$mod\` | $lib | $abi | $(human "$prev") | $(human "$now") | $(human "$d")$flag |"
      done
    echo
  } > "$TMP/delta.md"
fi

: > "$TMP/snapshot.tsv"
while IFS=$'\t' read -r mod lib abi sb mb ex jn al; do
  printf '%s\t%s\t%s\t%s\n' "$mod" "$lib" "$abi" "$sb" >> "$TMP/snapshot.tsv"
done < "$TMP/modules.tsv"

if [ -n "$WRITE_BASELINE" ]; then
  mkdir -p "$(dirname "$WRITE_BASELINE")"
  {
    printf '# android-native-audit baseline: module<TAB>lib<TAB>abi<TAB>stripped-bytes\n'
    printf '# generated %s\n' "$(date '+%Y-%m-%d %H:%M')"
    cat "$TMP/snapshot.tsv"
  } > "$WRITE_BASELINE"
  echo "baseline written: $WRITE_BASELINE" >&2
fi

if [ -n "$OUT" ]; then
  mkdir -p "$(dirname "$OUT")"
  render > "$OUT"
  echo "report written: $OUT" >&2
else
  render
fi
