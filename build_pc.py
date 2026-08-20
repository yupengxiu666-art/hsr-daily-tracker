#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
PC 端打包脚本：把 hsr_tracker.py 打包成 Windows 可执行文件 (.exe)
需要安装 PyInstaller：pip install pyinstaller
"""

import os
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).parent.resolve()
DIST_DIR = ROOT / "dist" / "pc"
BUILD_DIR = ROOT / "build" / "pc"


def run(cmd, cwd=None):
    print(f">>> {' '.join(cmd)}")
    subprocess.run(cmd, cwd=cwd or ROOT, check=True)


def main():
    # 清理旧产物
    if DIST_DIR.exists():
        shutil.rmtree(DIST_DIR)
    if BUILD_DIR.exists():
        shutil.rmtree(BUILD_DIR)

    DIST_DIR.mkdir(parents=True, exist_ok=True)

    # PyInstaller 命令
    cmd = [
        sys.executable,
        "-m",
        "PyInstaller",
        "--name", "HSR_DailyTracker",
        "--onefile",
        "--console",
        "--distpath", str(DIST_DIR),
        "--workpath", str(BUILD_DIR),
        "--specpath", str(BUILD_DIR),
        "--add-data", f"{ROOT / 'config.json'}{os.pathsep}.",
        str(ROOT / "hsr_tracker.py"),
    ]
    run(cmd)

    # 复制配置文件到输出目录，方便用户修改
    shutil.copy(ROOT / "config.json", DIST_DIR / "config.json")

    print(f"\n打包完成：{DIST_DIR / 'HSR_DailyTracker.exe'}")
    print(f"配置文件：{DIST_DIR / 'config.json'}")


if __name__ == "__main__":
    main()
