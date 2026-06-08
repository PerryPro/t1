#!/usr/bin/env python3
"""Download POMs and JARs for AGP + Kotlin + KSP and create local Maven repo."""

import subprocess
import os
import xml.etree.ElementTree as ET
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor, as_completed
import time

LOCAL_MAVEN = Path("/workspace/local-maven")
visited_poms = set()
visited_jars = set()
pom_path_cache = {}  # artifact_key -> pom_file_path

def download_file(url, dest, timeout=60):
    dest.parent.mkdir(parents=True, exist_ok=True)
    try:
        result = subprocess.run(
            ['curl', '-sSf', '--connect-timeout', '30', '--max-time', str(timeout),
             '-o', str(dest), url],
            capture_output=True, text=True, timeout=timeout + 10
        )
        return result.returncode == 0 and dest.exists() and dest.stat().st_size > 0
    except:
        return False

def maven_url(group_id, artifact_id, version, ext):
    group_path = group_id.replace('.', '/')
    filename = f"{artifact_id}-{version}.{ext}"
    mirrors = [
        f"https://maven.aliyun.com/repository/google/{group_path}/{artifact_id}/{version}/{filename}",
        f"https://maven.aliyun.com/repository/public/{group_path}/{artifact_id}/{version}/{filename}",
        f"https://dl.google.com/dl/android/maven2/{group_path}/{artifact_id}/{version}/{filename}",
        f"https://repo1.maven.org/maven2/{group_path}/{artifact_id}/{version}/{filename}",
    ]
    return mirrors

def download_pom(group_id, artifact_id, version):
    key = f"{group_id}:{artifact_id}:{version}"
    if key in visited_poms:
        return pom_path_cache.get(key)
    visited_pom_key = key
    visited_poms.add(key)
    
    group_path = group_id.replace('.', '/')
    pom_filename = f"{artifact_id}-{version}.pom"
    local_pom = LOCAL_MAVEN / group_path / artifact_id / version / pom_filename
    
    if local_pom.exists() and local_pom.stat().st_size > 0:
        pom_path_cache[key] = str(local_pom)
        return str(local_pom)
    
    for url in maven_url(group_id, artifact_id, version, 'pom'):
        if download_file(url, local_pom):
            print(f"  POM: {key}")
            pom_path_cache[key] = str(local_pom)
            return str(local_pom)
    
    print(f"  POM FAIL: {key}")
    return None

def download_jar(group_id, artifact_id, version):
    key = f"{group_id}:{artifact_id}:{version}"
    if key in visited_jars:
        return
    visited_jars.add(key)
    
    group_path = group_id.replace('.', '/')
    jar_filename = f"{artifact_id}-{version}.jar"
    local_jar = LOCAL_MAVEN / group_path / artifact_id / version / jar_filename
    
    if local_jar.exists() and local_jar.stat().st_size > 0:
        print(f"  JAR OK: {key}")
        return
    
    for url in maven_url(group_id, artifact_id, version, 'jar'):
        if download_file(url, local_jar):
            print(f"  JAR: {key}")
            return
    
    print(f"  JAR FAIL: {key}")

def parse_pom_deps(pom_path):
    deps = []
    try:
        tree = ET.parse(pom_path)
        ns = {'m': 'http://maven.apache.org/POM/4.0.0'}
        for d in tree.findall('.//m:dependency', ns):
            scope_el = d.find('m:scope', ns)
            scope = scope_el.text if scope_el is not None else 'compile'
            if scope == 'test':
                continue
            g = d.find('m:groupId', ns)
            a = d.find('m:artifactId', ns)
            v = d.find('m:version', ns)
            if g is not None and a is not None and v is not None:
                deps.append((g.text, a.text, v.text))
    except Exception as e:
        pass
    return deps

def main():
    initial_deps = [
        ("com.android.tools.build", "gradle", "8.7.3"),
        ("org.jetbrains.kotlin", "kotlin-gradle-plugin", "2.0.21"),
        ("com.google.devtools.ksp", "com.google.devtools.ksp.gradle.plugin", "2.0.21-1.0.28"),
    ]
    
    queue = list(initial_deps)
    processed = set()
    
    print("=== Downloading POMs recursively ===")
    while queue:
        g, a, v = queue.pop(0)
        key = f"{g}:{a}:{v}"
        if key in processed:
            continue
        processed.add(key)
        
        pom_path = download_pom(g, a, v)
        if pom_path:
            deps = parse_pom_deps(pom_path)
            for dg, da, dv in deps:
                dk = f"{dg}:{da}:{dv}"
                if dk not in processed:
                    queue.append((dg, da, dv))
    
    print(f"\nProcessed {len(processed)} POMs")
    
    # Now download all JARs
    print("\n=== Downloading JARs ===")
    with ThreadPoolExecutor(max_workers=5) as executor:
        futures = []
        for key in processed:
            parts = key.split(':')
            if len(parts) >= 3:
                f = executor.submit(download_jar, parts[0], parts[1], parts[2])
                futures.append(f)
        for f in as_completed(futures, timeout=600):
            try:
                f.result()
            except:
                pass
    
    # Count
    total_jars = sum(1 for p in LOCAL_MAVEN.rglob("*.jar"))
    total_poms = sum(1 for p in LOCAL_MAVEN.rglob("*.pom"))
    print(f"\n=== Summary ===")
    print(f"JARs: {total_jars}")
    print(f"POMs: {total_poms}")

if __name__ == "__main__":
    main()
