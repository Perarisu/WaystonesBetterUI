"""Prepare file metadata for the CurseForge Upload API and write it to stdout."""

import argparse
import json
from pathlib import Path
import sys


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--changelog", type=Path, required=True, help="Markdown file for this release")
    parser.add_argument("--release-type", required=True, choices=("alpha", "beta", "release"))
    args = parser.parse_args()
    try:
        changelog = args.changelog.read_text(encoding="utf-8-sig").strip()
        if not changelog:
            parser.error("The release changelog is empty.")
        config = Path(__file__).with_name("curseforge-relations.json")
        relations = json.loads(config.read_text(encoding="utf-8"))["relations"]
    except (OSError, ValueError, KeyError) as error:
        parser.exit(1, f"Could not prepare CurseForge metadata: {error}\n")

    metadata = {
        "gameVersionNames": ["1.20.1", "Forge", "Client", "Server"],
        "releaseType": args.release_type,
        "changelogType": "markdown",
        "changelog": changelog,
        "relations": relations,
    }
    json.dump(metadata, sys.stdout, indent=2)
    print()


if __name__ == "__main__":
    main()
