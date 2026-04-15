# -*- coding: utf-8 -*-
"""
Bilibili 爬虫 API 脚本（供 Java 后端调用）
功能：
  1. list  - 获取合集视频列表信息（标题、时长等），输出 JSON
  2. download - 下载指定视频到本地文件

使用方式：
  python bilibili_api.py --action list --url <BILIBILI_URL>
  python bilibili_api.py --action download --url <BILIBILI_URL> --index <N> --output <PATH>
"""

import argparse
import json
import sys
import os
import subprocess
import tempfile

# 强制 UTF-8 输出（Windows 兼容）
if sys.platform == "win32":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stderr.reconfigure(encoding="utf-8")

# Cookie 文件路径（相对于本脚本目录）
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
COOKIES_FILE = os.path.join(SCRIPT_DIR, "视频", "cookies.txt")

# yt-dlp 公共参数
COMMON_ARGS = [
    sys.executable, "-m", "yt_dlp",
    "--socket-timeout", "60",
    "--retries", "10",
    "--sleep-requests", "3",
    "--sleep-interval", "3",
    "--max-sleep-interval", "8",
    "--user-agent",
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
    "--referer", "https://www.bilibili.com/",
    "--encoding", "utf-8",
]


def get_cookies_args():
    """如果 cookies 文件存在，返回 cookie 参数"""
    if os.path.isfile(COOKIES_FILE):
        return ["--cookies", COOKIES_FILE]
    return []


def find_ffmpeg():
    """自动查找 ffmpeg 路径"""
    import shutil
    ffmpeg_in_path = shutil.which("ffmpeg")
    if ffmpeg_in_path:
        return os.path.dirname(ffmpeg_in_path)

    winget_path = os.path.expandvars(r"%LOCALAPPDATA%\Microsoft\WinGet\Packages")
    if os.path.isdir(winget_path):
        for entry in os.listdir(winget_path):
            if "FFmpeg" in entry or "ffmpeg" in entry:
                bin_path = os.path.join(winget_path, entry)
                for root, dirs, files in os.walk(bin_path):
                    if "ffmpeg.exe" in files:
                        return root
    return None


def list_videos(url):
    """获取 Bilibili 合集的视频列表信息（使用 flat-playlist 快速模式）"""
    env = os.environ.copy()
    env["PYTHONIOENCODING"] = "utf-8"

    # 使用精简参数，不加 sleep 延迟，flat 模式只获取元数据不访问视频页
    cmd = [
        sys.executable, "-m", "yt_dlp",
        "--socket-timeout", "30",
        "--retries", "3",
        "--user-agent",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        "--referer", "https://www.bilibili.com/",
        "--encoding", "utf-8",
    ] + get_cookies_args() + [
        "--yes-playlist",
        "--flat-playlist",
        "--dump-single-json",
        url,
    ]

    result = subprocess.run(
        cmd,
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
        timeout=120,
        env=env,
    )

    videos = []
    try:
        data = json.loads(result.stdout.strip())
        playlist_title = data.get("title", "")
        entries = data.get("entries", [])

        for i, entry in enumerate(entries):
            raw_title = entry.get("title", "")
            # flat 模式下 Bilibili 返回的 title 是完整标题（合集名+分P标题）
            # 去掉合集名前缀，只保留分P部分
            ep_title = raw_title
            if playlist_title and raw_title.startswith(playlist_title):
                ep_title = raw_title[len(playlist_title):].strip()
            # 如果标题为空或只剩空白，用原标题
            if not ep_title:
                ep_title = raw_title if raw_title else f"第{i + 1}集"

            videos.append({
                "index": i + 1,
                "title": ep_title,
                "duration": entry.get("duration", 0) or 0,
                "url": entry.get("url", ""),
            })
    except (json.JSONDecodeError, KeyError, TypeError):
        # fallback：逐行解析
        for line in result.stdout.strip().split("\n"):
            line = line.strip()
            if not line:
                continue
            try:
                entry = json.loads(line)
                videos.append({
                    "index": len(videos) + 1,
                    "title": entry.get("title", f"第{len(videos) + 1}集"),
                    "duration": entry.get("duration", 0) or 0,
                    "url": entry.get("url", ""),
                })
            except json.JSONDecodeError:
                continue

    output = {
        "success": len(videos) > 0,
        "total": len(videos),
        "videos": videos,
        "error": result.stderr[:500] if not videos else "",
    }
    print(json.dumps(output, ensure_ascii=False))


def download_video(url, index, output_path):
    """下载指定索引的视频到本地"""
    ffmpeg_dir = find_ffmpeg()
    env = os.environ.copy()
    env["PYTHONIOENCODING"] = "utf-8"

    # 下载专用参数：去掉 sleep 延迟，降画质到 720p 加快速度
    cmd = [
        sys.executable, "-m", "yt_dlp",
        "--socket-timeout", "60",
        "--retries", "10",
        "--user-agent",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        "--referer", "https://www.bilibili.com/",
        "--encoding", "utf-8",
    ] + get_cookies_args() + [
        "--yes-playlist",
        "--playlist-items", str(index),
        "-o", output_path,
        "--no-overwrites",
        "--trim-filenames", "80",
        "--concurrent-fragments", "3",
        "-f", "bestvideo[height<=720]+bestaudio/best[height<=720]/best",
        "--merge-output-format", "mp4",
        url,
    ]

    if ffmpeg_dir:
        cmd.extend(["--ffmpeg-location", ffmpeg_dir])

    result = subprocess.run(
        cmd,
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
        timeout=600,
    )

    # 查找实际输出的文件
    output_dir = os.path.dirname(output_path)
    actual_file = None

    if os.path.isfile(output_path):
        actual_file = output_path
    else:
        # yt-dlp 可能修改了文件名，查找目录下最新的 mp4 文件
        base = os.path.splitext(os.path.basename(output_path))[0]
        for f in os.listdir(output_dir):
            if f.endswith(".mp4") and base[:20] in f:
                actual_file = os.path.join(output_dir, f)
                break

    output = {
        "success": result.returncode == 0 and actual_file is not None,
        "filePath": actual_file or "",
        "error": result.stderr[:500] if result.returncode != 0 else "",
    }
    print(json.dumps(output, ensure_ascii=False))


def main():
    parser = argparse.ArgumentParser(description="Bilibili 爬虫 API")
    parser.add_argument("--action", required=True, choices=["list", "download"])
    parser.add_argument("--url", required=True, help="Bilibili 视频/合集 URL")
    parser.add_argument("--index", type=int, help="视频索引（download 模式）")
    parser.add_argument("--output", help="输出文件路径（download 模式）")

    args = parser.parse_args()

    if args.action == "list":
        list_videos(args.url)
    elif args.action == "download":
        if not args.index or not args.output:
            print(json.dumps({
                "success": False,
                "error": "download 模式需要 --index 和 --output 参数"
            }, ensure_ascii=False))
            sys.exit(1)
        download_video(args.url, args.index, args.output)


if __name__ == "__main__":
    main()
