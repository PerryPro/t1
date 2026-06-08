#!/usr/bin/env python3
"""
Download Android Gradle Plugin 8.7.3 and all transitive dependencies
into a local Maven repository structure.

Also downloads Kotlin 2.0.21 plugin and KSP 2.0.21-1.0.28 plugin artifacts.
"""

import os
import sys
import subprocess
import xml.etree.ElementTree as ET
from collections import OrderedDict

GOOGLE_MAVEN = "https://dl.google.com/dl/android/maven2"
MAVEN_CENTRAL = "https://repo1.maven.org/maven2"
LOCAL_REPO = os.path.join(os.path.dirname(os.path.abspath(__file__)), "local-maven-repo")

# Track already-processed artifacts to avoid infinite recursion
processed = set()


def run_curl(url, output_path, fail_silently=False):
    """Download a file using curl. Returns True if successful."""
    cmd = ["curl", "-sS", "-f", "-L", "-o", output_path, url]
    result = subprocess.run(cmd, capture_output=True)
    if result.returncode != 0:
        if not fail_silently:
            print(f"  FAIL: {url}")
        return False
    return True


def maven_path(group_id, artifact_id, version):
    """Convert Maven coordinates to local directory path."""
    group_path = group_id.replace(".", "/")
    return os.path.join(LOCAL_REPO, group_path, artifact_id, version)


def artifact_filename(group_id, artifact_id, version, extension):
    """
    Build the filename for a Maven artifact.
    For Gradle plugin markers, the filename includes .gradle.plugin suffix.
    """
    # Gradle plugin markers have artifactId like "com.android.application.gradle.plugin"
    # The filename should be: com.android.application.gradle.plugin-version.ext
    base = f"{artifact_id}-{version}.{extension}"
    return base


def artifact_url(base_repo, group_id, artifact_id, version, extension):
    """Build the full URL for a Maven artifact."""
    group_path = group_id.replace(".", "/")
    filename = artifact_filename(group_id, artifact_id, version, extension)
    return f"{base_repo}/{group_path}/{artifact_id}/{version}/{filename}"


def download_artifact(group_id, artifact_id, version, extension):
    """
    Try to download an artifact from Google Maven first, then Maven Central.
    Returns True if downloaded successfully.
    """
    coord = f"{group_id}:{artifact_id}:{version}"
    dir_path = maven_path(group_id, artifact_id, version)
    os.makedirs(dir_path, exist_ok=True)

    filename = artifact_filename(group_id, artifact_id, version, extension)
    dest = os.path.join(dir_path, filename)

    # Skip if already exists
    if os.path.exists(dest) and os.path.getsize(dest) > 0:
        return True

    # Try Google Maven first
    url = artifact_url(GOOGLE_MAVEN, group_id, artifact_id, version, extension)
    if run_curl(url, dest, fail_silently=True):
        return True

    # Try Maven Central
    url = artifact_url(MAVEN_CENTRAL, group_id, artifact_id, version, extension)
    if run_curl(url, dest, fail_silently=True):
        return True

    return False


def resolve_properties(text, properties):
    """Resolve Maven POM properties like ${project.version}, ${project.groupId}, etc."""
    if text is None:
        return None
    import re
    def replacer(match):
        prop = match.group(1)
        return properties.get(prop, match.group(0))
    return re.sub(r'\$\{([^}]+)\}', replacer, text)


def extract_pom_properties(root, ns):
    """Extract properties from a POM file for variable resolution."""
    properties = {}

    # POM-level properties like groupId, artifactId, version
    def find_text(elem, tag):
        child = elem.find(f"{ns}{tag}")
        return child.text.strip() if child is not None and child.text else None

    properties["project.groupId"] = find_text(root, "groupId") or ""
    properties["project.artifactId"] = find_text(root, "artifactId") or ""
    properties["project.version"] = find_text(root, "version") or ""

    # Handle parent POM inheritance for groupId and version
    parent = root.find(f"{ns}parent")
    if parent is not None:
        if not properties["project.groupId"]:
            properties["project.groupId"] = find_text(parent, "groupId") or ""
        if not properties["project.version"]:
            properties["project.version"] = find_text(parent, "version") or ""

    # <properties> section
    props_elem = root.find(f"{ns}properties")
    if props_elem is not None:
        for child in props_elem:
            tag = child.tag.replace(ns, "")
            if child.text:
                properties[f"project.{tag}"] = child.text.strip()

    return properties


