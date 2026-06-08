#!/bin/bash
LOCAL="/workspace/local-maven"

# Missing artifacts - download from Maven Central via tmp
ARTIFACTS=(
  "io/netty/netty-buffer/4.1.93.Final/netty-buffer-4.1.93.Final"
  "io/netty/netty-transport/4.1.93.Final/netty-transport-4.1.93.Final"
  "io/netty/netty-codec/4.1.93.Final/netty-codec-4.1.93.Final"
  "io/netty/netty-handler/4.1.93.Final/netty-handler-4.1.93.Final"
  "io/netty/netty-codec-http/4.1.93.Final/netty-codec-http-4.1.93.Final"
  "io/netty/netty-codec-socks/4.1.93.Final/netty-codec-socks-4.1.93.Final"
  "io/netty/netty-common/4.1.93.Final/netty-common-4.1.93.Final"
  "io/netty/netty-resolver/4.1.93.Final/netty-resolver-4.1.93.Final"
  "org/bouncycastle/bcutil-jdk18on/1.77/bcutil-jdk18on-1.77"
)

for artifact in "${ARTIFACTS[@]}"; do
  DIR=$(dirname "$artifact")
  BASENAME=$(basename "$artifact")
  
  for ext in jar pom; do
    dest="$LOCAL/$DIR/$BASENAME.$ext"
    if [ -f "$dest" ] && [ -s "$dest" ]; then
      echo "EXISTS: $artifact.$ext"
      continue
    fi
    mkdir -p "$LOCAL/$DIR"
    url="https://repo1.maven.org/maven2/$artifact.$ext"
    tmpfile="/tmp/maven_${BASENAME}.${ext}"
    if curl -sSf --connect-timeout 30 --max-time 120 -o "$tmpfile" "$url" 2>/dev/null; then
      cp "$tmpfile" "$dest"
      echo "OK: $artifact.$ext ($(du -h "$dest" | cut -f1))"
    else
      echo "FAIL: $artifact.$ext"
    fi
    rm -f "$tmpfile"
  done
done

echo "=== Done ==="
