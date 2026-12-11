#!/usr/bin/env python3
"""Check Forge and CurseForge dependency declarations with Python 3.11+."""

import argparse
import json
from pathlib import Path
import re
import sys
import tomllib
import zipfile


ROOT = Path(__file__).resolve().parents[1]
MOD_ID = "waystones_better_ui"
MODS_TOML = "META-INF/mods.toml"

# Forge ID -> accepted Forge version range, CurseForge slug, CurseForge project ID.
# Minecraft and Forge themselves are platform requirements, not CurseForge relations.
REQUIRED = {
    "minecraft": ("[1.20.1]", None, None),
    "forge": ("[47.4.16,48)", None, None),
    "waystones": ("[14.1.17,15)", "waystones", "245755"),
    "balm": ("[7.3.28,8)", "balm", "531761"),
}
OPTIONAL = {
    "diorama": ("[0,)", "diorama", "1748961"),
    "xaeroworldmap": ("[0,)", "xaeros-world-map", "317780"),
    "journeymap": ("[0,)", "journeymap", "32274"),
    "ftbchunks": ("[0,)", "ftb-chunks-forge", "314906"),
}


def index_records(records, key, label):
    if not isinstance(records, list):
        raise ValueError(f"{label} must be a list of records")
    indexed = {}
    for i, record in enumerate(records):
        if not isinstance(record, dict) or not isinstance(record.get(key), str):
            raise ValueError(f"{label}[{i}] must have a string {key}")
        name = record[key]
        if name in indexed:
            raise ValueError(f"{label} contains duplicate {key} {name!r}")
        indexed[name] = record
    return indexed


def check_names(actual, expected, label):
    missing = sorted(set(expected) - set(actual))
    unexpected = sorted(set(actual) - set(expected))
    if missing or unexpected:
        raise ValueError(f"{label} has missing entries {missing} and unexpected entries {unexpected}")


def check_value(actual, expected, label):
    # TOML booleans and integers compare equal in Python but differ for Forge.
    if type(actual) is not type(expected) or actual != expected:
        raise ValueError(f"{label} expected {expected!r}, got {actual!r}")


def check_forge(text, expected_version, label):
    doc = tomllib.loads(text)
    check_value(doc.get("modLoader"), "javafml", f"{label} modLoader")
    check_value(doc.get("loaderVersion"), "[47,48)", f"{label} loaderVersion")
    mods = index_records(doc.get("mods"), "modId", f"{label} mods")
    check_names(mods, {MOD_ID}, f"{label} mod IDs")
    check_value(mods[MOD_ID].get("version"), expected_version, f"{label} mod version")

    owners = doc.get("dependencies")
    if not isinstance(owners, dict):
        raise ValueError(f"{label} needs [[dependencies.{MOD_ID}]] tables")
    check_names(owners, {MOD_ID}, f"{label} dependency owners")
    entries = index_records(owners[MOD_ID], "modId", f"{label} dependencies")
    expected = REQUIRED | OPTIONAL
    check_names(entries, expected, f"{label} dependency IDs")
    for mod_id, (version_range, slug, _) in expected.items():
        required = mod_id in REQUIRED
        fields = {
            "versionRange": version_range,
            "mandatory": required,
            "side": "BOTH" if required else "CLIENT",
            "ordering": "AFTER" if required and slug else "NONE",
        }
        for field, value in fields.items():
            check_value(entries[mod_id].get(field), value, f"{label} {mod_id}.{field}")


def check_curseforge(text):
    doc = json.loads(text)
    relations = doc.get("relations") if isinstance(doc, dict) else None
    if not isinstance(relations, dict):
        raise ValueError("CurseForge metadata needs a relations object")
    entries = index_records(relations.get("projects"), "slug", "CurseForge relations.projects")
    expected = {}
    for mod_id, (_, slug, project_id) in (REQUIRED | OPTIONAL).items():
        if slug:
            relation = "requiredDependency" if mod_id in REQUIRED else "optionalDependency"
            expected[slug] = (project_id, relation)
    check_names(entries, expected, "CurseForge project slugs")
    for slug, (project_id, relation) in expected.items():
        check_value(str(entries[slug].get("projectID")), project_id, f"CurseForge {slug}.projectID")
        check_value(entries[slug].get("type"), relation, f"CurseForge {slug}.type")


def check_jar(jar_path, version):
    with zipfile.ZipFile(jar_path) as archive:
        names = archive.namelist()
        if names.count(MODS_TOML) != 1:
            raise ValueError(f"{jar_path} must contain exactly one {MODS_TOML}")
        # A manifest, licence, service descriptor or jarjar metadata is not an embedded JAR.
        nested_jars = [name for name in names if name.lower().endswith(".jar")]
        if nested_jars:
            raise ValueError(f"{jar_path} contains unexpected bundled JARs: {nested_jars}")
        check_forge(archive.read(MODS_TOML).decode("utf-8"), version, f"{jar_path}!/{MODS_TOML}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path, help="also check the built Forge mod JAR")
    args = parser.parse_args()
    current = ROOT / "src/main/resources" / MODS_TOML
    try:
        check_forge(current.read_text(encoding="utf-8"), "@MOD_VERSION@", "source mods.toml")
        current = ROOT / "publishing/curseforge-relations.json"
        check_curseforge(current.read_text(encoding="utf-8"))
        if args.jar is not None:
            current = ROOT / "gradle.properties"
            versions = re.findall(r"^\s*mod_version[ \t]*=[ \t]*(\S+)[ \t]*$",
                                  current.read_text(encoding="utf-8"), re.MULTILINE)
            if len(versions) != 1 or "@" in versions[0] or "$" in versions[0]:
                raise ValueError("expected one concrete mod_version property")
            current = args.jar
            check_jar(current, versions[0])
    except (OSError, ValueError, RuntimeError, zipfile.BadZipFile) as exc:
        print(f"Dependency check failed for {current}: {exc}", file=sys.stderr)
        return 1

    print("OK: source Forge dependencies and CurseForge project relations")
    if args.jar is not None:
        print(f"OK: packaged Forge dependencies, mod version {versions[0]}, and no embedded JARs")
    return 0


if __name__ == "__main__":
    sys.exit(main())
