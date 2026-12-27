#!/bin/sh
set -eu
cd "$(dirname "$0")"

# This workspace can use its local Java installation.
if [ -d .tools/jdk21/Contents/Home ]; then
  export JAVA_HOME="$PWD/.tools/jdk21/Contents/Home"
  export PATH="$JAVA_HOME/bin:$PWD/.tools/maven/bin:$PATH"
  export MAVEN_OPTS="-Dmaven.repo.local=$PWD/.tools/maven-cache"
fi

(cd web && { [ -d node_modules ] || npm ci; } && npm run build)
mvn -q -DskipTests package
echo 'Open http://127.0.0.1:8174'
exec java -jar target/chargegrid-1.0.0.jar
