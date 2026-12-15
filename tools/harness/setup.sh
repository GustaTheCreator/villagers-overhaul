#!/bin/sh
# usage: setup.sh <loader> <mc-version>   -- run once per loader+version
# Builds the image (once), prepares the login volume, downloads the game files, and, with LOGIN=1, logs in (first time only).
# JAVA=17 (or 8) picks the JRE for older Minecraft; the image is then tagged mc-test:j17.
export MSYS_NO_PATHCONV=1
set -e
H=$(dirname "$0")
J=${JAVA-21}
if [ "$J" = 21 ]; then export IMG=mc-test; else export IMG=mc-test:j$J; fi
docker image inspect "$IMG" >/dev/null 2>&1 || docker build --build-arg JAVA="$J" -t "$IMG" "$H"
sh "$H/up.sh" mc-setup base
trap 'docker rm -fv mc-setup >/dev/null' EXIT
docker exec mc-setup headlessmc config set hmc.files.game /root/game
docker exec mc-setup headlessmc config set hmc.files.game-for-each-version false
docker exec mc-setup headlessmc config set hmc.jline.enabled false
docker exec mc-setup headlessmc launch --dry-run "$1" "$2"
if [ -n "$LOGIN" ]; then   # first time only: LOGIN=1 sh setup.sh ...
  echo "Log in with a Microsoft account (token stays in volume hmc-data):"
  docker exec -it mc-setup headlessmc account login
fi
