#!/usr/bin/env bash
# Compila Tessera (Java 8) y arma dist/tessera-<version>.jar. Uso: ./build.sh [--demo | --test]
#   --demo   ademas compila y abre el Showcase
#   --test   ademas corre las pruebas de humo (sin ventanas)
set -euo pipefail
cd "$(dirname "$0")"

# En Windows el PATH a veces solo trae java y javac (carpeta "javapath") y no jar: se usa el JDK de JAVA_HOME
if ! command -v jar >/dev/null 2>&1 && [ -n "${JAVA_HOME:-}" ]; then
  JDK_HOME=$JAVA_HOME
  if command -v cygpath >/dev/null 2>&1; then JDK_HOME=$(cygpath -u "$JAVA_HOME"); fi
  if [ -d "$JDK_HOME/bin" ]; then PATH="$JDK_HOME/bin:$PATH"; fi
fi
if ! command -v jar >/dev/null 2>&1; then
  echo "Falta 'jar': hace falta un JDK completo (no solo el JRE) en el PATH, o JAVA_HOME apuntando a el." >&2
  exit 1
fi

VERSION=$(sed -n 's#.*<version>\(.*\)</version>.*#\1#p' pom.xml | head -1)
ls lib/*.jar >/dev/null 2>&1 || scripts/fetch-libs.sh

# javac de Windows (tambien desde Git Bash) separa el classpath con ';'
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=';' ;; *) SEP=':' ;; esac
CP=$(ls lib/*.jar | tr '\n' "$SEP")

rm -rf build dist && mkdir -p build/classes dist
find src/main/java -name '*.java' > build/sources.txt
javac --release 8 -encoding UTF-8 -Xlint:-options -cp "$CP" -d build/classes @build/sources.txt
cp -r src/main/resources/. build/classes/
# Nombre de modulo fijo (JPMS): no depende del nombre del .jar. Mantener igual en pom.xml y build.ps1
printf 'Automatic-Module-Name: tessera\n' > build/manifest.txt
jar cfm "dist/tessera-$VERSION.jar" build/manifest.txt -C build/classes .
echo "dist/tessera-$VERSION.jar"

if [ "${1:-}" = "--demo" ]; then
  mkdir -p build/demo
  javac --release 8 -encoding UTF-8 -Xlint:-options -cp "build/classes$SEP$CP" -d build/demo $(find src/demo/java -name '*.java')
  java -cp "build/demo${SEP}build/classes$SEP$CP" tessera.demo.Showcase
fi

if [ "${1:-}" = "--test" ]; then
  mkdir -p build/test
  javac --release 8 -encoding UTF-8 -Xlint:-options -cp "build/classes$SEP$CP" -d build/test $(find src/test/java -name '*.java')
  java -Djava.awt.headless=true -cp "build/test${SEP}build/classes$SEP$CP" tessera.test.SmokeTests
fi
