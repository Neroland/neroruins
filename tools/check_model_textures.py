#!/usr/bin/env python3
"""Checks that the NeroRuins block states, item definitions and models find what they name (stdlib only).

Every block state must name models that exist, every item definition a model that exists, every model a parent that
exists (in this mod's namespace) and textures that exist. Run from the repository root:

    python3 tools/check_model_textures.py
"""

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "common/src/main/resources/assets/neroruins"
NS = "neroruins"


def own(ref):
    """The path of a reference in this mod's namespace, or None for another namespace."""
    namespace, _, path = ref.partition(":") if ":" in ref else ("minecraft", ":", ref)
    return path if namespace == NS else None


def model_refs(node):
    """Every "model" string in a block state or item definition, at any depth."""
    if isinstance(node, dict):
        for key, value in node.items():
            if key == "model" and isinstance(value, str):
                yield value
            else:
                yield from model_refs(value)
    elif isinstance(node, list):
        for value in node:
            yield from model_refs(value)


def main():
    problems = []
    checked = 0
    for folder in ("blockstates", "items"):
        for path in sorted((ASSETS / folder).glob("*.json")):
            checked += 1
            for ref in model_refs(json.loads(path.read_text(encoding="utf-8"))):
                target = own(ref)
                if target is not None and not (ASSETS / "models" / (target + ".json")).is_file():
                    problems.append("%s/%s: no model %s" % (folder, path.name, ref))
    for path in sorted((ASSETS / "models").rglob("*.json")):
        checked += 1
        name = path.relative_to(ASSETS).as_posix()
        model = json.loads(path.read_text(encoding="utf-8"))
        parent = own(model.get("parent", "minecraft:none"))
        if parent is not None and not (ASSETS / "models" / (parent + ".json")).is_file():
            problems.append("%s: no parent model %s" % (name, model["parent"]))
        textures = model.get("textures", {})
        for key, ref in sorted(textures.items()):
            if ref.startswith("#"):
                continue
            target = own(ref)
            if target is not None and not (ASSETS / "textures" / (target + ".png")).is_file():
                problems.append("%s: texture %s (%s) is missing" % (name, ref, key))
        for element in model.get("elements", []):
            for face, entry in sorted(element.get("faces", {}).items()):
                ref = entry.get("texture", "")
                if ref.startswith("#") and ref[1:] not in textures and "parent" not in model:
                    problems.append("%s: face %s uses %s, which the model does not define" % (name, face, ref))
                elif ref.startswith("#") and ref[1:] not in textures and model.get("elements"):
                    problems.append("%s: face %s uses %s, which the model does not define" % (name, face, ref))
    if problems:
        print("model problems:")
        for line in problems:
            print("  " + line)
        return 1
    print("checked %d block state, item and model files" % checked)
    return 0


if __name__ == "__main__":
    sys.exit(main())
