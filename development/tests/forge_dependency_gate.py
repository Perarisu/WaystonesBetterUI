"""Run Forge 47.4.28's Windows server launcher against three isolated mod sets.

Supply the libraries and eula.txt from an existing, EULA-accepted test server.
Each invocation uses new directories under development/gate-test/.
"""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shlex
import shutil
import subprocess
import tempfile
import time


ROOT = Path(__file__).resolve().parents[2]
FORGE = "1.20.1-47.4.28"
MOD_ID = "waystones_better_ui"
MOD_CLASS = "io.github.perarisu.waystonesbetterui.WaystonesBetterUI"


def launch_args(libraries):
    arg_file = libraries / "net/minecraftforge/forge" / FORGE / "win_args.txt"
    args = shlex.split(arg_file.read_text(encoding="utf-8-sig"), comments=True)
    prefix = libraries.resolve().as_posix()
    return [f"-DlibraryDirectory={prefix}" if arg == "-DlibraryDirectory=libraries"
            else arg.replace("libraries/", prefix + "/") for arg in args]


def file_text(path):
    return path.read_text(encoding="utf-8", errors="replace") if path.exists() else ""


def run_case(run, name, java, args, jars, eula, missing):
    game = run / name
    mods = game / "mods"
    mods.mkdir(parents=True)
    for source in jars:
        shutil.copyfile(source, mods / source.name)
    shutil.copyfile(eula, game / "eula.txt")
    (game / "server.properties").write_text(
        "server-ip=127.0.0.1\nserver-port=0\nenable-query=false\nenable-rcon=false\n"
        "view-distance=2\nsimulation-distance=2\nlevel-name=gate-world\n"
        "level-type=minecraft:flat\ngenerate-structures=false\nlevel-seed=1\n"
        'generator-settings={"biome":"minecraft:plains","layers":'
        '[{"block":"minecraft:bedrock","height":1}]}\n',
        encoding="ascii",
    )
    console = game / "console.log"
    cmd = [java, "-Xms256m", "-Xmx1200m", "-Dfile.encoding=UTF-8",
           "-Duser.language=en", "-Duser.country=US", *args, "--gameDir", ".", "nogui"]
    timed_out = False
    stop_sent = False
    with console.open("wb") as stream, subprocess.Popen(
        cmd, cwd=game, stdin=subprocess.PIPE, stdout=stream, stderr=subprocess.STDOUT,
        creationflags=subprocess.CREATE_NO_WINDOW,
    ) as proc:
        try:
            deadline = time.monotonic() + 180
            while proc.poll() is None:
                if not stop_sent and ")! For help, type" in file_text(console):
                    proc.stdin.write(b"stop\n")
                    proc.stdin.flush()
                    stop_sent = True
                if time.monotonic() > deadline:
                    timed_out = True
                    break
                time.sleep(0.5)
        finally:
            if proc.poll() is None:
                proc.kill()
            proc.wait()
    log = file_text(game / "logs/debug.log") + "\n" + file_text(console)
    done = next((line for line in log.splitlines() if ")! For help, type" in line), "")
    created = next((line for line in log.splitlines()
                    if "Creating FMLModContainer instance for " + MOD_CLASS in line), "")
    failed = next((line for line in log.splitlines() if missing
                   and f"Mod ID: '{missing}'" in line and f"Requested by: '{MOD_ID}'" in line
                   and "[MISSING]" in line), "")
    if missing:
        is_pass = bool(failed) and not created and not done
    else:
        is_pass = bool(created and done) and stop_sent and proc.returncode == 0
    return {"case": name, "passed": is_pass and not timed_out, "exit": proc.returncode,
            "mods": [p.name for p in jars], "evidence": [l.strip() for l in (created, failed, done) if l],
            "timed_out": timed_out}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("java", "libraries", "addon", "waystones", "balm", "eula"):
        parser.add_argument("--" + name, type=Path, required=True)
    options = parser.parse_args()
    java = options.java.resolve(strict=True)
    if os.name != "nt":
        parser.error("The launcher arguments in this driver target Windows.")
    version = subprocess.run([java, "-version"], capture_output=True, text=True, check=True).stderr
    if not re.search(r'version "17(?:[."]|$)', version):
        parser.error("Supply a Java 17 executable.")
    if not re.search(r"(?im)^\s*eula\s*=\s*true\s*$", file_text(options.eula)):
        parser.error("Supply the eula.txt from an existing EULA-accepted test server.")
    args = launch_args(options.libraries)
    addon, waystones, balm = (p.resolve(strict=True) for p in (options.addon, options.waystones, options.balm))
    work = ROOT / "development/gate-test"
    work.mkdir(parents=True, exist_ok=True)
    run = Path(tempfile.mkdtemp(prefix="forge47-", dir=work))
    print(f"Test directory: {run}", flush=True)
    cases = [("no-maps", [addon, waystones, balm], None),
             ("missing-waystones", [addon, balm], "waystones"),
             ("missing-balm", [addon, waystones], "balm")]
    report = {"forge": FORGE, "java": version.splitlines()[0],
              "addon_sha256": hashlib.sha256(addon.read_bytes()).hexdigest(), "cases": []}
    for name, jars, missing in cases:
        case = run_case(run, name, java, args, jars, options.eula, missing)
        report["cases"].append(case)
        print(f"{name}: {case['passed']} (exit {case['exit']})", flush=True)
    (run / "summary.json").write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return 0 if all(case["passed"] for case in report["cases"]) else 1


if __name__ == "__main__":
    raise SystemExit(main())
