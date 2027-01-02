#!/usr/bin/env python3
"""按课程清单同步六项交付物；排除工具缓存和运行数据库。"""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import hashlib
import shutil
import sqlite3
import xml.etree.ElementTree as ET

project = Path(__file__).resolve().parent.parent
root = project.parent
folders = [root / name for name in (
    '01_课程设计报告', '02_完整源代码工程', '03_JUnit测试用例',
    '04_数据库初始化脚本', '05_Jar交付包', '06_用户部署使用说明书',
)]
if project != folders[1] or not all(path.is_dir() for path in folders):
    raise SystemExit('请在完整的六项交付目录中运行；本脚本不影响 Maven 独立构建。')
jar = project / 'target/dist/lowcarbon-system.jar'
reports = project / 'target/surefire-reports'
if not jar.is_file() or not reports.is_dir():
    raise SystemExit('请先执行 mvn package，确保测试报告和交付 Jar 已生成。')
suites = [ET.parse(path).getroot() for path in sorted(reports.glob('TEST-*.xml'))]
if not suites:
    raise SystemExit('未找到 Surefire 测试结果。')
totals = {key: sum(int(suite.get(key, '0')) for suite in suites)
          for key in ('tests', 'failures', 'errors', 'skipped')}
if totals['failures'] or totals['errors'] or totals['skipped']:
    raise SystemExit('测试未全部通过，请先处理测试结果。')

shutil.copytree(project / 'src/test', folders[2] / 'src/test', dirs_exist_ok=True)
result_dir = folders[2] / '测试结果'
result_dir.mkdir(exist_ok=True)
for path in reports.iterdir():
    if path.is_file() and (path.name.startswith('TEST-') or path.suffix == '.txt'):
        shutil.copy2(path, result_dir / path.name)
for file, name in [('jar-startup.txt', 'Jar启动检查.txt'), ('javac-lint.txt', '编译器检查.txt')]:
    if (project / 'target' / file).exists():
        shutil.copy2(project / 'target' / file, result_dir / name)
shutil.copy2(project / 'schema.sql', folders[3] / 'schema.sql')
shutil.copy2(folders[5] / '用户部署使用说明书.md', project / 'docs/部署使用说明书.md')
for name in ['lowcarbon-system.jar', 'schema.sql', 'run.bat', 'run.ps1', 'run.sh']:
    shutil.copy2(project / 'target/dist' / name, folders[4] / name)
shutil.copy2(folders[5] / '用户部署使用说明书.md', folders[4] / '使用说明.md')

# 提交材料必须可以在不附带业务数据的情况下初始化。
connection = sqlite3.connect(':memory:')
connection.executescript((project / 'schema.sql').read_text(encoding='utf-8'))
assert connection.execute('SELECT COUNT(*) FROM user').fetchone()[0] == 0
assert connection.execute('SELECT COUNT(*) FROM category').fetchone()[0] == 4
connection.close()
assert not list(folders[4].glob('*.db'))
assert (project / 'schema.sql').read_bytes() == (folders[3] / 'schema.sql').read_bytes()

text = '# JUnit 测试说明\n\n'
text += '测试源码位于 `src/test/java/`，与 Maven 工程中的同名目录一致。\n'
text += '用例需要被测工程及依赖，不能把该目录作为单独 Maven 工程运行。\n\n'
text += '## 运行方法\n\n在 `02_完整源代码工程/` 目录执行 `mvn test`。\n\n'
text += '| 测试类 | 用例 | 失败 | 错误 | 跳过 |\n|---|---:|---:|---:|---:|\n'
for suite in suites:
    text += '| ' + suite.get('name', '') + ' | ' + ' | '.join(
        suite.get(key, '0') for key in ('tests', 'failures', 'errors', 'skipped')) + ' |\n'
text += '| 合计 | ' + ' | '.join(str(totals[key]) for key in ('tests', 'failures', 'errors', 'skipped')) + ' |\n\n'
text += '原始 XML 与文本结果保存在 `测试结果/`，不代表已经统计行覆盖率。\n'
text += 'Jar 启动检查验证独立目录、内置 schema、七张表、四个分类和零初始用户。\n'
text += '编译器检查可能保留 Swing 序列化和构造期引用警告，详见对应日志。\n'
(folders[2] / '测试说明.md').write_text(text, encoding='utf-8')

source_zip = project / '完整源代码工程.zip'
source_files = [project / name for name in ('pom.xml', 'schema.sql', 'README.md', '.gitignore',
                                          'run.bat', 'run.ps1', 'run.sh')]
for name in ('src', 'scripts', 'docs'):
    source_files.extend(path for path in (project / name).rglob('*') if path.is_file())
with ZipFile(source_zip, 'w', ZIP_DEFLATED) as archive:
    for path in sorted(source_files):
        archive.write(path, 'lowcarbon-campus/' + path.relative_to(project).as_posix())

manifest = ['# 交付文件校验\n', '| 文件 | 字节数 | SHA-256 |', '|---|---:|---|']
for name in ['lowcarbon-system.jar', 'schema.sql', 'run.bat', 'run.ps1', 'run.sh', '使用说明.md']:
    path = folders[4] / name
    manifest.append(f'| {name} | {path.stat().st_size} | {hashlib.sha256(path.read_bytes()).hexdigest()} |')
(folders[4] / '文件校验.md').write_text('\n'.join(manifest) + '\n', encoding='utf-8')

output = root / '提交材料.zip'
with ZipFile(output, 'w', ZIP_DEFLATED) as archive:
    archive.write(root / 'README.md', 'README.md')
    for directory in folders:
        for path in sorted(directory.rglob('*')):
            relative = path.relative_to(directory)
            if not path.is_file() or 'target' in relative.parts or '__pycache__' in relative.parts:
                continue
            if path.suffix in ('.db', '.class', '.log') or path.name.endswith(('-wal', '-shm', '-journal')):
                continue
            archive.write(path, path.relative_to(root).as_posix())
print('交付整理完成：', output)
print('JUnit：', totals)
