#!/usr/bin/env python3
"""Fetch and verify the exact preinstrumented Android SDK jars used by our tests."""
import hashlib
import pathlib
import sys
import time
import urllib.error
import urllib.request

ARTIFACTS = {
    "android-all-instrumented-9-robolectric-4913185-2-i7.jar": "24687b9ea919eb20f5e27e47274f2aa711e98eb332d4769d34044a3b4952a71393831d0a3f61ba726dc8fe220673a76138c11a0716f304999e5b029146fe88eb",
    "android-all-instrumented-14-robolectric-10818077-i7.jar": "7cdc0b1306e7865f1acd25a363073149654caee5b8e278c5ae37ff4724185724eff39f0b0111800b521e640bb28698d9d2e655134a801569a0f07470e7b5f455",
}
BASE = "https://maven-central.storage-download.googleapis.com/maven2/org/robolectric/android-all-instrumented"
DEST = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else "app/src/test/resources/robolectric")
DEST.mkdir(parents=True, exist_ok=True)
for filename, expected in ARTIFACTS.items():
    version = filename.removeprefix("android-all-instrumented-").removesuffix(".jar")
    relative = f"{version}/android-all-instrumented-{version}.jar"
    request = urllib.request.Request(f"{BASE}/{relative}", headers={"User-Agent": "menit-ci", "Accept": "application/java-archive"})
    path = DEST / filename
    if path.is_file():
        data = path.read_bytes()
        source = "cache"
    else:
        for attempt in range(5):
            try:
                with urllib.request.urlopen(request, timeout=60) as response:
                    data = response.read()
                break
            except urllib.error.HTTPError as error:
                if error.code not in (429, 500, 502, 503, 504) or attempt == 4:
                    raise SystemExit(f"Failed to prefetch {filename}: {error}")
                time.sleep(5 * (attempt + 1))
            except (urllib.error.URLError, TimeoutError) as error:
                if attempt == 4:
                    raise SystemExit(f"Failed to prefetch {filename}: {error}")
                time.sleep(5 * (attempt + 1))
        source = "Maven Central"
    actual = hashlib.sha512(data).hexdigest()
    if actual != expected:
        raise SystemExit(f"SHA-512 mismatch for {filename}: expected {expected}, got {actual}")
    if source != "cache":
        path.write_bytes(data)
    print(f"Verified prefetched {filename} from {source} ({len(data)} bytes, SHA-512 {actual})")
