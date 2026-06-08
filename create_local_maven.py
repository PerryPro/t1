#!/usr/bin/env python3
"""Create a local Maven repo from downloaded Gradle cache artifacts."""

import os
import shutil
from pathlib import Path

CACHE_DIR = Path.home() / ".gradle" / "caches" / "modules-2" / "files-2.1"
LOCAL_MAVEN = Path("/workspace/local-maven")

# Clean and create local maven repo
if LOCAL_MAVEN.exists():
    shutil.rmtree(LOCAL_MAVEN)
LOCAL_MAVEN.mkdir(parents=True)

count = 0
for root, dirs, files in os.walk(CACHE_DIR):
    for f in files:
        filepath = Path(root) / f
        # The directory structure is: group/path/artifact/version/HASH/filename
        # We need: group/path/artifact/version/filename
        parts = Path(root).parts
        # Find index of version (4th from CACHE_DIR)
        # e.g. CACHE_DIR / com / android / tools / build / gradle / 8.7.3 / HASH
        # parts after CACHE_DIR: com, android, tools, build, gradle, 8.7.3, HASH
        
        relative = Path(root).relative_to(CACHE_DIR)
        rel_parts = relative.parts
        
        if len(rel_parts) < 2:
            continue
        
        # Last part is HASH, second-to-last is version
        version = rel_parts[-1]  # This is actually the hash dir
        artifact_parts = rel_parts[:-1]  # group + artifact + version
        
        # Actually the structure is: group/path/artifact/version/hash/file
        # So we need group/path/artifact/version/file
        if len(rel_parts) >= 2:
            # Remove hash directory
            target_path = LOCAL_MAVEN / Path(*rel_parts[:-1]) / f
            
            # Check if file already exists
            if not target_path.exists():
                target_path.parent.mkdir(parents=True, exist_ok=True)
                # Use symlink or copy
                try:
                    os.symlink(filepath, target_path)
                except:
                    shutil.copy2(filepath, target_path)
                count += 1

print(f"Created local Maven repo with {count} artifacts at {LOCAL_MAVEN}")

# List the contents
for item in sorted(LOCAL_MAVEN.rglob("*.jar")):
    rel = item.relative_to(LOCAL_MAVEN)
    print(f"  {rel}")
