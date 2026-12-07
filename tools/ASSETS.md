# Generating NeroRuins assets

Create new textures and assets in `tools/gen_assets.py` instead of editing
its generated files directly. Run these commands from the repository root:

```sh
python tools/gen_assets.py
python tools/gen_assets.py --check
```

Frontier Recovery's panel sprites, block states, block and item models, and
Rover Black Box sprite all come from this script. The rover structure comes
from `tools/templates/frontier_rover.json`; the script delegates its NBT
encoding to `build_templates.py`. Commit the source changes and the generated
outputs together.
