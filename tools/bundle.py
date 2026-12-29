"""Collect the seven independently verified local builds, without publishing anything."""
from pathlib import Path
from hashlib import sha256
from zipfile import ZipFile, ZIP_DEFLATED
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET

versions = [s.split('=')[0] for s in Path('versions.properties').read_text().splitlines() if s]
version = next(s.split('=',1)[1] for s in Path('gradle.properties').read_text().splitlines() if s.startswith('modVersion='))
root = Path('build')/'verified'
root.mkdir(parents=True,exist_ok=True)
contents = []
report = []
for v in versions:
    subprocess.run([sys.executable, 'tools/verify.py',v],check=True)
    path = Path('build')/v
    tests = [ET.parse(f).getroot() for f in (path/'test-results'/'test').glob('TEST-*.xml')]
    assert tests and not any(int(t.attrib[k]) for t in tests for k in ('errors','failures','skipped'))
    report.append(f"{v}   {sum(int(t.attrib['tests']) for t in tests)} tests passed")
    jar = path/'libs'/f'BlockPhone-{version}+{v}.jar'
    shutil.copy2(jar,root/jar.name)
    contents.append(root/jar.name)
(root/'SHA256SUMS').write_text(''.join(f'{sha256(p.read_bytes()).hexdigest()}  {p.name}\n' for p in contents),encoding='utf8',newline='\n')
(root/'TESTS.txt').write_text('\n'.join(report)+'\n',encoding='utf8')
with ZipFile(root/f'BlockPhone-{version}-all.zip','w',ZIP_DEFLATED) as z:
    for f in [*contents,root/'SHA256SUMS',root/'TESTS.txt',Path('LICENSE'),Path('README.md'),Path('docs/testing.md')]:
        z.write(f,f.name)
print('\n'.join(report))
