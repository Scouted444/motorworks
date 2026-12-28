"""Works out what the next release is called, from the top entry of CHANGELOG.md.
usage: version.py [notes file]     tags that exist already are read from stdin, one per line
Prints version=... and title=... for GitHub Actions, and writes the entry's text to the notes file.
If the top version is out already, this is a small fix on top of it: the third number goes up."""
import re, sys
from pathlib import Path

text = (Path(__file__).resolve().parent.parent / 'CHANGELOG.md').read_text(encoding='utf-8')
top = re.search(r'^## (\d+)\.(\d+)\.(\d+)(?:: *(.+?))? *\n(.*?)(?=^## |\Z)', text, re.M | re.S)
if not top: sys.exit('CHANGELOG.md has no "## 1.2.3: Name" entry')
major, minor, patch = map(int, top.group(1, 2, 3))
name, notes = top[4], top[5].strip()
out = {t.strip().split('/')[-1] for t in ([] if sys.stdin.isatty() else sys.stdin)}
taken = [int(m[1]) for t in out if (m := re.fullmatch(rf'v{major}\.{minor}\.(\d+)', t))]
fix = bool(taken) and max(taken) >= patch
if fix: patch = max(taken) + 1
version = f'{major}.{minor}.{patch}'
print(f'version={version}')
print(f'title=Motorworks {version}' + (f': {name}' if name and not fix else ''))
print(f'fix={str(fix).lower()}')
if len(sys.argv) > 1: Path(sys.argv[1]).write_text(notes + '\n', encoding='utf-8')
