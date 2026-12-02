#!/usr/bin/env bash
# Build (nếu chưa có jar) rồi chạy ứng dụng
cd "$(dirname "$0")"
[ -f target/quan-an-manager.jar ] || mvn -q clean package
java -jar target/quan-an-manager.jar
