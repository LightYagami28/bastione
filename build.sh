#!/usr/bin/env bash
# Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
# Uso: ./build.sh [build|test]   (default: build e test). Richiede JDK 25 (javac, jar, java).
set -Eeuo pipefail
cd "$(dirname "$0")"
rm -rf out
mkdir -p out/classes out/test
mapfile -t MAIN_SRC < <(find src/main/java -name '*.java')
javac --release 25 -Xlint:all -Werror -d out/classes "${MAIN_SRC[@]}"
cp -R src/main/resources/. out/classes/
printf 'Main-Class: bastione.Main\n' > out/manifest.txt
jar --create --file out/bastione.jar --manifest out/manifest.txt -C out/classes .
echo "Creato out/bastione.jar"
if [ "${1:-test}" != "build" ]; then
  mapfile -t TEST_SRC < <(find src/test/java -name '*.java')
  javac --release 25 -Xlint:all -Werror -cp out/classes -d out/test "${TEST_SRC[@]}"
  case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) sep=';' ;; *) sep=':' ;; esac
  java -cp "out/classes${sep}out/test" bastione.Prove
fi
