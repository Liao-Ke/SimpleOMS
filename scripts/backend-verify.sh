#!/usr/bin/env sh
set -eu

LOCAL_MAVEN="/home/Lsk/Jetbrains/apps/intellij-idea-ultimate/plugins/maven/lib/maven3/bin/mvn"
LOCAL_JAVA_HOME="/home/Lsk/.jdks/dragonwell-17.0.17"

if command -v mvn >/dev/null 2>&1; then
  MAVEN_BIN="mvn"
elif [ -x "$LOCAL_MAVEN" ]; then
  MAVEN_BIN="$LOCAL_MAVEN"
else
  echo "未找到 Maven，请安装 Maven 或将 mvn 加入 PATH。" >&2
  exit 127
fi

if [ -z "${JAVA_HOME:-}" ] && [ -d "$LOCAL_JAVA_HOME" ]; then
  export JAVA_HOME="$LOCAL_JAVA_HOME"
fi

exec "$MAVEN_BIN" -f backend/pom.xml -q verify
