"""Verify the examples against an actual Create 6.0.10 jar supplied by the developer."""
import json, sys, zipfile
with zipfile.ZipFile(sys.argv[1]) as jar:
    def recipe(path): return json.loads(jar.read('data/create/recipe/'+path+'.json'))
    a=recipe('splashing/gravel'); b=recipe('splashing/crushed_raw_iron'); m=recipe('milling/cobblestone')
    assert a['type']=='create:splashing' and a['ingredients']==[{'item':'minecraft:gravel'}]
    assert next(x for x in a['results'] if x['id']=='minecraft:iron_nugget')['chance']==0.125
    assert next(x for x in a['results'] if x['id']=='minecraft:flint')['chance']==0.25
    assert b['ingredients']==[{'item':'create:crushed_raw_iron'}]
    assert next(x for x in b['results'] if x['id']=='minecraft:iron_nugget')['count']==9
    assert m['ingredients']==[{'item':'minecraft:cobblestone'}] and m['results']==[{'id':'minecraft:gravel'}]
    print('Verified: 3 original Create recipe JSON files; gravel washing 12.5%, crushed raw iron washing 9 guaranteed nuggets, cobblestone milling 1 gravel.')
