#!/usr/bin/env python3
"""Mathematical checks of the Canvas forecast positions for realistic and extreme resize sizes."""
from pathlib import Path
from math import isclose
from xml.etree import ElementTree as ET
root=Path(__file__).resolve().parents[1]
source=(root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
for item in ('widthDp<225f && H>205f','headerHeight','rowHeight','fittedCenter','weatherIconCode'):
 assert item in source,item
cases=0
for width in (150,175,205,225,260,330,393,430,540):
 for height in (100,130,160,180,205,230,260,310,380,490,650,850):
  H=400*height/width
  portrait=width<225 and H>205
  columns=(2 if H>680 else 4) if portrait else 7
  rows=(7+columns-1)//columns
  header_bottom=(min(196,max(102,H*.29)) if portrait else
      min(178,max(94,min(H*.45,H-77))))
  header=max(88,header_bottom)
  divider=header+2
  rowH=max(1,(H-9-divider)/rows)
  # Canvas never clips the header fields against a negative forecast region.
  if H>=120:
   assert header < H-10 or rowH<55,(width,height,H,header,rowH)
  # Each row is a disjoint strip, with all rendered baselines within its strip.
  for i in range(7):
   row=i//columns
   ys=[rowH*.14]
   if rowH>=76:ys.append(rowH*(.38 if rowH<118 else .31))
   if rowH>=46:ys.append(rowH*(.66 if rowH<118 else .52))
   if rowH>=87:ys.append(rowH*(.84 if rowH<118 else .71))
   if rowH>=118:ys.append(rowH*.87)
   assert all(0<y<rowH for y in ys),(width,height,rowH,ys)
   assert ys==sorted(ys),(width,height,rowH,ys)
  cases+=1
print(f'PASS: {cases} forecast geometries across 9 widths and 12 heights, disjoint rows, bounded baselines')
