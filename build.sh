#!/bin/sh
set -eu
cd "$(dirname "$0")"
lib=libs/heroes_task_lib-1.0-SNAPSHOT.jar
mkdir -p build
out=$(mktemp -d build/offline-XXXXXX)
javac --release 17 -encoding UTF-8 -Xlint:all -cp "$lib" -d "$out/classes" src/programs/*.java
jar --create --file "$out/plugin.jar" -C "$out/classes" .
javac --release 17 -encoding UTF-8 -Xlint:all -cp "$lib:$out/plugin.jar" -d "$out/tests" test/programs/*.java
java -cp "$lib:$out/plugin.jar:$out/tests" programs.AlgorithmTests
cp "$out/plugin.jar" heroes-student-task.jar
echo "Built heroes-student-task.jar"
