#!/bin/sh
# TalkLens 컴파일 후 실행 (macOS / Linux). 사용법: ./run.sh [대화파일]   /   테스트: ./run.sh test
cd "$(dirname "$0")" || exit 1
rm -rf out
find src -name "*.java" > sources.txt
javac -encoding UTF-8 -d out @sources.txt || { echo "컴파일에 실패했습니다. JDK 17 이상이 설치되어 있는지 확인하세요."; exit 1; }
if [ "$1" = "test" ]; then
    java -cp out talklens.test.SelfTest
else
    java -cp out talklens.Main "$@"
fi
