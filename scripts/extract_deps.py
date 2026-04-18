import re
from pathlib import Path
from xml.etree import ElementTree as ET
import sys
path = Path('d:/SpringBoot/ProManage/pom.xml')
text = path.read_text(encoding='utf-8')
lines = text.splitlines()
# build property map
root = ET.fromstring(text)
namespaces = {'ns': 'http://maven.apache.org/POM/4.0.0'}
props = {}
for p in root.findall('.//ns:properties/*', namespaces):
    tag = p.tag
n
# manual properties due to ElementTree tag names
props = {child.tag.split('}')[-1]: child.text.strip() if child.text else '' for child in root.find('ns:properties', namespaces) or []}
# find dependency blocks and line numbers
pattern = re.compile(r'<dependency>')
results = []
for i, line in enumerate(lines, start=1):
    if pattern.search(line):
        # capture block until </dependency>
        block = [line]
        j = i
        while j < len(lines) and '</dependency>' not in lines[j-1]:
            block.append(lines[j])
            j += 1
        block_text = '\n'.join(block)
        group = re.search(r'<groupId>([^<]+)</groupId>', block_text)
        art = re.search(r'<artifactId>([^<]+)</artifactId>', block_text)
        ver = re.search(r'<version>([^<]+)</version>', block_text)
        if group and art and ver:
            version = ver.group(1).strip()
            if version.startswith('${') and version.endswith('}'):
                prop = version[2:-1]
                if prop in props and props[prop]:
                    version = props[prop]
                else:
                    version = None
            if version:
                results.append((i, group.group(1).strip(), art.group(1).strip(), version))
for r in results:
    print(f'{r[0]} {r[1]}:{r[2]}:{r[3]}')
