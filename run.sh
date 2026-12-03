#!/bin/sh
# Compile and run the game.
set -e
cd "$(dirname "$0")"
rm -rf out
javac -d out $(find src -name "*.java")
java -cp out rpg.Main
