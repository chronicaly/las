"""Prepare one exact-version source tree. Java variants live next to their shared source in templates."""
import json
from variants import source_for
import sys
from pathlib import Path

target, output = sys.argv[1:3]
verify = sys.argv[3:4] == ["true"]
ports = Path(__file__).resolve().parent
source = ports.parent / 'src' / 'main'
spec = json.loads((ports / 'targets.json').read_text())[target]
destination = Path(output)
for item in source.rglob('*'):
    if not item.is_file():
        continue
    relative = item.relative_to(source)
    text = item.read_text(encoding='utf-8-sig')
    if item.name == 'fabric.mod.json':
        info = json.loads(text)
        info['version'] = '0.1.1+' + target
        info['depends'].update(minecraft=target, ias=spec['iasVersion'], java='>=21' if target.startswith('1.') else '>=25')
        info['depends']['fabric-api'] = '>=' + spec['api'].split('+')[0]
        if verify:
            info["entrypoints"]["client"].append("me.xchro.liveswitcher.ui.PortSmoke")
        text = json.dumps(info, indent=2)
    if item.name == 'liveswitcher.mixins.json' and target.startswith('1.'):
        text = text.replace('JAVA_25', 'JAVA_21')
    if item.suffix == ".java":
        text = source_for(target, item.name, text)
    out = destination / relative
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(text, encoding='utf-8')


if verify:
    test = (ports / 'templates' / 'PortSmoke.java').read_text()
    if target != '26.3':
        test = test.replace('InputConstants.Type.KEYBOARD', 'InputConstants.Type.KEYSYM')
    if target.startswith('1.') and target not in ('1.21.10', '1.21.11'):
        test = test.replace('.onPress(null)', '.onPress()')
    out = destination / 'java/me/xchro/liveswitcher/ui/PortSmoke.java'
    out.write_text(source_for(target, 'PortSmoke.java', test), encoding='utf-8')
