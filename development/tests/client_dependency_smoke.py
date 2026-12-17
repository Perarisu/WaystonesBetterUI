"""Run the release jar in a fresh Windows x64 Forge client and integrated server.

Supply the merged 1.20.1 Forge version JSON, vanilla client jar, libraries and
assets from a launcher installation. --gate-run must name a passing directory
from forge_dependency_gate.py, built with the same addon jar. Only the test
server's generated level.dat enters the client fixture. Python 3.11+ and JDK 17.
"""

import argparse
import hashlib
import json
import os
from pathlib import Path
import platform
import re
import shutil
import subprocess
import time
import uuid
import zipfile


HERE = Path(__file__).resolve().parent
GATES = HERE.parents[1] / 'development/gate-test'
USER = 'WaystoneTester'
WORLD = 'WaystoneGate'
CHECK = 'registered mods, client level, matching integrated server player'


def sha256(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def allowed(rules):
    if not rules:
        return True
    result = False
    features = {'has_custom_resolution': True, 'is_quick_play_singleplayer': True}
    for rule in rules:
        os_rule = rule.get('os', {})
        if os_rule.get('name', 'windows') != 'windows':
            continue
        if any(re.fullmatch(os_rule[k], value) is None for k, value in
               [('arch', 'amd64'), ('version', platform.version())] if k in os_rule):
            continue
        if all(features.get(k, False) == v for k, v in rule.get('features', {}).items()):
            result = rule['action'] == 'allow'
    return result


def verify(path, metadata):
    if 'size' in metadata and path.stat().st_size != metadata['size']:
        raise ValueError(f'Unexpected file size for {path.name}')
    if 'sha1' in metadata:
        with path.open('rb') as stream:
            if hashlib.file_digest(stream, 'sha1').hexdigest() != metadata['sha1']:
                raise ValueError(f'Unexpected digest for {path.name}')
    return path.resolve(strict=True)


def classpath(version, libraries, client, natives):
    paths = []
    for library in version['libraries']:
        if not allowed(library.get('rules')):
            continue
        group, artifact, ver, *classifier = library['name'].split(':')
        suffix = classifier[0] if classifier else ''
        if suffix.startswith('natives-') and suffix != 'natives-windows':
            continue
        filename = f'{artifact}-{ver}' + (f'-{suffix}' if suffix else '') + '.jar'
        metadata = library.get('downloads', {}).get('artifact', {})
        relative = metadata.get('path', '/'.join([group.replace('.', '/'), artifact, ver, filename]))
        path = verify(libraries / relative, metadata)
        if path not in paths:
            paths.append(path)
        if suffix == 'natives-windows':
            with zipfile.ZipFile(path) as archive:
                for member in archive.namelist():
                    if member.lower().endswith('.dll') and not member.startswith('META-INF/'):
                        target = natives / member
                        if not target.resolve().is_relative_to(natives.resolve()):
                            raise ValueError('Unsafe native archive member')
                        target.parent.mkdir(parents=True, exist_ok=True)
                        target.write_bytes(archive.read(member))
    if not list(natives.rglob('*.dll')):
        raise ValueError('Windows x64 LWJGL natives missing')
    paths.append(verify(client, version['downloads']['client']))
    return os.pathsep.join(map(str, paths))


def arguments(items, variables):
    result = []
    for item in items:
        if isinstance(item, dict):
            if not allowed(item.get('rules')):
                continue
            item = item['value']
        for value in (item if isinstance(item, list) else [item]):
            result.append(re.sub(r'\$\{([^}]+)}', lambda m: variables[m[1]], value))
    return result


def make_args(opts, game, run, java, probe='ClientDependencyProbe', resolution=(854, 480), heap='3G', port=None):
    data = json.loads(opts.version_json.read_text(encoding='utf-8-sig'))
    if data['mainClass'] != 'cpw.mods.bootstraplauncher.BootstrapLauncher':
        raise ValueError('A merged Forge client descriptor is required')
    natives = run / 'natives'
    uid = bytearray(hashlib.md5(('OfflinePlayer:' + USER).encode()).digest())
    uid[6] = (uid[6] & 15) | 48
    uid[8] = (uid[8] & 63) | 128
    asset_index = data['assetIndex']['id']
    verify(opts.assets / 'indexes' / f'{asset_index}.json', data['assetIndex'])
    variables = {
        # Forge's module ignore list expects the installed vanilla client's filename.
        'version_name': opts.client_jar.stem, 'version_type': 'release',
        'game_directory': str(game), 'assets_root': str(opts.assets.resolve()),
        'assets_index_name': asset_index, 'natives_directory': str(natives),
        'library_directory': str(opts.libraries.resolve()), 'classpath_separator': os.pathsep,
        'classpath': classpath(data, opts.libraries, opts.client_jar, natives),
        'launcher_name': 'DependencySmoke', 'launcher_version': '1', 'user_type': 'legacy',
        'auth_player_name': USER, 'auth_uuid': uuid.UUID(bytes=bytes(uid)).hex,
        'auth_access_token': '0', 'clientid': str(uuid.UUID(int=0)), 'auth_xuid': '0',
        'resolution_width': str(resolution[0]), 'resolution_height': str(resolution[1]), 'quickPlaySingleplayer': WORLD,
    }
    staging = run / 'classes'
    staging.mkdir()
    subprocess.run([java.parent / 'javac.exe', '--release', '17', '--source-path', HERE, '-d', staging,
                    '-encoding', 'UTF-8', HERE / f'{probe}.java'], check=True, creationflags=subprocess.CREATE_NO_WINDOW)
    agent = run / 'probe.jar'
    with zipfile.ZipFile(agent, 'w') as archive:
        archive.writestr('META-INF/MANIFEST.MF', f'Manifest-Version: 1.0\r\nPremain-Class: {probe}\r\n\r\n')
        for compiled in staging.glob('*.class'):
            archive.write(compiled, compiled.name)
    game_args = arguments(data['arguments']['game'], variables)
    expected = {'--fml.forgeVersion': '47.4.28', '--fml.mcVersion': '1.20.1', '--launchTarget': 'forgeclient',
                '--quickPlaySingleplayer': WORLD, '--gameDir': str(game)}
    if any(game_args[game_args.index(k) + 1] != v for k, v in expected.items()):
        raise ValueError('Unexpected Forge client arguments')
    if port is not None:
        index = game_args.index('--quickPlaySingleplayer')
        game_args[index:index + 2] = ['--quickPlayMultiplayer', f'127.0.0.1:{port}']
    full_args = ['-Xms256m', f'-Xmx{heap}', '-Dfile.encoding=UTF-8', '-Duser.country=US', '-Duser.language=en',
                 f'-javaagent:{agent}', *arguments(data['arguments']['jvm'], variables), data['mainClass'], *game_args]
    args_file = run / 'client.args'
    if port is not None:
        full_args.insert(0, '-Djava.net.preferIPv4Stack=true')
    args_file.write_text('\n'.join('"' + x.replace('\\', '\\\\').replace('"', '\\"') + '"'
                                  for x in full_args) + '\n', encoding='utf-8')
    return args_file


def read(path):
    return path.read_text(encoding='utf-8', errors='replace') if path.is_file() else ''


def test(java, args_file, run, game):
    result = game / 'probe.result'
    request = game / 'probe.request'
    console = run / 'console.log'
    deadline = time.monotonic() + 210
    joined_time = None
    with console.open('wb') as stream, subprocess.Popen([java, '@' + str(args_file)], cwd=game,
            stdout=stream, stderr=subprocess.STDOUT, creationflags=subprocess.CREATE_NO_WINDOW) as proc:
        try:
            while proc.poll() is None and time.monotonic() < deadline:
                if not request.exists():
                    if joined_time is None and USER + ' joined the game' in read(game / 'logs/latest.log'):
                        joined_time = time.monotonic()
                    if joined_time is not None and time.monotonic() - joined_time >= 2:
                        request.touch(exist_ok=False)
                if read(result).startswith('FAILED'):
                    break
                time.sleep(0.5)
        finally:
            if proc.poll() is None:
                proc.kill()
            proc.wait()
    log = read(game / 'logs/latest.log')
    evidence = {'probe': read(result).strip(), 'integrated_server_started': 'Starting integrated minecraft server' in log,
                'player_joined': USER + ' joined the game' in log,
                'server_saved': 'Saving chunks for level' in log, 'exit': proc.returncode}
    passed = evidence['probe'] == CHECK and all(evidence[k] for k in ('integrated_server_started', 'player_joined', 'server_saved'))
    return {'passed': bool(passed and proc.returncode == 0), **evidence}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['java', 'version-json', 'client-jar', 'libraries', 'assets', 'gate-run', 'addon', 'waystones', 'balm']:
        parser.add_argument('--' + name, type=Path, required=True)
    parser.add_argument('--run-name', default='client-' + str(time.time_ns()))
    opts = parser.parse_args()
    if os.name != 'nt' or re.fullmatch(r'client-[A-Za-z0-9-]+', opts.run_name) is None:
        parser.error('Windows x64 and a fresh client-* run directory are required')
    java = opts.java.resolve(strict=True)
    version = subprocess.run([java, '-version'], capture_output=True, text=True, check=True).stderr.splitlines()[0]
    if 'version "17.' not in version:
        parser.error('Use a JDK 17 executable')
    gate = opts.gate_run.resolve(strict=True)
    if gate.parent != GATES.resolve():
        parser.error('Supply an isolated gate run under development/gate-test')
    proof = json.loads((gate / 'summary.json').read_text(encoding='utf-8'))
    if proof['addon_sha256'] != sha256(opts.addon) or not any(c['case'] == 'no-maps' and c['passed'] for c in proof['cases']):
        parser.error('Run forge_dependency_gate.py with this jar first')
    world_meta = gate / 'no-maps/gate-world/level.dat'
    run = GATES / opts.run_name
    run.mkdir(exist_ok=False)
    print(f'Test directory: {run}', flush=True)
    game = run / 'client'
    mods = game / 'mods'
    mods.mkdir(parents=True)
    jars = [opts.addon, opts.waystones, opts.balm]
    for jar in jars:
        shutil.copyfile(jar, mods / jar.name)
    local_world = game / 'saves' / WORLD
    local_world.mkdir(parents=True)
    shutil.copyfile(world_meta, local_world / 'level.dat')
    (game / 'options.txt').write_text('version:3465\nlang:en_us\ntutorialStep:none\nonboardAccessibility:false\n'
                                      'pauseOnLostFocus:false\nrenderDistance:2\nsimulationDistance:5\n', encoding='ascii')
    args_file = make_args(opts, game, run, java)
    result = test(java, args_file, run, game)
    summary = {'forge': '1.20.1-47.4.28', 'java': version, 'addon_sha256': sha256(opts.addon),
               'mods': [j.name for j in jars], 'world_source': 'isolated no-maps gate metadata', **result}
    text = json.dumps(summary, indent=2, ensure_ascii=False) + '\n'
    (run / 'summary.json').write_text(text, encoding='utf-8')
    print(text, flush=True)
    return 0 if result['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
