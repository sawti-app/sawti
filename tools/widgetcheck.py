#!/usr/bin/env python3
"""Every id the widget provider touches must exist in the layout it touches it on.

A RemoteViews action on a missing id does not fail when it is built; it throws when the launcher
applies it, and the launcher draws "An error occurred when loading widget". So the provider's
R.id references are read out of the source and matched against each layout.
"""
import re, sys, pathlib

SRC = pathlib.Path('app/src/main/java/com/mostafa/music/Widget.kt')
RES = pathlib.Path('app/src/main/res/layout')
src = SRC.read_text()
used = set(re.findall(r'R\.id\.(w_\w+)', src))
tall_only = {'w_prev', 'w_like', 'w_queue', 'w_playlist'}
common = used - tall_only

def ids(path):
  return set(re.findall(r'@\+id/(w_\w+)', pathlib.Path(path).read_text()))

bad = 0
for layout, need in ((RES / 'widget_4x1.xml', common), (RES / 'widget_4x2.xml', used)):
  have = ids(layout)
  missing = sorted(need - have)
  print(f'{layout}: {len(have)} ids, provider needs {len(need)} -> ' +
        ('OK' if not missing else 'MISSING ' + ', '.join(missing)))
  bad += len(missing)
print('RESULT OK: every id the provider sets exists in its layout' if not bad
      else f'RESULT FAIL: {bad} missing ids')
sys.exit(1 if bad else 0)
