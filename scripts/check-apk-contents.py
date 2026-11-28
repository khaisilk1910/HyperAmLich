#!/usr/bin/env python3
"""Validate APK Rust/JNI loadability prerequisites, not only ELF magic bytes.

Checks: both shared libraries per ABI, ZIP compression (extraction packaging),
ELF machine class, exported JNI/Rust dynamic symbols, linker dependencies, and
16 KiB ELF load segment alignment for 64-bit ABIs.

A real Android device launch test is still required to confirm loading.
"""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
from tempfile import TemporaryDirectory
import re
import subprocess
import sys

apk = Path(sys.argv[1]) if len(sys.argv) > 1 else Path('android/app/build/outputs/apk/debug/app-debug.apk')
if not apk.is_file():
    raise SystemExit(f'APK not found: {apk}')

abis = {'arm64-v8a': ('ELF64', 'AArch64'), 'armeabi-v7a': ('ELF32', 'ARM'),
        'x86_64': ('ELF64', 'Advanced Micro Devices X86-64')}
bridge_exports = ['Java_com_hyperlicham_app_NativeCalendar_' + name for name in
                  ('dayJson', 'monthJson', 'convertJson', 'rangeJson',
                   'normalizeStateNative', 'scheduleNative')]
rust_exports = ['hyper_' + name for name in
                ('day_json', 'month_json', 'convert_json', 'range_json',
                 'normalize_state_json', 'schedule_json', 'free_string')]

def readelf(*arguments):
    try:
        proc = subprocess.run(['readelf', '-W', *map(str, arguments)],
                              capture_output=True, text=True, check=True)
        return proc.stdout
    except (OSError, subprocess.CalledProcessError) as ex:
        raise SystemExit(f'readelf failed: {ex}') from ex

with ZipFile(apk) as archive, TemporaryDirectory(prefix='hyper-apk-') as temp:
    names = set(archive.namelist())
    required = {'AndroidManifest.xml', 'assets/index.html',
                'assets/app.css', 'assets/app.js'}
    for abi in abis:
        for lib in ('libhypercalendar.so', 'libhyperbridge.so'):
            required.add(f'lib/{abi}/{lib}')
    missing = sorted(required - names)
    if missing:
        raise SystemExit('APK missing required files:\n' + '\n'.join(missing))

    for abi, (elf_class, machine) in abis.items():
        for lib in ('libhypercalendar.so', 'libhyperbridge.so'):
            path = f'lib/{abi}/{lib}'
            entry = archive.getinfo(path)
            # useLegacyPackaging=true and extractNativeLibs=true: the library
            # should be extracted at installation, avoiding ZIP load alignment.
            if entry.compress_type != ZIP_DEFLATED:
                raise SystemExit(f'{path}: expected compressed .so (extraction mode)')
            destination = Path(temp) / abi / lib
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(archive.read(path))
            if destination.read_bytes()[:4] != b'\x7fELF':
                raise SystemExit(f'Invalid native ELF: {path}')
            header = readelf('-h', destination)
            if not re.search(r'Class:\s+' + elf_class, header):
                raise SystemExit(f'{path}: unexpected ELF class, expected {elf_class}')
            if not re.search(r'Machine:\s+' + re.escape(machine), header):
                raise SystemExit(f'{path}: wrong ELF machine, expected {machine}')
            symbols = readelf('--dyn-syms', destination)
            expected = rust_exports if lib == 'libhypercalendar.so' else bridge_exports
            for symbol in expected:
                if not re.search(r'\b' + re.escape(symbol) + r'\b', symbols):
                    raise SystemExit(f'{path}: missing dynamic export {symbol}')
            dynamic = readelf('-d', destination)
            needed = re.findall(r'\(NEEDED\).*?\[([^]]+)\]', dynamic)
            if any('/' in dependency for dependency in needed):
                raise SystemExit(f'{path}: DT_NEEDED contains device-invalid absolute path: {needed}')
            sonames = re.findall(r'\(SONAME\).*?\[([^]]+)\]', dynamic)
            if lib not in sonames:
                raise SystemExit(f'{path}: expected SONAME {lib}; got {sonames}')
            if lib == 'libhyperbridge.so' and 'libhypercalendar.so' not in needed:
                raise SystemExit(f'{path}: bridge does not link Rust library')
            if 'libc++_shared.so' in needed and f'lib/{abi}/libc++_shared.so' not in names:
                raise SystemExit(f'{path}: missing C++ shared runtime dependency')
            if abi != 'armeabi-v7a':
                segments = [line.split() for line in
                            readelf('-l', destination).splitlines()
                            if line.lstrip().startswith('LOAD ')]
                if not segments:
                    raise SystemExit(f'{path}: no loadable ELF segments')
                alignments = [int(segment[-1], 16) for segment in segments]
                if min(alignments) < 0x4000:
                    raise SystemExit(f'{path}: ELF LOAD segments not 16 KiB aligned: {alignments}')
            print(f'PASS: {path} — exports, dependencies, ELF alignment checked')
print('PASS: APK includes UI + Rust/JNI libraries with device-loader prerequisites')
