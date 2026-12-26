#!/usr/bin/env python3
"""Export the product-only tree to an EMPTY directory. Does not commit, change refs or push."""
import argparse
import re
import subprocess
from pathlib import Path
import tomllib

MODULES = {"client-android", "protocol", "client-core", "client-texts", "client-okhttp", "client-jvm", "server", "client-tui", "client-desktop"}
ROOT_FILES = {".editorconfig", ".gitattributes", ".gitignore", "README.md", "LICENSE", "build.gradle.kts", "settings.gradle.kts", "gradlew", "gradlew.bat"}

def product_file(path):
    parts = Path(path).parts
    return (path == "client-android/proguard-rules.pro" or path in ROOT_FILES or path == ".github/workflows/build.yml"
            or path in {"branding/screens/chat.png", "branding/screens/narrow.png", "branding/screens/roles.png", "branding/screens/dark.png"}
            or path in {"branding/joint-icon-256.png", "branding/joint-logo-512.png"}
            or path.startswith(("gradle/", "packaging/linux/"))
            or (parts[0] in MODULES and (len(parts) == 2 and parts[1] == "build.gradle.kts"
                                       or len(parts) >= 4 and parts[1:3] == ("src", "main"))))

def gradle_product(path, text):
    # Dev-only blocks have explicit stable headings; missing headings must not silently export them.
    if path == "build.gradle.kts":
        start = text.index('// Simulated LAN test on Linux:')
        end = text.index('// Source check (card 7.1', start)
        text = text[:start] + text[end:]
        start = text.index('        tasks.withType<Test>().configureEach')
        end = text.index('\n    }\n}', start)
        text = text[:start] + text[end:]
    elif path == "client-android/build.gradle.kts":
        start = text.index('    sourceSets {')
        text = text[:start] + text[text.index('\n}', start):]
        text = re.sub(r'^.*(?:testInstrumentationRunner|androidTestImplementation|ui.test.manifest).*\n', '', text, flags=re.M)
    elif path == "client-core/build.gradle.kts":
        text = text[:text.index('// Network check: real mDNS')]
    elif path in {"client-tui/build.gradle.kts", "client-desktop/build.gradle.kts"}:
        text = text[:text.index('// The server JAR, for the')]
    elif path == "server/build.gradle.kts":
        text = text[:text.index('// ProtocolDocTest compares')]
    text = re.sub(r'^.*(?:testImplementation|testFixturesImplementation|testRuntimeOnly)\(.*\n', '', text, flags=re.M)
    text = text.replace('    // Test helpers shared with other modules\' tests (ServerProcess).\n    `java-test-fixtures`\n', '')
    text = text.replace('    // The integration tests talk to the server through the real client library.\n', '')
    text = text.replace('    // Shows JmDNS warnings in the test output (see src/test/resources/simplelogger.properties).\n', '')
    # Point readers to the dev docs; no dangling local documentation paths in the product tree.
    text = text.replace('see docs/platforms.md', 'see the dev branch documentation')
    text = text.replace('see scripts/lan-sim.sh', 'see the dev branch simulation')
    return text.rstrip() + '\n'

def export(ref, target):
    if target.exists() and any(target.iterdir()): raise ValueError("Output directory must be empty")
    target.mkdir(parents=True, exist_ok=True)
    entries = subprocess.check_output(["git", "ls-tree", "-r", "-z", ref]).split(b"\0")
    files = {}
    for entry in filter(None, entries):
        header, name = entry.split(b"\t", 1); mode, _, oid = header.decode().split(); path = name.decode()
        if not product_file(path): continue
        data = subprocess.check_output(["git", "cat-file", "blob", oid])
        if path.endswith('.gradle.kts'): data = gradle_product(path, data.decode()).encode()
        elif path == '.github/workflows/build.yml':
            text = data.decode();start = text.index('      - name: Check publication privacy');end = text.index('      - uses: actions/setup-java', start)
            data = (text[:start] + text[end:]).replace('Build and test', 'Build application').encode()
        elif path == '.gitignore':
            data += b'\n# Development material is published on dev only.\ndocs/\ngraphify-out/\nscripts/\nAGENTS.md\nCLAUDE.md\n**/src/test/\n**/src/testFixtures/\n'
        files[path] = data
        dest = target/path; dest.parent.mkdir(parents=True, exist_ok=True); dest.write_bytes(data)
        dest.chmod(0o755 if mode == '100755' else 0o644)
    # Remove unused test-only catalog entries without changing any runtime version.
    catalog = tomllib.loads(files['gradle/libs.versions.toml'].decode())
    texts = '\n'.join(v.decode() for k,v in files.items() if k.endswith('.gradle.kts'))
    libs = {k:v for k,v in catalog['libraries'].items() if 'libs.'+k.replace('-', '.') in texts}
    plugins = {k:v for k,v in catalog['plugins'].items() if 'libs.plugins.'+k.replace('-', '.') in texts}
    needed = {v['version']['ref'] for v in [*libs.values(),*plugins.values()] if isinstance(v.get('version'),dict)}
    needed |= {k for k in catalog['versions'] if 'libs.versions.'+k.replace('-', '.') in texts}
    lines = ['# Runtime/build versions; full development catalog is on dev.', '[versions]']
    lines += [f'{k} = "{v}"' for k,v in catalog['versions'].items() if k in needed]
    for title, entries in [('libraries',libs),('plugins',plugins)]:
        lines += ['', '['+title+']']
        for key,value in entries.items():
            attrs=[]
            for k,v in value.items():
                attrs.append(f'{k}.ref = "{v["ref"]}"' if isinstance(v,dict) else f'{k} = "{v}"')
            lines.append(key+' = { '+', '.join(attrs)+' }')
    (target/'gradle/libs.versions.toml').write_text('\n'.join(lines)+'\n')
    assert all((target/k).read_bytes() == v for k,v in files.items() if '/src/main/' in k)
    print('Exported',len(files),'product files; runtime source bytes preserved')

if __name__ == '__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('output', type=Path)
    parser.add_argument('--ref', default='HEAD')
    args=parser.parse_args()
    export(args.ref,args.output)
