#!/usr/bin/bash
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAR_FILE="$SCRIPT_DIR/../../../build/libs/vs-lab3.jar"

# Parameters
NODE_ID="$1"
IP_TARGET="${2%%:*}"

if [ "$IP_TARGET" != "127.0.0.1" ]; then
    # REMOTE: scp to node and ssh
    scp "$JAR_FILE" "$IP_TARGET:/tmp/vs-lab3.jar"
    ssh "$IP_TARGET" "java -jar /tmp/vs-lab3.jar $NODE_ID"
else
    # LOCAL: Run Jar File
    java -jar "$JAR_FILE" "$NODE_ID"
fi