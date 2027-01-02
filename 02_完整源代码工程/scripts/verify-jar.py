#!/usr/bin/env python3
"""从没有 schema.sql 的独立目录启动交付 Jar，验证内置资源和自动建库。"""
import os
from pathlib import Path
import signal
import sqlite3
import subprocess
import tempfile
import time

root = Path(__file__).resolve().parent.parent
java = Path(os.environ['JAVA_HOME']) / 'bin/java' if os.environ.get('JAVA_HOME') else None
if java is None:
    java = next((root.parent / '.archive/tools').glob('jdk-21*/bin/java'), Path('java'))
jar = root / 'target/dist/lowcarbon-system.jar'
log_path = root / 'target/jar-startup.txt'
with tempfile.TemporaryDirectory(prefix='jar-startup-', dir=root / 'target') as work:
    with log_path.open('w') as log:
        process = subprocess.Popen(
            ['xvfb-run', '-a', str(java), '-jar', str(jar)],
            cwd=work, stdout=log, stderr=subprocess.STDOUT, start_new_session=True,
        )
        try:
            for _ in range(150):
                if process.poll() is not None:
                    raise RuntimeError('Jar 提前退出，详见 ' + str(log_path))
                if '主窗口启动完成' in log_path.read_text():
                    break
                time.sleep(0.1)
            else:
                raise RuntimeError('窗口启动超时')
            with sqlite3.connect(Path(work) / 'lowcarbon.db') as connection:
                tables = {row[0] for row in connection.execute(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name != 'sqlite_sequence'")}
                assert tables == {'user', 'category', 'item', 'transaction_record', 'review', 'favorite', 'item_image'}
                assert connection.execute('SELECT COUNT(*) FROM category').fetchone()[0] == 4
                assert connection.execute('SELECT COUNT(*) FROM user').fetchone()[0] == 0
            assert '从 classpath 加载 schema.sql' in log_path.read_text()
            print('JAR_STARTUP_PASS: manifest main, visible window, bundled schema, 7 tables, 4 categories, 0 users')
        finally:
            os.killpg(process.pid, signal.SIGTERM)
            process.wait(timeout=5)
