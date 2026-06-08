#!/bin/bash
MIRRORS=(
  "https://maven.aliyun.com/repository/google"
  "https://maven.aliyun.com/repository/public"
  "https://repo1.maven.org/maven2"
)

LOCAL="/workspace/local-maven"

# Missing artifacts to download
ARTIFACTS=(
  "io/netty/netty-buffer/4.1.93.Final/netty-buffer-4.1.93.Final"
  "io/netty/netty-transport/4.1.93.Final/netty-transport-4.1.93.Final"
  "io/netty/netty-codec/4.1.93.Final/netty-codec-4.1.93.Final"
  "io/netty/netty-handler/4.1.93.Final/netty-handler-4.1.93.Final"
  "io/netty/netty-codec-http/4.1.93.Final/netty-codec-http-4.1.93.Final"
  "io/netty/netty-codec-socks/4.1.93.Final/netty-codec-socks-4.1.93.Final"
  "io/netty/netty-transport-native-unix-common/4.1.93.Final/netty-transport-native-unix-common-4.1.93.Final"
  "io/netty/netty-handler-proxy/4.1.93.Final/netty-handler-proxy-4.1.93.Final"
  "io/netty/netty-common/4.1.93.Final/netty-common-4.1.93.Final"
  "io/netty/netty-resolver/4.1.93.Final/netty-resolver-4.1.93.Final"
  "com/google/dagger/dagger/2.28.3/dagger-2.28.3"
  "com/google/android/annotations/4.1.1.4/annotations-4.1.1.4"
  "com/google/code/findbugs/jsr305/3.0.2/jsr305-3.0.2"
  "com/google/auto/value/auto-value-annotations/1.6.2/auto-value-annotations-1.6.2"
  "com/google/errorprone/error_prone_annotations/2.18.0/error_prone_annotations-2.18.0"
  "org/slf4j/slf4j-api/1.7.30/slf4j-api-1.7.30"
  "org/codehaus/mojo/animal-sniffer-annotations/1.23/animal-sniffer-annotations-1.23"
  "org/bouncycastle/bcutil-jdk18on/1.77/bcutil-jdk18on-1.77"
  "com/android/support/support-core-ui/26.1.0/support-core-ui-26.1.0"
  "org/apache/commons/commons-compress/1.21/commons-compress-1.21"
  "org/apache/httpcomponents/httpcore/4.4.16/httpcore-4.4.16"
  "org/apache/httpcomponents/httpclient/4.5.14/httpclient-4.5.14"
  "com/google/jimfs/jimfs/1.1/jimfs-1.1"
  "com/sun/activation/javax.activation/1.2.0/javax.activation-1.2.0"
  "javax/annotation/javax.annotation-api/1.3.2/javax.annotation-api-1.3.2"
  "com/google/auto/value/auto-value/1.6.2/auto-value-1.6.2"
)

for artifact in "${ARTIFACTS[@]}"; do
  for ext in jar pom; do
    dest="$LOCAL/${artifact}.${ext}"
    if [ -f "$dest" ] && [ -s "$dest" ]; then
      echo "  EXISTS: ${artifact}.${ext}"
      continue
    fi
    for mirror in "${MIRRORS[@]}"; do
      url="${mirror}/${artifact}.${ext}"
      if curl -sSf --connect-timeout 15 --max-time 60 -o "$dest" "$url" 2>/dev/null; then
        echo "  OK: ${artifact}.${ext}"
        break
      else
        echo "  FAIL: ${artifact}.${ext} from $mirror"
      fi
    done
  done
done

echo "=== Missing artifact download complete ==="
