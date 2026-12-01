#!/usr/bin/env python3
"""Validate model assets without a Minecraft runtime."""
import json, pathlib, struct, math
root=pathlib.Path(__file__).resolve().parents[1]/'src/main/resources/assets/engineeringlogbook'
models=root/'models/item'
closed=json.loads((models/'engineers_logbook.json').read_text()); front=json.loads((models/'engineers_logbook_firstperson.json').read_text())
assert closed['elements'][:14]==front['elements'][:14], 'book itself changed'
assert closed['display']==front['display'], 'hand transformations changed'
assert len(closed['elements'])==len(front['elements'])
for a,b in zip(closed['elements'][14:],front['elements'][14:]):
 assert abs(a['from'][0]+b['to'][0]-16)<1e-4 and abs(a['to'][0]+b['from'][0]-16)<1e-4
 assert a['from'][1:]==b['from'][1:] and a['to'][1:]==b['to'][1:]
for p in sorted(models.glob('*.json')):
 m=json.loads(p.read_text()); assert m['elements']; textures=m['textures']
 for name,path in textures.items():
  assert path.startswith('engineeringlogbook:'); f=root/'textures'/(path.split(':')[1]+'.png'); assert f.exists(),f
  with f.open('rb') as fp: header=fp.read(24); assert header[:8]==b'\x89PNG\r\n\x1a\n'; w,h=struct.unpack('>II',header[16:24]); assert w>0 and h>0
 for e in m['elements']:
  assert len(e['from'])==len(e['to'])==3
  assert all(-16<=a<=b<=32 for a,b in zip(e['from'],e['to'])),e
  if 'rotation' in e:
   r=e['rotation'];assert r['axis'] in ('x','y','z') and r['angle'] in (-45,-22.5,0,22.5,45),r
   assert len(r['origin'])==3
  for face in e['faces'].values():
   assert face['texture'].removeprefix('#') in textures
   assert len(face['uv'])==4 and all(0<=v<=16 for v in face['uv']),face
 print('PASS model:',p.name,len(m['elements']),'elements')
print('PASS closed geometry and display preserved; front ornaments reflected')
