#!/usr/bin/env bash
# 将双端源码、资源、构建脚本和预览图打包为一个 ZIP。
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ "${1:-}" == "--out" ]]; then shift; fi
python3 - "${1:-dist/yibei2.0-github.zip}" <<'PYTHON'
from pathlib import Path
import sys, zipfile
out = Path(sys.argv[1]).resolve()
if out.suffix != '.zip':
    raise SystemExit('请为输出文件使用 .zip 后缀')
out.parent.mkdir(parents=True, exist_ok=True)
sources = ['app/src', 'gradle', 'ios/BeanBook', 'ios/BeanBook.xcodeproj',
           'ios/scripts', '.github/workflows', 'assets/readme']
files = [Path(name) for name in ['README.md', '.gitignore', 'THIRD_PARTY_NOTICES.txt',
    'build.gradle.kts', 'settings.gradle.kts', 'gradle.properties', 'gradlew', 'gradlew.bat',
    'app/build.gradle.kts', 'ios/.gitignore', 'ios/README-IOS.md', 'docs/RELEASE-2.0.md',
    'docs/performance/scroll-54.csv', 'docs/performance/device-60.csv',
    'tools/measure-scroll.py', 'tools/package-github.sh', 'tools/package-release.sh']]
if Path('app/proguard-rules.pro').is_file():
    files.append(Path('app/proguard-rules.pro'))
for folder in sources:
    files.extend(sorted(Path(folder).rglob('*')))
blocked = {'.DS_Store', 'local.properties', 'keystore.properties', 'xcuserdata', 'build',
           '.gradle', '.git', 'signing', '__pycache__', '.env'}
with zipfile.ZipFile(out, 'w', compression=zipfile.ZIP_DEFLATED) as archive:
    for path in files:
        if path.is_dir() or path.is_symlink() or blocked.intersection(path.parts):
            continue
        if path.suffix.lower() in {'.jks','.keystore','.p12','.mobileprovision','.log','.apk','.ipa','.zip','.pem','.key'}:
            continue
        archive.write(path, 'yibei2.0/' + path.as_posix())
print(out)
PYTHON
