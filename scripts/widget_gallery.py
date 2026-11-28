#!/usr/bin/env python3
"""Compatibility entrypoint for the redesigned v0.5.3 launcher thumbnails.
Requires Pillow and Noto Sans to regenerate the images.
"""
from pathlib import Path
import runpy
runpy.run_path(str(Path(__file__).with_name('generate-v053-widget-previews.py')),run_name='__main__')
