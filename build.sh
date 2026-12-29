#!/bin/sh
# Builds dist/sagetv-external-renderer.jar.
#
#   SAGE_JAR=/path/to/Sage.jar JNA_JAR=/path/to/jna-5.x.jar ./build.sh
#
# Sage.jar is in the SageTV install folder. JNA 5.x is available from Maven Central.
# Needs a JDK (8 or newer). The jar targets Java 8, which is what SageTV runs on.
set -e
: "${SAGE_JAR:?set SAGE_JAR to the path of SageTV's Sage.jar}"
: "${JNA_JAR:?set JNA_JAR to the path of jna-5.x.jar}"
VERSION="${VERSION:-0.3.0-rc1}"

rm -rf build dist
mkdir -p build/classes dist
javac --release 8 -Xlint:all -cp "$SAGE_JAR:$JNA_JAR" -d build/classes src/externalrenderer/*.java
printf 'Manifest-Version: 1.0\nImplementation-Title: sagetv-external-renderer\nImplementation-Version: %s\n' "$VERSION" > build/MANIFEST.MF
jar cfm dist/sagetv-external-renderer.jar build/MANIFEST.MF -C build/classes .
echo "Built dist/sagetv-external-renderer.jar ($VERSION)"
