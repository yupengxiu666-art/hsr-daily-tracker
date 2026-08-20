#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Honkai: Star Rail 每日登录追踪器
Detects whether HSR was opened today on PC or mobile.
If not, prints/sends a reminder.
"""

import argparse
import json
import os
import platform
import subprocess
import sys
import urllib.parse
import urllib.request
from datetime import datetime
from pathlib import Path

try:
    import psutil
except ImportError:
    psutil = None


def default_config():
    return {
        "state_file": str(Path.home() / ".hsr_tracker" / "state.json"),
        "hsr_pc_processes": {
            "Windows": [
                "StarRail.exe",
                "StarRailGame.exe",
                "StarRail Launcher.exe"
            ],
            "Darwin": ["StarRail"],
            "Linux": ["StarRail", "star-rail"]
        },
        "reminder_message": "今天还没打开过崩坏：星穹铁道，快去清体力领奖励吧！",
        "quiet": False,
        "push_provider": None,
        "push_url": None,
        "push_token": None
    }


def load_config():
    config_path = Path(__file__).with_name("config.json")
    cfg = default_config()
    if config_path.exists():
        try:
            with open(config_path, "r", encoding="utf-8") as f:
                cfg.update(json.load(f))
        except Exception as e:
            print(f"Warning: failed to load config: {e}", file=sys.stderr)
    return cfg


def state_file_path(cfg):
    return Path(cfg["state_file"]).expanduser().resolve()


def load_state(cfg):
    sp = state_file_path(cfg)
    if sp.exists():
        try:
            with open(sp, "r", encoding="utf-8") as f:
                return json.load(f)
        except Exception:
            pass
    return {}


def save_state(cfg, state):
    sp = state_file_path(cfg)
    sp.parent.mkdir(parents=True, exist_ok=True)
    with open(sp, "w", encoding="utf-8") as f:
        json.dump(state, f, ensure_ascii=False, indent=2)


def today_str():
    return datetime.now().strftime("%Y-%m-%d")


def is_hsr_running_pc(cfg):
    """Return True/False/None. None means cannot detect."""
    if psutil is None:
        return None
    system = platform.system()
    names = cfg["hsr_pc_processes"].get(system, [])
    if not names:
        return None
    for proc in psutil.process_iter(["name"]):
        try:
            if proc.info["name"] in names:
                return True
        except (psutil.NoSuchProcess, psutil.AccessDenied):
            continue
    return False


def record_open(cfg, source):
    state = load_state(cfg)
    today = today_str()
    entry = state.setdefault(
        today, {"pc": False, "mobile": False, "last_seen": None}
    )
    entry[source] = True
    entry["last_seen"] = datetime.now().isoformat()
    save_state(cfg, state)
    return entry


def send_notification(title, body, cfg):
    """Try to send a notification via configured provider or OS fallback."""
    provider = cfg.get("push_provider")

    # Bark (iOS)
    if provider == "bark":
        url = cfg.get("push_url")
        token = cfg.get("push_token")
        if url and token:
            try:
                req_url = (
                    f"{url.rstrip('/')}/{token}/"
                    f"{urllib.parse.quote(title)}/{urllib.parse.quote(body)}"
                )
                urllib.request.urlopen(req_url, timeout=10)
                return
            except Exception as e:
                print(f"Bark push failed: {e}", file=sys.stderr)

    # ntfy (cross-platform)
    elif provider == "ntfy":
        topic = cfg.get("push_token")
        url = cfg.get("push_url", "https://ntfy.sh")
        if topic:
            try:
                req = urllib.request.Request(
                    f"{url.rstrip('/')}/{topic}",
                    data=body.encode("utf-8"),
                    headers={"Title": title},
                )
                urllib.request.urlopen(req, timeout=10)
                return
            except Exception as e:
                print(f"ntfy push failed: {e}", file=sys.stderr)

    # Windows toast
    if platform.system() == "Windows":
        try:
            subprocess.run(
                [
                    "powershell",
                    "-Command",
                    f"Add-Type -AssemblyName System.Windows.Forms; "
                    f"[System.Windows.Forms.MessageBox]::Show(\"{body}\", \"{title}\")",
                ],
                check=False,
                capture_output=True,
            )
            return
        except Exception:
            pass

    # macOS
    if platform.system() == "Darwin":
        try:
            subprocess.run(
                ["osascript", "-e", f'display notification "{body}" with title "{title}"'],
                check=False,
            )
            return
        except Exception:
            pass

    # Linux notify-send
    if platform.system() == "Linux":
        try:
            subprocess.run(["notify-send", title, body], check=False)
            return
        except Exception:
            pass


def check_and_remind(cfg):
    today = today_str()

    # 1. Check PC
    pc_running = is_hsr_running_pc(cfg)
    if pc_running is True:
        record_open(cfg, "pc")
        if not cfg.get("quiet"):
            print(f"[{today}] 检测到崩铁正在 PC 上运行，已记录。")
        return "opened"
    elif pc_running is None:
        if not cfg.get("quiet"):
            print(
                f"[{today}] 无法检测 PC 进程（缺少 psutil 或不支持当前系统 {platform.system()}）。"
            )
    else:
        if not cfg.get("quiet"):
            print(f"[{today}] 未检测到 PC 上运行崩铁。")

    # 2. Load state (mobile may have checked in)
    state = load_state(cfg)
    today_state = state.get(today, {"pc": False, "mobile": False})

    if today_state.get("pc") or today_state.get("mobile"):
        if not cfg.get("quiet"):
            src = []
            if today_state.get("pc"):
                src.append("PC")
            if today_state.get("mobile"):
                src.append("手机")
            print(f"[{today}] 今天已经打开过崩铁（{' / '.join(src)}），无需提醒。")
        return "already_opened"

    # 3. Remind
    title = "崩铁每日提醒"
    body = cfg.get("reminder_message", "今天还没打开过崩坏：星穹铁道！")
    if not cfg.get("quiet"):
        print(f"[{today}] {title}: {body}")
    send_notification(title, body, cfg)
    return "remind"


def manual_checkin(source, cfg):
    record_open(cfg, source)
    print(f"[{today_str()}] 已手动标记为在 {source} 上打开过崩铁。")


def reset_today(cfg):
    state = load_state(cfg)
    state[today_str()] = {"pc": False, "mobile": False, "last_seen": None}
    save_state(cfg, state)
    print(f"[{today_str()}] 已重置今日状态。")


def show_status(cfg):
    state = load_state(cfg)
    today = today_str()
    print(json.dumps(state.get(today, {"pc": False, "mobile": False}), ensure_ascii=False, indent=2))


def main():
    parser = argparse.ArgumentParser(description="崩坏：星穹铁道每日登录追踪器")
    parser.add_argument("--check", action="store_true", help="检测并提醒（默认行为）")
    parser.add_argument("--mobile", action="store_true", help="手动标记手机已打开")
    parser.add_argument("--reset", action="store_true", help="重置今日状态")
    parser.add_argument("--status", action="store_true", help="显示今日状态")
    parser.add_argument("--quiet", action="store_true", help="静默模式")
    args = parser.parse_args()

    cfg = load_config()
    if args.quiet:
        cfg["quiet"] = True

    if args.mobile:
        manual_checkin("mobile", cfg)
    elif args.reset:
        reset_today(cfg)
    elif args.status:
        show_status(cfg)
    else:
        check_and_remind(cfg)


if __name__ == "__main__":
    main()
