"""Exercise real Forge UI and Waystones travel in a fresh disposable Windows client.

--gate-run supplies only a newly generated no-maps gate's level.dat. --pack-mods
optionally links a launcher's mod jars read-only as source material. That launcher's
game directory, configurations, world and user data are never used as the client.
"""

import argparse
from collections import Counter
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import time
import tomllib
import zipfile

import client_dependency_smoke as base


PACK_MAP_SETTINGS = {
    'minimapSize': 64, 'minimapPixelsPerBlock': 2.0, 'minimapCorner': 'TOP_LEFT',
    'minimapShape': 'SQUARE', 'minimapLockNorth': True, 'waypointsOnMap': True,
    'waypointMapSize': 60, 'waypointMinimapSize': 60,
}


def mod_ids(jar):
    with zipfile.ZipFile(jar) as archive:
        try:
            metadata = archive.read('META-INF/mods.toml').decode('utf-8-sig')
        except KeyError:
            return set()
    return {entry['modId'] for entry in tomllib.loads(metadata)['mods']}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['java', 'version-json', 'client-jar', 'libraries', 'assets', 'gate-run', 'addon', 'waystones', 'balm']:
        parser.add_argument('--' + name, type=Path, required=True)
    parser.add_argument('--pack-mods', type=Path)
    parser.add_argument('--cataclysm', type=Path, nargs=4, metavar=('DIMENSIONS', 'CATACLYSM', 'LIONFISH', 'CURIOS'))
    parser.add_argument('--shader-archive', type=Path, help='stage a matching input archive for the pack’s Euphoria Patcher')
    parser.add_argument('--diorama', type=Path, help='Exercise the bound fullscreen-map key, travel, and rest in this Diorama build.')
    parser.add_argument('--baseline', action='store_true', help='only test the previous version’s Forge list registration')
    parser.add_argument('--inventory-return', action='store_true', help='test the NEAREST inventory button without a map mod')
    parser.add_argument('--compact', action='store_true', help='exercise the 320 x 240 minimum GUI at scale 4')
    parser.add_argument('--language', choices=['en_us','zh_cn'], default='en_us')
    opts = parser.parse_args()
    if opts.cataclysm and (opts.pack_mods or opts.baseline or opts.inventory_return):
        parser.error('--cataclysm requires a standalone candidate without --inventory-return.')
    if opts.baseline and opts.diorama:
        parser.error('--diorama requires a candidate with map travel and rest.')
    if opts.inventory_return and (opts.baseline or opts.diorama or opts.pack_mods):
        parser.error('--inventory-return requires the standalone add-on with only Waystones and Balm.')
    if opts.shader_archive and (not opts.pack_mods or not opts.shader_archive.is_file() or opts.shader_archive.suffix != '.zip'):
        parser.error('--shader-archive requires a local shader zip and --pack-mods.')
    if os.name != 'nt':
        parser.error('This driver uses Windows Forge launcher libraries and Java 17.')
    java = opts.java.resolve(strict=True)
    java_version = subprocess.run([java, '-version'], capture_output=True, text=True, check=True).stderr.splitlines()[0]
    if 'version "17.' not in java_version:
        parser.error('Use a JDK 17 executable.')
    gate = opts.gate_run.resolve(strict=True)
    if gate.parent != base.GATES.resolve():
        parser.error('Supply an isolated forge_dependency_gate.py run under development/gate-test.')
    proof = json.loads((gate / 'summary.json').read_text(encoding='utf-8'))
    if not any(c['case'] == 'no-maps' and c['passed'] for c in proof['cases']):
        parser.error('The source gate must have generated its isolated no-maps world successfully.')
    if not opts.baseline and proof['addon_sha256'] != base.sha256(opts.addon):
        parser.error('Run the dedicated-server gate with the candidate jar before testing interactions.')

    run = Path(tempfile.mkdtemp(prefix='interaction-', dir=base.GATES))
    print(f'Test directory: {run}', flush=True)
    game = run / 'client'
    mods = game / 'mods'
    mods.mkdir(parents=True)
    excluded = []
    if opts.pack_mods:
        # Exclude this add-on by ID even when another build has a different basename.
        for existing in sorted(opts.pack_mods.glob('*.jar')):
            if 'waystones_better_ui' in mod_ids(existing):
                excluded.append(existing.name)
                continue
            os.link(existing, mods / existing.name)
        jars = [opts.addon]
    else:
        jars = [opts.addon, opts.waystones, opts.balm]
        if opts.cataclysm:
            jars.extend(opts.cataclysm)
            (game / 'test-dimensions').write_text(opts.language, encoding='utf-8')
        if opts.diorama:
            jars.append(opts.diorama)
    for jar in jars:
        shutil.copyfile(jar, mods / jar.name)
    if opts.shader_archive:
        (game / 'shaderpacks').mkdir()
        shutil.copyfile(opts.shader_archive, game / 'shaderpacks' / opts.shader_archive.name)
    if opts.inventory_return:
        (game / 'config').mkdir()
        (game / 'config/waystones-common.toml').write_text('[inventoryButton]\ninventoryButton = "NEAREST"\n', encoding='utf-8')
        (game / 'test-inventory-return').touch()
    if opts.diorama:
        if base.sha256(mods / opts.diorama.name) != base.sha256(opts.diorama):
            raise ValueError('The installed Diorama artifact differs from the requested build.')
        (game / 'test-map-and-rest').touch()
        if opts.pack_mods:
            settings = game / 'diorama' / 'config.json'
            settings.parent.mkdir()
            settings.write_text(json.dumps(PACK_MAP_SETTINGS, indent=2), encoding='utf-8')
    local_world = game / 'saves' / base.WORLD
    local_world.mkdir(parents=True)
    shutil.copyfile(gate / 'no-maps/gate-world/level.dat', local_world / 'level.dat')
    options = f'version:3465\nlang:{opts.language}\ntutorialStep:none\nonboardAccessibility:false\n'
    resolution, gui_scale = ((2400, 1440), 6) if opts.pack_mods else ((1100, 680), 2)
    if opts.compact:
        resolution, gui_scale = (1280, 960), 4
    options += f'pauseOnLostFocus:false\nrenderDistance:3\nsimulationDistance:5\nguiScale:{gui_scale}\nmaxFps:60\n'
    (game / 'options.txt').write_text(options, encoding='ascii')
    if opts.diorama:
        pack = game / 'resourcepacks' / 'icon-test'
        icons = pack / 'assets/probe/textures/waypoint_icons'
        icons.mkdir(parents=True)
        (pack / 'pack.mcmeta').write_text(json.dumps({'pack': {'pack_format': 15, 'description': 'Icon test'}}), encoding='utf-8')
        with zipfile.ZipFile(opts.addon) as jar:
            (icons / 'camp_check.png').write_bytes(jar.read('assets/waystones_better_ui/textures/waypoint_icons/sandy_waystone.png'))
        with (game / 'options.txt').open('a', encoding='ascii') as f:
            print('resourcePacks:["vanilla","file/icon-test"]', file=f)
    if opts.baseline:
        (game / 'baseline-only').touch()
    args_file = base.make_args(opts, game, run, java, 'WaystoneInteractionProbe', resolution, '8G' if opts.pack_mods else '3G')
    log = game / 'logs/latest.log'
    console = run / 'console.log'
    result_file = game / 'probe.result'
    deadline = time.monotonic() + (600 if opts.pack_mods else 240)
    started = False
    with console.open('wb') as stream, subprocess.Popen([java, '@' + str(args_file)], cwd=game, stdout=stream,
            stderr=subprocess.STDOUT, creationflags=subprocess.CREATE_NO_WINDOW) as proc:
        try:
            while proc.poll() is None and time.monotonic() < deadline:
                current_log = base.read(log) if not started else ''
                if opts.cataclysm and 'Found new data pack base_dimension' in current_log:
                    (game / 'probe.world-load').touch(exist_ok=True)
                if not started and base.USER + '[local:' in current_log:
                    time.sleep(2)
                    (game / 'probe.request').touch(exist_ok=False)
                    started = True
                if base.read(result_file).startswith('FAILED'):
                    break
                time.sleep(0.5)
        finally:
            if proc.poll() is None:
                proc.kill()
            code = proc.wait()
    text = base.read(log)
    events = dict(line.split('\t', 1) for line in base.read(game / 'evidence/events.tsv').splitlines())
    # A world-data dump can list the mod as an enabled data pack in a different mod's error.
    errors = [line for line in text.splitlines() if '/ERROR]' in line or '/FATAL]' in line]
    error_sources = Counter()
    for line in errors:
        match = re.search(r'/(?:ERROR|FATAL)\] \[([^/\]]+)', line)
        error_sources[match[1] if match else 'unknown'] += 1
    addon_errors = [line for line in errors if 'waystones_better_ui' in line.replace('"mod:waystones_better_ui"', '')
                    or 'io.github.perarisu.waystonesbetterui.' in line]
    addon_errors.extend(line for line in text.splitlines() if line.lstrip().startswith('at ')
                        and 'io.github.perarisu.waystonesbetterui.' in line)
    report = {'forge': '1.20.1-47.4.28', 'java': java_version, 'language': opts.language, 'baseline': opts.baseline,
              'resolution': resolution, 'requested_gui_scale': gui_scale, 'inventory_return': opts.inventory_return,
              'log_counts': {level: text.count('/' + level + ']') for level in ['WARN', 'ERROR', 'FATAL']},
              'error_sources': dict(error_sources.most_common()), 'addon_error_lines': addon_errors,
              'addon_sha256': base.sha256(opts.addon), 'mod_count': len(list(mods.glob('*.jar'))), 'excluded': excluded,
              'world': 'fresh isolated flat development world', 'integrated_server_started': 'Starting integrated minecraft server' in text,
              'client_joined': started, 'server_saved': 'Saving chunks for level' in text, 'exit': code,
              'probe': base.read(result_file).strip(), 'observations': events,
              'screenshots': sorted(p.name for p in (game / 'evidence').glob('*.png'))}
    report['passed'] = (code == 0 and report['probe'] == 'passed' and report['integrated_server_started'] and started
                        and report['server_saved'] and not addon_errors and report['log_counts']['FATAL'] == 0
                        and events.get('gui_scale') == str(float(gui_scale)))
    if opts.compact:
        report['passed'] = report['passed'] and events.get('gui_size') == '320x240'
    if opts.cataclysm:
        report['cataclysm'] = {jar.name: base.sha256(mods / jar.name) for jar in opts.cataclysm}
        report['passed'] = report['passed'] and 'dimension_search' in events
    if opts.inventory_return:
        report['passed'] = report['passed'] and all('inventory_' + side + '_' + action in events
                                                   for side in ('client', 'server') for action in ('cancel', 'confirm'))
        report['passed'] = report['passed'] and 'restricted_visitor' in events and 'restricted_owner' in events
    if opts.diorama:
        report['diorama'] = {'jar': opts.diorama.name, 'sha256': base.sha256(opts.diorama)}
        if opts.pack_mods:
            report['diorama']['requested_settings'] = PACK_MAP_SETTINGS
            loaded = all(events.get('diorama_' + key) == (value if isinstance(value, str) else json.dumps(value))
                         for key, value in PACK_MAP_SETTINGS.items())
            report['diorama']['settings_verified'] = loaded
            report['passed'] = report['passed'] and loaded
    summary = json.dumps(report, indent=2, ensure_ascii=False) + '\n'
    (run / 'summary.json').write_text(summary, encoding='utf-8')
    print(summary, flush=True)
    return 0 if report['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
