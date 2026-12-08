#!/bin/sh
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -d out src/fshesa/*.java && java -cp out fshesa.Main
