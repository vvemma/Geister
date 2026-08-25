#!/usr/bin/env bash
# 가이스터 게임 빌드 + 실행 (Git Bash / Linux / macOS)
set -e
cd "$(dirname "$0")"

if ! command -v javac > /dev/null; then
    echo "[오류] javac 를 찾을 수 없습니다. JDK 17 이상을 설치하세요."
    exit 1
fi

mkdir -p out/classes
javac -encoding UTF-8 -d out/classes src/*.java
exec java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstdin.encoding=UTF-8 -cp out/classes geister.Main "$@"
