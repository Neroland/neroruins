"""Writes and checks the block textures of the generators that build their PNG bytes by hand.

A block texture gets the Neroland block style (`neroland_style.py`, needs Pillow) on its way to disk. A check
compares pixels, not bytes, because the finished file carries a mark and is packed by Pillow.
"""

import io

from PIL import Image

import neroland_style


def is_block(path):
    """True for a PNG under textures/block: the only files that get the style."""
    return path.suffix == ".png" and "/textures/block/" in path.as_posix()


def write(path, data):
    """Finishes a drawn block texture (PNG bytes) and writes it."""
    with Image.open(io.BytesIO(data)) as drawn:
        neroland_style.save_block(drawn, str(path))


def matches(path, data):
    """True when the file is the finished form of the drawn PNG bytes."""
    if not path.is_file():
        return False
    with Image.open(io.BytesIO(data)) as drawn, Image.open(path) as current:
        wanted = neroland_style.finish(drawn, path.stem, neroland_style._namespace_of(str(path)))
        return (neroland_style.is_finished(current) and current.size == wanted.size
                and current.convert("RGBA").tobytes() == wanted.tobytes())
