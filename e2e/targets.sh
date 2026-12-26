#!/usr/bin/env bash
# Prints the e2e targets for the CI matrix as a JSON array. Run from the repo root.
#   latest   newest version of each mod loader, oldest and newest server of each plugin
#   all      every version in versions.properties and every listed plugin server version
set -euo pipefail

mode="${1:?usage: targets.sh <latest|all>}"

mod_versions() {
  sed -n "s/^$1=//p" versions.properties | tr -d '\r' | tr ',' '\n'
}

# The versions each plugin is published for: gameVersions in gradle/<plugin>.gradle.
plugin_versions() {
  sed -n '/gameVersions = \[/,/\]/p' "gradle/$1.gradle" | grep -oE '[0-9]+(\.[0-9]+)+'
}

targets() {
  local loader versions
  for loader in fabric neoforge forge; do
    versions=$(mod_versions "$loader")
    [ "$mode" = all ] || versions=$(tail -n 1 <<<"$versions")
    sed "s/^/$loader-/" <<<"$versions"
  done
  for loader in paper bukkit; do
    versions=$(plugin_versions "$loader")
    [ "$mode" = all ] || versions=$(sed -n '1p;$p' <<<"$versions")
    sed "s/^/$loader-/" <<<"$versions"
  done
}

case "$mode" in latest | all) ;; *) echo "unknown mode: $mode" >&2; exit 1 ;; esac
list=$(targets)
echo "[$(sed 's/.*/"&"/' <<<"$list" | paste -sd, -)]"
