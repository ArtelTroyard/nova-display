#!/usr/bin/env bash
# setup-server.sh <fabric|neoforge|forge> <mc>: installs a dedicated server for that loader in
# ./server, without Nova Display. Versions come from versions.json. Prints the start command to
# ./server-command.
set -euo pipefail
loader="$1"; mc="$2"
prop() { python3 -c "import json,sys;print(json.load(open('versions.json'))['versions'][sys.argv[1]].get(sys.argv[2],''))" "$mc" "$1"; }
fetch() { curl -fsSL --retry 3 --retry-all-errors "$@"; }
mkdir -p server/mods

case "$loader" in
  fabric)
    fl=$(prop fabric.loader.version); api=$(prop fabric.api.version)
    installer=$(fetch https://meta.fabricmc.net/v2/versions/installer | python3 -c "import json,sys;print([v for v in json.load(sys.stdin) if v['stable']][0]['version'])")
    echo "loader=$fl api=$api installer=$installer"
    fetch -o server/fabric-server.jar "https://meta.fabricmc.net/v2/versions/loader/$mc/$fl/$installer/server/jar"
    # The 1.18.2 jar on Fabric's Maven is a stub without the API modules (#107), and players install
    # the Modrinth file anyway, so take that one and keep Maven as the fallback.
    url=$(fetch "https://api.modrinth.com/v2/project/fabric-api/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%22$mc%22%5D" \
      | python3 -c "import json,sys;print(next((f['url'] for v in json.load(sys.stdin) if v['version_number']==sys.argv[1] for f in v['files'] if f['primary']),''))" "$api")
    if [ -z "$url" ]; then
      echo "::warning::fabric-api $api is not on Modrinth; using Fabric's Maven"
      url="https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$api/fabric-api-$api.jar"
    fi
    echo "Fabric API: $url"
    fetch -o server/mods/fabric-api.jar "$url"
    echo "java -Xmx2G -jar fabric-server.jar nogui" > server-command
    ;;
  neoforge)
    v=$(prop neoforge.version)
    fetch -o installer.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$v/neoforge-$v-installer.jar"
    (cd server && java -jar ../installer.jar --installServer)
    echo "bash run.sh nogui" > server-command
    ;;
  forge)
    v=$(prop forge.version)
    fetch -o installer.jar "https://maven.minecraftforge.net/net/minecraftforge/forge/$v/forge-$v-installer.jar"
    (cd server && java -jar ../installer.jar --installServer)
    echo "bash run.sh nogui" > server-command
    ;;
esac

echo "eula=true" > server/eula.txt
# 1.18.2 only knows the flat world type by its old name, and quietly makes a normal world otherwise.
flat='minecraft\:flat'; [ "$mc" = 1.18.2 ] && flat=flat
cat > server/server.properties <<EOF
online-mode=false
enforce-secure-profile=false
white-list=false
enforce-whitelist=false
level-type=$flat
generate-structures=false
spawn-protection=0
max-players=2
EOF
ls server server/mods
