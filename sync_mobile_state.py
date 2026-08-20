#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
把 Android 手机导出的状态文件合并到 PC 端状态文件。
用法示例：
    python sync_mobile_state.py --mobile-state "C:/Users/xxx/Downloads/state.json"
"""

import argparse
import json
from pathlib import Path


def load_json(path: Path):
    if not path.exists():
        return {}
    try:
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        return {}


def merge_states(pc_state: dict, mobile_state: dict) -> dict:
    result = dict(pc_state)
    for date, entry in mobile_state.items():
        if not isinstance(entry, dict):
            continue
        existing = result.setdefault(date, {})
        if entry.get("mobile"):
            existing["mobile"] = True
        if entry.get("pc"):
            existing["pc"] = True
        if entry.get("last_seen"):
            existing["last_seen"] = entry["last_seen"]
    return result


def main():
    parser = argparse.ArgumentParser(description="合并手机状态文件到 PC 状态文件")
    parser.add_argument("--mobile-state", required=True, help="从手机导出的 state.json 路径")
    parser.add_argument(
        "--pc-state",
        default="~/OneDrive/Apps/hsr_tracker/state.json",
        help="PC 端状态文件路径",
    )
    args = parser.parse_args()

    mobile_path = Path(args.mobile_state).expanduser().resolve()
    pc_path = Path(args.pc_state).expanduser().resolve()

    pc_state = load_json(pc_path)
    mobile_state = load_json(mobile_path)

    merged = merge_states(pc_state, mobile_state)

    pc_path.parent.mkdir(parents=True, exist_ok=True)
    with open(pc_path, "w", encoding="utf-8") as f:
        json.dump(merged, f, ensure_ascii=False, indent=2)

    print(f"已合并 {len(mobile_state)} 条手机记录到 {pc_path}")


if __name__ == "__main__":
    main()
