#!/usr/bin/env bash
# boot.sh <label> <command...>: starts the server in ./server, waits for Done,
# runs the console commands from $CONSOLE_CMDS (one per line), stops it, and
# fails on anything that indicates a broken mod.
set -uo pipefail
[ -d server ] || { echo "::error::no ./server directory"; exit 1; }
label="$1"; shift
log="$PWD/boot-$label.log"
cd server
rm -f console; mkfifo console
( "$@" < console > "$log" 2>&1; echo "EXIT=$?" >> "$log" ) &
exec 3>console
for _ in $(seq 1 600); do
  grep -q 'Done (' "$log" && break
  grep -q '^EXIT=' "$log" && break
  sleep 1
done
if ! grep -q 'Done (' "$log"; then
  echo "::error::[$label] server never reached Done"
  tail -n 150 "$log"; exit 1
fi
while IFS= read -r cmd; do
  [ -z "$cmd" ] && continue
  echo "$cmd" >&3; sleep 4
done <<< "${CONSOLE_CMDS:-}"
echo "stop" >&3
for _ in $(seq 1 120); do grep -q '^EXIT=' "$log" && break; sleep 1; done
exec 3>&-
cd ..

fail=0
if grep -nE 'FAILED during APPLY|was not applied|InvalidMixinException|MixinApplyError|Mixin apply for mod .* failed' "$log"; then
  echo "::error::[$label] mixin failures"; fail=1
fi
if grep -nE 'Exception in server tick loop|Failed to start the minecraft server|Crash report saved|Encountered an unexpected exception' "$log"; then
  echo "::error::[$label] server crashed"; fail=1
fi
# Paper before 1.20.5 (Bukkit's own command map) answers an unknown command with its own message.
if grep -nE 'Unknown or incomplete command|Unknown command\. Type "/help" for help' "$log"; then
  echo "::error::[$label] a /display command was not registered"; fail=1
fi
# Fabric/NeoForge log "[thread/ERROR]", Paper/Folia log "[hh:mm:ss ERROR]". Forge shortens logger
# names, so com.dreamdisplays shows up there as "co.dr.".
if grep -nE '[/ ](ERROR|FATAL)\]' "$log" | grep -iE 'dreamdisplays|DreamDisplays|Nova Display|com\.dreamdisplays|\[co\.dr\.'; then
  echo "::error::[$label] Dream Displays logged errors"; fail=1
fi
# Any stack trace running through our code -- on Folia this is how a wrong-thread access shows up.
if grep -nE '^[[:space:]]+at com\.dreamdisplays\.' "$log"; then
  echo "::error::[$label] an exception was thrown through Dream Displays code"; fail=1
fi
# Paper plugins (paper-plugin.yml) that fail to load are reported as "Error loading plugin: ... failed to load!".
# -A prints the cause that follows the message.
if grep -nE -A25 'is not marked as supporting Folia|Could not load plugin|Error occurred while enabling|Error loading plugin' "$log"; then
  echo "::error::[$label] the plugin did not load"; fail=1
fi
echo "--- [$label] all ERROR/WARN lines (for review) ---"
grep -nE '[/ ](ERROR|WARN|FATAL)\]' "$log" | head -n 200 || true
echo "--- [$label] Dream Displays lines ---"
grep -niE 'dreamdisplays|dream displays|nova display|\[co\.dr\.|\[D \||^D \|' "$log" | head -n 200 || true
exit $fail
