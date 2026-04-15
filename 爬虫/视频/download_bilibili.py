# -*- coding: utf-8 -*-
"""
Bilibili 视频合集批量下载脚本
使用 yt-dlp 下载指定合集的全部视频，按顺序编号存放
"""

import subprocess
import sys
import os
import shutil

# ============== 配置区域 ==============
# 视频合集 URL
VIDEO_URL = "https://www.bilibili.com/video/BV1eBwoz6ErS/"

# 下载保存目录（当前脚本所在目录）
SAVE_DIR = os.path.dirname(os.path.abspath(__file__))

# 输出文件名模板：序号_分P标题
# %(playlist_index)s = 视频在合集中的序号
# %(title)s = 视频标题（会自动截取分P部分）
OUTPUT_TEMPLATE = os.path.join(SAVE_DIR, "%(playlist_index)03d_%(title)s.%(ext)s")

# 最大视频画质（可选: best, 1080p, 720p, 480p, 360p）
MAX_QUALITY = "best"

# 并发下载分片数（设为1避免触发反爬）
CONCURRENT_FRAGMENTS = 1

# 下载失败重试次数
RETRIES = 10

# ffmpeg 路径（自动查找，找不到则手动指定）
FFMPEG_PATH = None  # 设为 None 自动查找

# ============== 主逻辑 ==============

def find_ffmpeg():
    """自动查找 ffmpeg 路径"""
    if FFMPEG_PATH:
        return FFMPEG_PATH

    # 1. 先检查 PATH 中是否有
    ffmpeg_in_path = shutil.which("ffmpeg")
    if ffmpeg_in_path:
        return os.path.dirname(ffmpeg_in_path)

    # 2. 检查 winget 安装路径
    winget_path = os.path.expandvars(
        r"%LOCALAPPDATA%\Microsoft\WinGet\Packages"
    )
    if os.path.isdir(winget_path):
        for entry in os.listdir(winget_path):
            if "FFmpeg" in entry or "ffmpeg" in entry:
                bin_path = os.path.join(winget_path, entry)
                # 在子目录中找 bin/ffmpeg.exe
                for root, dirs, files in os.walk(bin_path):
                    if "ffmpeg.exe" in files:
                        return root

    return None


def build_command(ffmpeg_dir):
    """构建 yt-dlp 下载命令"""
    cmd = [
        sys.executable, "-m", "yt_dlp",
        # 下载整个合集（所有分P）
        "--yes-playlist",
        # 输出文件名模板
        "-o", OUTPUT_TEMPLATE,
        # 重试次数
        "--retries", str(RETRIES),
        # 分片并发下载
        "--concurrent-fragments", str(CONCURRENT_FRAGMENTS),
        # 跳过已下载的视频（断点续传）
        "--download-archive", os.path.join(SAVE_DIR, ".downloaded.txt"),
        # 不覆盖已有文件
        "--no-overwrites",
        # 限制文件名长度，避免 Windows 路径过长
        "--trim-filenames", "80",
        # 显示下载进度
        "--progress",
        # 使用 UTF-8 输出
        "--encoding", "utf-8",
        # 每个视频下载间隔（秒），避免被反爬
        "--sleep-interval", "5",
        "--max-sleep-interval", "10",
        # 每次HTTP请求之间的间隔（秒），防止视频流下载后音频流被断开
        "--sleep-requests", "3",
        # 请求重试间隔（秒）
        "--retry-sleep", "http", "--retry-sleep", "5",
        # 增加socket超时时间
        "--socket-timeout", "60",
        # 模拟浏览器 User-Agent
        "--user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        # 添加 Referer
        "--referer", "https://www.bilibili.com/",
        # 使用导出的 Cookie 文件认证（解决反爬）
        "--cookies", os.path.join(SAVE_DIR, "cookies.txt"),
        # 视频 URL
        VIDEO_URL,
    ]

    # 指定 ffmpeg 路径
    if ffmpeg_dir:
        cmd.extend(["--ffmpeg-location", ffmpeg_dir])

    # 画质选择 — DASH格式必须分流下载
    if MAX_QUALITY == "best":
        cmd.extend(["-f", "bestvideo+bestaudio/best"])
    elif MAX_QUALITY == "1080p":
        cmd.extend(["-f", "bestvideo[height<=1080]+bestaudio/best[height<=1080]"])
    elif MAX_QUALITY == "720p":
        cmd.extend(["-f", "bestvideo[height<=720]+bestaudio/best[height<=720]"])
    elif MAX_QUALITY == "480p":
        cmd.extend(["-f", "bestvideo[height<=480]+bestaudio/best[height<=480]"])

    return cmd


def main():
    # 查找 ffmpeg
    ffmpeg_dir = find_ffmpeg()

    print("=" * 60)
    print("  Bilibili 视频合集批量下载工具")
    print("=" * 60)
    print(f"  视频地址: {VIDEO_URL}")
    print(f"  保存目录: {SAVE_DIR}")
    print(f"  画质设置: {MAX_QUALITY}")
    print(f"  并发分片: {CONCURRENT_FRAGMENTS}")
    if ffmpeg_dir:
        print(f"  ffmpeg:   {ffmpeg_dir}")
    else:
        print("  ffmpeg:   未找到! 视频将没有声音!")
        print("  请安装 ffmpeg: winget install Gyan.FFmpeg")
    print("=" * 60)
    print()

    if not ffmpeg_dir:
        answer = input("ffmpeg 未找到，继续下载将没有声音。是否继续？(y/N): ")
        if answer.lower() != 'y':
            print("已取消。请安装 ffmpeg 后重新运行。")
            sys.exit(0)

    # 构建命令
    cmd = build_command(ffmpeg_dir)
    print(f"执行命令: {' '.join(cmd)}")
    print()

    # 开始下载
    try:
        process = subprocess.run(
            cmd,
            cwd=SAVE_DIR,
            # 不捕获输出，让进度条实时显示
            check=False,
        )

        if process.returncode == 0:
            print()
            print("=" * 60)
            print("  全部视频下载完成！")
            print(f"  保存位置: {SAVE_DIR}")
            print("=" * 60)
        else:
            print()
            print(f"下载过程中出现问题 (退出码: {process.returncode})")
            print("已下载的视频不会重复下载，可以重新运行脚本继续下载。")

    except KeyboardInterrupt:
        print()
        print("用户中断下载。已下载的视频不会丢失，重新运行脚本可继续下载。")
        sys.exit(1)
    except FileNotFoundError:
        print("错误: 未找到 yt-dlp，请先安装: pip install yt-dlp")
        sys.exit(1)


if __name__ == "__main__":
    main()


#python download_bilibili.py 启动命令