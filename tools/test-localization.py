"""Check every locale's key parity and literal translation calls (no Minecraft runtime needed)."""
import json,re
from pathlib import Path
root=Path(__file__).resolve().parents[1]
lang=root/'src/main/resources/assets/engineeringlogbook/lang'
source=json.loads((root/'tools/localization-source.json').read_text(encoding='utf8'))
def read(p):
 def unique(pairs):
  d={}
  for k,v in pairs:
   assert k not in d,(p,k)
   d[k]=v
  return d
 return json.loads(p.read_text(encoding='utf8'),object_pairs_hook=unique)
def key(s):
 h=0;b=s.encode('utf-16-be')
 for i in range(0,len(b),2):h=(31*h+int.from_bytes(b[i:i+2],'big'))&0xffffffff
 return 'engineeringlogbook.ui.%08x'%h
files=list(lang.glob('*.json'));reference=read(lang/'en_us.json'); checks=0
for f in files:
 data=read(f);assert data.keys()==reference.keys(),f
 for k,v in data.items():assert isinstance(v,str) and '\ufffd' not in v,(f,k);checks+=1
for p in (root/'src/main/java').rglob('*.java'):
 s=p.read_text(encoding='utf8')
 for lit in re.findall(r'UiText\.(?:t|component)\(("(?:\\.|[^"\\])*")\)',s):
  assert key(json.loads(lit)) in reference,(p,lit);checks+=1
for text in ('Guardar','Ensamblar molino','Buscar material','Cantidad','Nombre del plano','Ajuste cinético'):
 k=key(text);assert reference[k]!=read(lang/'es_es.json')[k];checks+=1
assert key('machine:Molino') in reference
assert reference[key('machine:Molino')]=='Millstone'
print(f'Localization: {len(files)} locale files, {len(source)} UI entries, {checks} checks passed')
