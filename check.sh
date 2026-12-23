#!/bin/bash
set -eu
mkdir -p build
javac -d build src/Stage.java test/*.java
java -cp build app.soundatlas.ruckus.Check
java -cp build app.soundatlas.ruckus.Behavior
