"""Compile and run the dependency-free OmniboxFallbackLayout tests on JDK 17+."""
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory

root = Path(__file__).resolve().parents[1]
source = root / "app/src/main/java/com/atuy/chromemobilecompat/OmniboxFallbackLayout.java"
checks = root / "tools/OmniboxFallbackLayoutChecks.java"
with TemporaryDirectory() as directory:
    subprocess.run([os.environ.get("JAVAC", "javac"), "--release", "17", "-d",
                    directory, str(source), str(checks)], check=True)
    subprocess.run(["java", "-cp", directory,
                    "com.atuy.chromemobilecompat.OmniboxFallbackLayoutChecks"], check=True)