def parse_pom(pom_path):
    """Parse a POM file and return (group_id, artifact_id, version, dependencies)."""
    tree = ET.parse(pom_path)
    root = tree.getroot()

    # Handle XML namespace
    ns = ""
    if root.tag.startswith("{"):
        ns = root.tag.split("}")[0] + "}"

    def find_text(elem, tag):
        child = elem.find(f"{ns}{tag}")
        return child.text.strip() if child is not None and child.text else None

    group_id = find_text(root, "groupId")
    artifact_id = find_text(root, "artifactId")
    version = find_text(root, "version")

    # Handle parent POM inheritance
    parent = root.find(f"{ns}parent")
    if parent is not None:
        if group_id is None:
            group_id = find_text(parent, "groupId")
        if version is None:
            version = find_text(parent, "version")

    # Extract properties for variable resolution
    properties = extract_pom_properties(root, ns)

    dependencies = []
    deps_elem = root.find(f"{ns}dependencies")
    if deps_elem is not None:
        for dep in deps_elem.findall(f"{ns}dependency"):
            dep_group = find_text(dep, "groupId")
            dep_artifact = find_text(dep, "artifactId")
            dep_version = find_text(dep, "version")
            dep_scope = find_text(dep, "scope")

            # Resolve properties
            dep_group = resolve_properties(dep_group, properties)
            dep_artifact = resolve_properties(dep_artifact, properties)
            dep_version = resolve_properties(dep_version, properties)

            # Skip test scope dependencies
            if dep_scope == "test":
                continue

            # Skip if any field still contains unresolved properties
            if dep_group and dep_artifact and dep_version:
                if '${' in dep_group or '${' in dep_artifact or '${' in dep_version:
                    print(f"  Skipping dependency with unresolved properties: {dep_group}:{dep_artifact}:{dep_version}")
                    continue
                dependencies.append((dep_group, dep_artifact, dep_version))

    return group_id, artifact_id, version, dependencies


def process_artifact(group_id, artifact_id, version):
    """Download POM and JAR for an artifact, then recursively process dependencies."""
    coord = f"{group_id}:{artifact_id}:{version}"

    if coord in processed:
        return
    processed.add(coord)

    print(f"Processing: {coord}")

    dir_path = maven_path(group_id, artifact_id, version)
    os.makedirs(dir_path, exist_ok=True)

    # Download POM
    pom_downloaded = download_artifact(group_id, artifact_id, version, "pom")
    if not pom_downloaded:
        print(f"  Warning: POM not found for {coord}")
        # Still try to download JAR even without POM
        download_artifact(group_id, artifact_id, version, "jar")
        return

    # Parse POM for dependencies
    pom_file = os.path.join(dir_path, artifact_filename(group_id, artifact_id, version, "pom"))
    try:
        pom_group, pom_artifact, pom_version, dependencies = parse_pom(pom_file)

        # Recursively process dependencies
        for dep_group, dep_artifact, dep_version in dependencies:
            process_artifact(dep_group, dep_artifact, dep_version)
    except ET.ParseError as e:
        print(f"  Warning: Could not parse POM for {coord}: {e}")

    # Download JAR (many POM-only artifacts like plugin markers won't have JARs)
    jar_downloaded = download_artifact(group_id, artifact_id, version, "jar")

    if not jar_downloaded:
        # Check if this is a pom-only packaging
        try:
            tree = ET.parse(pom_file)
            root = tree.getroot()
            ns = ""
            if root.tag.startswith("{"):
                ns = root.tag.split("}")[0] + "}"
            packaging = root.find(f"{ns}packaging")
            if packaging is not None and packaging.text and packaging.text.strip() == "pom":
                pass  # pom-only is expected
            else:
                print(f"  Warning: JAR not found for {coord}")
        except:
            pass


def main():
    print(f"Local Maven repository: {LOCAL_REPO}")
    os.makedirs(LOCAL_REPO, exist_ok=True)

    # 1. Download com.android.application plugin marker (from Google Maven)
    print("\n=== Downloading com.android.application plugin marker ===")
    process_artifact("com.android.application", "com.android.application.gradle.plugin", "8.7.3")

    # 2. Download Kotlin Gradle Plugin 2.0.21
    print("\n=== Downloading Kotlin Gradle Plugin 2.0.21 ===")
    process_artifact("org.jetbrains.kotlin", "kotlin-gradle-plugin", "2.0.21")

    # 3. Download KSP Gradle Plugin 2.0.21-1.0.28
    print("\n=== Downloading KSP Gradle Plugin 2.0.21-1.0.28 ===")
    process_artifact("com.google.devtools.ksp", "symbol-processing-gradle-plugin", "2.0.21-1.0.28")

    print(f"\nDone! Processed {len(processed)} artifacts.")
    print(f"Repository location: {LOCAL_REPO}")


if __name__ == "__main__":
    main()
