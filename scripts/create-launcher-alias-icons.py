#!/usr/bin/env python3
"""Compatibility entrypoint. Launcher branding is STATIC from v0.7.6 onward."""
from pathlib import Path
import runpy
runpy.run_path(str(Path(__file__).with_name('create-static-app-icon-v076.py')),run_name='__main__')
