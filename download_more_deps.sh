#!/bin/bash
# Download ALL missing dependencies from Maven Central

LOCAL="/workspace/local-maven"
MISSING=(
  "org/jvnet/staxex/stax-ex/1.8.1/stax-ex-1.8.1"
  "com/sun/xml/fastinfoset/FastInfoset/1.2.16/FastInfoset-1.2.16"
  "org/codehaus/mojo/animal-sniffer-parent/1.23/animal-sniffer-parent-1.23"
  "org/codehaus/mojo/mojo-parent/74/mojo-parent-74"
  "org/junit/junit-bom/5.9.2/junit-bom-5.9.2"
  "org/codehaus/mojo/animal-sniffer-annotations/1.23/animal-sniffer-annotations-1.23"
  "org/glassfish/jaxb/txw2/2.3.2/txw2-2.3.2"
  "com/sun/istack/istack-commons-runtime/3.0.8/istack-commons-runtime-3.0.8"
  "org/jetbrains/kotlin/kotlin-stdlib-jdk8/1.9.20/kotlin-stdlib-jdk8-1.9.20"
  "org/jetbrains/kotlin/kotlin-stdlib-jdk7/1.9.20/kotlin-stdlib-jdk7-1.9.20"
  "org/glassfish/jaxb/jaxb-runtime/2.3.2/jaxb-runtime-2.3.2"
  "jakarta/xml/bind/jakarta.xml.bind-api/2.3.2/jakarta.xml.bind-api-2.3.2"
  "jakarta/activation/jakarta.activation-api/1.2.1/jakarta.activation-api-1.2.1"
  "com/google/devtools/ksp/symbol-processing-api/2.0.21-1.0.28/symbol-processing-api-2.0.21-1.0.28"
  "com/google/devtools/ksp/symbol-processing-gradle-plugin/2.0.21-1.0.28/symbol-processing-gradle-plugin-2.0.21-1.0.28"
  "com/google/devtools/ksp/symbol-processing-common-deps/2.0.21-1.0.28/symbol-processing-common-deps-2.0.21-1.0.28"
  "com/google/devtools/ksp/symbol-processing-aa-embeddable/2.0.21-1.0.28/symbol-processing-aa-embeddable-2.0.21-1.0.28"
  "org/jetbrains/kotlin/kotlin-compiler-embeddable/2.0.21/kotlin-compiler-embeddable-2.0.21"
  "org/jetbrains/kotlin/kotlin-compiler-runner/2.0.21/kotlin-compiler-runner-2.0.21"
  "org/jetbrains/kotlin/kotlin-build-tools-api/2.0.21/kotlin-build-tools-api-2.0.21"
  "org/jetbrains/kotlin/kotlin-build-common/2.0.21/kotlin-build-common-2.0.21"
  "org/jetbrains/kotlin/kotlin-daemon-client/2.0.21/kotlin-daemon-client-2.0.21"
  "org/jetbrains/kotlin/kotlin-reflect/1.6.10/kotlin-reflect-1.6.10"
  "org/jetbrains/kotlin/kotlin-scripting-jvm/2.0.21/kotlin-scripting-jvm-2.0.21"
  "org/jetbrains/kotlin/kotlin-scripting-compiler-embeddable/2.0.21/kotlin-scripting-compiler-embeddable-2.0.21"
  "org/jetbrains/kotlin/kotlin-scripting-compiler-impl-embeddable/2.0.21/kotlin-scripting-compiler-impl-embeddable-2.0.21"
  "org/jetbrains/kotlinx/kotlinx-coroutines-core-jvm/1.5.0/kotlinx-coroutines-core-jvm-1.5.0"
)

for artifact in "${MISSING[@]}"; do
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
    tmpfile="/tmp/mv_$(echo $BASENAME.$ext | tr '/' '_')"
    if curl -sSf --connect-timeout 30 --max-time 120 -o "$tmpfile" "$url" 2>/dev/null; then
      cp "$tmpfile" "$dest"
      echo "OK: $artifact.$ext"
    else
      echo "FAIL: $artifact.$ext"
    fi
    rm -f "$tmpfile"
  done
done

echo "=== Done ==="
echo "Total JARs: $(find $LOCAL -name '*.jar' | wc -l)"
echo "Total POMs: $(find $LOCAL -name '*.pom' | wc -l)"
