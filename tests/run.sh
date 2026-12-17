#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
case "${1:-}" in
    ""|client|theme|cef) ;;
    *) echo "Usage: bash tests/run.sh [client|theme|cef]" >&2; exit 2 ;;
esac
bash build.sh
if [[ -f ../refs/hontun-1.1.0-26.3.jar ]]; then bash tests/hontun-pipeline.sh; fi
bash tests/addons.sh core
for mode in vanilla numby meteorist-old meteorist both; do
    echo "Running Fabric with $mode"
    bash tests/rpc.sh "$mode"
done
if [[ $# -gt 0 ]]; then bash tests/client.sh both "$1"; fi
