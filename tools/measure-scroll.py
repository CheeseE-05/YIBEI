#!/usr/bin/env python3
"""Measure Yibei's main window during repeatable scrolls on a connected Android phone."""
import argparse
import json
import re
import subprocess
import time
from pathlib import Path

PACKAGE = 'com.brewkin.beanbook'
ACTIVITY = f'{PACKAGE}/{PACKAGE}.MainActivity'


def report(samples):
    intervals = [[(b - a) / 1e6 for a, b in zip(row, row[1:])] for row in samples]
    ms = [x for row in intervals for x in row]
    if not ms:
        raise SystemExit('未获得有效上屏间隔')
    late = sum(x > 12.5 for x in ms)
    early = sum(x > 12.5 for row in intervals for x in row[:3])
    print(f'{len(samples)} 次滑动，{len(ms)} 个上屏间隔，按时长加权 {1000*len(ms)/sum(ms):.1f} fps，'
          f'最长 {max(ms):.2f} ms，超过 12.5 ms：{late} 个，其中起滑前三帧 {early} 个')


def main():
    cli = argparse.ArgumentParser(description='在忆杯可上下滚动的列表中运行；请先收起弹窗和键盘。')
    cli.add_argument('--adb', default='adb')
    cli.add_argument('--serial', help='设备序列号，默认选唯一 USB 真机')
    cli.add_argument('--output', type=Path, help='保存去重后的实际呈现时间戳（纳秒）')
    cli.add_argument('--replay', type=Path, help='只分析已有采样，不连接手机')
    args = cli.parse_args()
    if args.replay:
        report(json.loads(args.replay.read_text())['samples'])
        return
    adb = [args.adb] + (['-s', args.serial] if args.serial else ['-d'])

    def shell(*command):
        return subprocess.check_output(adb + ['shell', *map(str, command)], text=True, timeout=10)

    def window():
        lines = shell('dumpsys', 'activity', 'activities').splitlines()
        if not any(f'{PACKAGE}/' in line and 'resumedactivity' in line.lower() for line in lines):
            raise SystemExit('请先将忆杯切到前台')
        targets = re.findall(re.escape(ACTIVITY) + r'#\d+', shell('dumpsys', 'SurfaceFlinger', '--list'))
        if not targets:
            raise SystemExit('该系统未提供忆杯窗口的呈现时间')
        # SurfaceFlinger lists both the container and its buffer layer. Their
        # order changes across launches. Only the buffer has presentation times.
        layer = max(targets, key=lambda item: max(timestamps(item), default=0))
        return layer

    def timestamps(layer):
        lines = shell('dumpsys', 'SurfaceFlinger', '--latency', layer).splitlines()
        values = [int(row.split()[1]) for row in lines if re.fullmatch(r'\d+\s+\d+\s+\d+', row.strip())]
        return {v for v in values if 0 < v < 2**62}

    build = re.search(r'versionCode=(\d+)', shell('dumpsys', 'package', PACKAGE)).group(1)
    width, height = map(int, re.findall(r'(\d+)x(\d+)', shell('wm', 'size'))[-1])
    x, lower, upper = round(width * .625), round(height * .7424), round(height * .303)
    samples = []
    for start, end in [(lower, upper), (upper, lower)] * 2:
        layer = window()
        before = timestamps(layer)
        if not before:
            raise SystemExit('没有可用的窗口历史，请先手动滚动一次')
        shell('input', 'swipe', x, start, x, end, 680)
        time.sleep(.08)
        after = timestamps(layer)
        if not before.intersection(after):
            raise SystemExit('窗口已切换或历史缓冲区被覆盖，采样无效')
        samples.append(sorted(v for v in after if v > max(before)))
        if len(samples[-1]) < 2:
            raise SystemExit('没有新帧，请确认页面可滚动')
        time.sleep(.4)
    if args.output:
        args.output.write_text(json.dumps({'build': build, 'samples': samples}, indent=2) + '\n')
    print('Build', build)
    report(samples)


if __name__ == '__main__':
    main()
