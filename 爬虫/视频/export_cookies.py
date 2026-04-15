# -*- coding: utf-8 -*-
"""
从 Edge 浏览器导出 Bilibili 的 Cookie 到 Netscape 格式文件
运行前请先关闭 Edge 浏览器
"""

import os
import sys
import sqlite3
import shutil
import tempfile

def export_cookies():
    # Edge Cookie 数据库路径
    cookie_db = os.path.expandvars(
        r"%LOCALAPPDATA%\Microsoft\Edge\User Data\Default\Network\Cookies"
    )
    if not os.path.exists(cookie_db):
        # 尝试不带 Network 的路径（旧版 Edge）
        cookie_db = os.path.expandvars(
            r"%LOCALAPPDATA%\Microsoft\Edge\User Data\Default\Cookies"
        )

    if not os.path.exists(cookie_db):
        print(f"错误: 找不到 Edge Cookie 数据库")
        print("请确认你安装了 Microsoft Edge 浏览器")
        sys.exit(1)

    print(f"Cookie 数据库: {cookie_db}")

    # 复制数据库到临时文件（避免锁定问题）
    tmp_file = os.path.join(tempfile.gettempdir(), "edge_cookies_tmp.db")
    try:
        shutil.copy2(cookie_db, tmp_file)
    except PermissionError:
        print("错误: 无法复制 Cookie 数据库，请先关闭 Edge 浏览器！")
        sys.exit(1)

    # 读取 bilibili 相关的 cookie
    conn = sqlite3.connect(tmp_file)
    cursor = conn.cursor()

    try:
        cursor.execute(
            "SELECT host_key, name, path, is_secure, expires_utc, value "
            "FROM cookies WHERE host_key LIKE '%bilibili%'"
        )
        rows = cursor.fetchall()
    except Exception as e:
        print(f"读取 Cookie 失败: {e}")
        conn.close()
        os.remove(tmp_file)
        sys.exit(1)

    conn.close()
    os.remove(tmp_file)

    if not rows:
        print("警告: 没有找到 Bilibili 的 Cookie")
        print("请先用 Edge 浏览器打开 bilibili.com 并登录，然后重新运行此脚本")
        sys.exit(1)

    # 写入 Netscape 格式的 cookies.txt
    output_path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "cookies.txt")
    with open(output_path, "w", encoding="utf-8") as f:
        f.write("# Netscape HTTP Cookie File\n")
        f.write("# https://curl.haxx.se/rfc/cookie_spec.html\n\n")
        for host, name, path, secure, expires, value in rows:
            secure_str = "TRUE" if secure else "FALSE"
            include_subdomains = "TRUE" if host.startswith(".") else "FALSE"
            # Chrome/Edge expires_utc 是从1601年开始的微秒，转换为Unix时间戳
            if expires:
                unix_expires = int((expires / 1000000) - 11644473600)
            else:
                unix_expires = 0
            f.write(f"{host}\t{include_subdomains}\t{path}\t{secure_str}\t{unix_expires}\t{name}\t{value}\n")

    print(f"成功导出 {len(rows)} 条 Bilibili Cookie")
    print(f"保存到: {output_path}")
    return output_path


if __name__ == "__main__":
    export_cookies()
