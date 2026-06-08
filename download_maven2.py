#!/usr/bin/env python3
"""Download ALL POMs (including parent POMs) and JARs for AGP + Kotlin + KSP."""

import subprocess
import os
import xml.etree.ElementTree as ET
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor, as_completed
import time

LOCAL_MAVEN = Path("/workspace/local-maven")
visited = set()
pom_path_cache = {}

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

def maven_urls(group_id, artifact_id, version, ext):
    group_path = group_id.replace('.', '/')
    filename = f"{artifact_id}-{version}.{ext}"
    return [
        f"https://maven.aliyun.com/repository/google/{group_path}/{artifact_id}/{version}/{filename}",
        f"https://maven.aliyun.com/repository/public/{group_path}/{artifact_id}/{version}/{filename}",
        f"https://dl.google.com/dl/android/maven2/{group_path}/{artifact_id}/{version}/{filename}",
        f"https://repo1.maven.org/maven2/{group_path}/{artifact_id}/{version}/{filename}",
    ]

def local_path(group_id, artifact_id, version, ext):
    group_path = group_id.replace('.', '/')
    filename = f"{artifact_id}-{version}.{ext}"
    return LOCAL_MAVEN / group_path / artifact_id / version / filename

def download_artifact(group_id, artifact_id, version, ext='pom'):
    key = f"{group_id}:{artifact_id}:{version}:{ext}"
    if key in visited:
        return local_path(group_id, artifact_id, version, ext)
    visited.add(key)
    
    local = local_path(group_id, artifact_id, version, ext)
    
    if local.exists() and local.stat().st_size > 0:
        return local
    
    for url in maven_urls(group_id, artifact_id, version, ext):
        if download_file(url, local):
            return local
    
    return None

def parse_pom(pom_file):
    """Parse POM to extract dependencies and parent."""
    deps = []
    parent = None
    try:
        tree = ET.parse(pom_file)
        ns = {'m': 'http://maven.apache.org/POM/4.0.0'}
        
        # Check parent
        parent_el = tree.find('.//m:parent', ns)
        if parent_el is not None:
            g = parent_el.find('m:groupId', ns)
            a = parent_el.find('m:artifactId', ns)
            v = parent_el.find('m:version', ns)
            if g is not None and a is not None and v is not None:
                parent = (g.text, a.text, v.text)
        
        # Check dependencies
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
    return parent, deps

def main():
    initial_deps = [
        ("com.android.tools.build", "gradle", "8.7.3"),
        ("org.jetbrains.kotlin", "kotlin-gradle-plugin", "2.0.21"),
        ("com.google.devtools.ksp", "com.google.devtools.ksp.gradle.plugin", "2.0.21-1.0.28"),
    ]
    
    queue = list(initial_deps)
    processed = set()
    
    print("=== Phase 1: Download all POMs recursively ===")
    while queue:
        g, a, v = queue.pop(0)
        key = f"{g}:{a}:{v}"
        if key in processed:
            continue
        processed.add(key)
        
        pom_file = download_artifact(g, a, v, 'pom')
        if pom_file:
            print(f"  POM: {key}")
            parent, deps = parse_pom(pom_file)
            if parent:
                pk = f"{parent[0]}:{parent[1]}:{parent[2]}"
                if pk not in processed:
                    queue.append(parent)
            for dg, da, dv in deps:
                dk = f"{dg}:{da}:{dv}"
                if dk not in processed:
                    queue.append((dg, da, dv))
    
    print(f"\nProcessed {len(processed)} POMs")
    
    # Phase 2: Download all JARs
    print("\n=== Phase 2: Download JARs ===")
    jar_success = 0
    jar_fail = 0
    with ThreadPoolExecutor(max_workers=5) as executor:
        futures = {}
        for key in processed:
            parts = key.split(':')
            if len(parts) >= 3:
                future = executor.submit(download_artifact, parts[0], parts[1], parts[2], 'jar')
                futures[future] = key
        
        for future in as_completed(futures, timeout=600):
            key = futures[future]
            try:
                result = future.result()
                if result:
                    jar_success += 1
                else:
                    jar_fail += 1
            except:
                jar_fail += 1
    
    total_jars = sum(1 for p in LOCAL_MAVEN.rglob("*.jar"))
    total_poms = sum(1 for p in LOCAL_MAVEN.rglob("*.pom"))
    print(f"\n=== Summary ===")
    print(f"Total POMs: {total_poms}")
    print(f"Total JARs: {total_jars}")
    print(f"JAR downloads: {jar_success} success, {jar_fail} fail")

if __name__ == "__main__":
    main()
