#!/bin/bash
# Compiles the ledger's Java classes to JavaScript with GWT. Usage: ./build.sh <gwt-dir> <ledger-src/main/java> <out-dir> [style]
set -e
GWT=$1; LEDGER=$2; OUT=$3; STYLE=${4:-OBFUSCATED}
HERE=$(cd "$(dirname "$0")" && pwd)
WORK=$(mktemp -d)
mkdir -p "$WORK/cp"
cp -r "$LEDGER"/com "$WORK/cp/"; rm -f "$WORK/cp/com/aravind/ledger/LedgerApplication.java"
cp -r "$HERE"/src/com "$WORK/cp/"; cp -r "$HERE"/jre/com "$WORK/cp/"
cp -r "$HERE"/stubs/org "$HERE"/stubs/jakarta "$WORK/cp/"
java -Xmx2g -cp "$WORK/cp:$GWT/gwt-user.jar:$GWT/gwt-dev.jar" com.google.gwt.dev.Compiler -sourceLevel 17 -style "$STYLE" -optimize 9 -failOnError -logLevel "${LOG:-INFO}" -war "$WORK/war" -workDir "$WORK/tmp" com.aravind.ledger.LedgerDemo
mkdir -p "$OUT"; cp "$WORK/war/ledger/ledger.nocache.js" "$OUT/ledger.js"
rm -rf "$WORK"
