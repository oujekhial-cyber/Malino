#!/usr/bin/env python3
"""Download the pinned Vosk Persian archive for packaging, without committing model data."""
import hashlib
import os
from pathlib import Path
import tempfile
import urllib.request

URL = "https://alphacephei.com/vosk/models/vosk-model-small-fa-0.42.zip"
SHA256 = "977cb5faa538f3a835ccfd35f5f6d8284b5c450b89c700b9bd4736b66536ad46"
target = Path(__file__).resolve().parent.parent / "app/build/generated/vosk-assets/vosk-fa-0.42.zip"
target.parent.mkdir(parents=True, exist_ok=True)

def matches(path):
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest() == SHA256

if target.is_file() and matches(target):
    print("Verified existing Persian Vosk model")
else:
    fd, tmp = tempfile.mkstemp(dir=target.parent, suffix=".download")
    try:
        with os.fdopen(fd, "wb") as out, urllib.request.urlopen(URL, timeout=90) as response:
            while block := response.read(1024 * 1024):
                out.write(block)
        if not matches(Path(tmp)):
            raise ValueError("Persian Vosk model checksum mismatch")
        os.replace(tmp, target)
    finally:
        if os.path.exists(tmp):
            os.unlink(tmp)
    print("Downloaded and verified Persian Vosk model")
