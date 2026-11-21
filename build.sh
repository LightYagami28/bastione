#!/usr/bin/env bash
# Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
# Uso: ./build.sh [build|test]   (default: build e test). Richiede JDK 25 (javac, jar, java).
set -Eeuo pipefail
cd "$(dirname "$0")"
rm -rf out
mkdir -p out/classes out/test
javac --release 25 -Xlint:all -Werror -d out/classes $(find src/main/java -name '*.java')
cp -R src/main/resources/. out/classes/
printf 'Main-Class: bastione.Main\n' > out/manifest.txt
jar --create --file out/bastione.jar --manifest out/manifest.txt -C out/classes .
echo "Creato out/bastione.jar"
if [ "${1:-test}" != "build" ]; then
  javac --release 25 -Xlint:all -Werror -cp out/classes -d out/test $(find src/test/java -name '*.java')
  case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) sep=';' ;; *) sep=':' ;; esac
  java -cp "out/classes${sep}out/test" bastione.Prove
fi
