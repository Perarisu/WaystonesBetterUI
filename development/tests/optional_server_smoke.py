"""Test native travel and rest on isolated loopback Forge servers."""
import argparse
import json
import shutil
import socket
import subprocess
import tempfile
import time
from pathlib import Path

import client_dependency_smoke as base
import forge_dependency_gate as gate


def wait_for(proc, path, marker, timeout=120):
    deadline = time.monotonic() + timeout
    while proc.poll() is None and time.monotonic() < deadline:
        if marker in base.read(path):
            return
        time.sleep(0.25)
    raise RuntimeError(f'Missing {marker} in {path}')


def run_case(opts, mode):
    run = Path(tempfile.mkdtemp(prefix=f'optional-{mode}-', dir=base.GATES))
    print(run, flush=True)
    client, server = run / 'client', run / 'server'
    for game in (client, server):
        mods = game / 'mods'
        mods.mkdir(parents=True)
        for jar in (opts.waystones, opts.balm, opts.addon):
            if jar != opts.addon or game == client or mode == 'full':
                shutil.copyfile(jar, mods / jar.name)
    shutil.copyfile(opts.eula, server / 'eula.txt')
    with socket.socket() as listener:
        listener.bind(('127.0.0.1', 0))
        port = listener.getsockname()[1]
    (server / 'server.properties').write_text(
        f'server-ip=127.0.0.1\nserver-port={port}\nenable-query=false\nenable-rcon=false\n'
        'online-mode=false\nenforce-secure-profile=false\nspawn-protection=0\nmax-players=1\n'
        'level-type=minecraft:flat\ngenerate-structures=false\nview-distance=3\nsimulation-distance=3\n'
        'generator-settings={"biome":"minecraft:plains","layers":[{"block":"minecraft:bedrock","height":1}]}\n',
        encoding='ascii')
    (server / 'dedicated-server').touch()
    (client / 'dedicated-client').write_text(mode, encoding='ascii')
    (client / 'options.txt').write_text('version:3465\ntutorialStep:none\nonboardAccessibility:false\n'
                                        'pauseOnLostFocus:false\nrenderDistance:3\nguiScale:2\nmaxFps:60\n', encoding='ascii')
    args = base.make_args(opts, client, run, opts.java, 'WaystoneInteractionProbe', port=port)
    command = [opts.java, '-Xmx1600m', '-Dfile.encoding=UTF-8', '-Duser.language=en',
               f'-javaagent:{run / "probe.jar"}', *gate.launch_args(opts.server_libraries), '--gameDir', '.', 'nogui']
    log = server / 'console.log'
    with log.open('wb') as output, subprocess.Popen(command, cwd=server, stdin=subprocess.PIPE, stdout=output,
            stderr=subprocess.STDOUT, creationflags=subprocess.CREATE_NO_WINDOW) as host:
        try:
            wait_for(host, log, ')! For help, type')
            with (client / 'console.log').open('wb') as stream, subprocess.Popen([opts.java, '@' + str(args)],
                    cwd=client, stdout=stream, stderr=subprocess.STDOUT, creationflags=subprocess.CREATE_NO_WINDOW) as game:
                try:
                    wait_for(host, log, base.USER + ' joined the game')
                    time.sleep(2)
                    (server / 'probe.request').touch()
                    wait_for(host, server / 'probe.result', 'ready', 20)
                    (client / 'probe.request').touch()
                    game.wait(timeout=65)
                finally:
                    if game.poll() is None:
                        game.kill()
        finally:
            if host.poll() is None:
                host.stdin.write(b'stop\n')
                host.stdin.flush()
                try:
                    host.wait(timeout=30)
                except subprocess.TimeoutExpired:
                    host.kill()
    probe = base.read(client / 'probe.result').strip()
    result = dict(mode=mode, addon_sha256=base.sha256(opts.addon), server_exit=host.returncode, client_exit=game.returncode,
                  probe=probe, events=base.read(client / 'evidence/events.tsv').splitlines(),
                  passed=host.returncode == game.returncode == 0 and probe == 'passed')
    (run / 'summary.json').write_text(json.dumps(result, indent=2) + '\n', encoding='utf-8')
    print(result, flush=True)
    return result['passed']


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['java', 'version-json', 'client-jar', 'libraries', 'assets', 'server-libraries', 'eula', 'addon', 'waystones', 'balm']:
        parser.add_argument('--' + name, type=Path, required=True)
    parser.add_argument('--mode', choices=['basic', 'full', 'both'], default='both')
    options = parser.parse_args()
    cases = ['basic', 'full'] if options.mode == 'both' else [options.mode]
    raise SystemExit(0 if all(run_case(options, case) for case in cases) else 1)
