#!/usr/bin/env bash
set -euo pipefail

jar_path="${1:-target/MoBoxGame-DeathSwap.jar}"
if [[ ! -f "$jar_path" ]]; then
  echo "JAR not found: $jar_path" >&2
  exit 1
fi

entries="$(jar tf "$jar_path")"
grep -qx 'plugin.yml' <<<"$entries"
grep -qx 'moboxgame/deathswap/config.yml' <<<"$entries"
grep -qx 'moboxgame/deathswap/messages.yml' <<<"$entries"
if grep -q '^org/bukkit/' <<<"$entries"; then
  echo "Spigot API must not be shaded into the plugin JAR" >&2
  exit 1
fi
if grep -q '^org/yaml/snakeyaml/' <<<"$entries"; then
  echo "SnakeYAML must be provided by the relocated shared Lib" >&2
  exit 1
fi
if grep -q '^org/moboxmc/MoBoxGame/Lib/' <<<"$entries"; then
  echo "MoBoxGame-Lib must be provided by the shared plugin, not shaded" >&2
  exit 1
fi
if grep -q '^org/moboxmc/MoBoxGame/Level/' <<<"$entries"; then
  echo "MoBoxGame-Level API must not be shaded into the plugin JAR" >&2
  exit 1
fi
if grep -q '^org/moboxmc/MoBoxGame/VIP/' <<<"$entries"; then
  echo "MoBoxGame-VIP API must not be shaded into the plugin JAR" >&2
  exit 1
fi

tmp_dir="$(mktemp -d)"
trap 'rm -rf "$tmp_dir"' EXIT
unzip -q "$jar_path" -d "$tmp_dir"
count=0
while IFS= read -r -d '' class_file; do
  major="$(javap -verbose "$class_file" | awk '/major version/ {print $3; exit}')"
  if [[ -z "$major" || "$major" -gt 52 ]]; then
    echo "Invalid Java 8 bytecode: $class_file major=$major" >&2
    exit 1
  fi
  count=$((count + 1))
done < <(find "$tmp_dir" -name '*.class' -print0)
if [[ "$count" -eq 0 ]]; then
  echo "No class files found in JAR" >&2
  exit 1
fi
echo "JAR compatibility check passed: $count classes, Java 8 bytecode, no shared dependency classes"