"""Run only on the reserved, populated synthetic emulator. No user media access."""
import json, math, re, statistics, subprocess, sys, time
from pathlib import Path

serial, path = sys.argv[1:]
assert re.fullmatch("emulator-[0-9]+", serial)
pkg = "com.simplecraft.nuvia"


def sh(*cmd):
    return subprocess.check_output(["adb", "-s", serial, "shell", *cmd], text=True)


def start(cold):
    out = sh("am", "start", "-W", *(["-S"] if cold else []), "-n", pkg + "/.LauncherDefault")
    return [re.search("LaunchState: (.*)", out)[1], int(re.search(("TotalTime" if cold else "WaitTime") + ": ([0-9]+)", out)[1])]


def memory():
    info = sh("dumpsys", "meminfo", pkg)
    return {key: int(re.search(key+r":\s+(\d+)", info)[1]) for key in
            ["Java Heap", "Native Heap", "Graphics", "TOTAL PSS"] if re.search(key+r":\s+(\d+)", info)}


def main():
    data = dict(version=re.search("versionCode=(\\d+)", sh("dumpsys","package",pkg))[1],
                size=sh("wm","size"), samples=[])
    start(True)
    time.sleep(4)
    for i in range(10):
        cold = start(True)
        time.sleep(3)
        pss = memory()
        sh("input","keyevent","HOME")
        time.sleep(1)
        hot = start(False)
        time.sleep(.7)
        data["samples"].append(dict(cold=cold,hot=hot,pss=pss))
        Path(path).write_text(json.dumps(data,indent=2))
    sh("dumpsys","gfxinfo",pkg,"reset")
    for i in range(10):
        sh("input","swipe","600","1350","600","440","320")
        time.sleep(.25)
    data["scroll"]=memory()
    data["frames"]=sh("dumpsys","gfxinfo",pkg).split("View hierarchy")[0][:1800]
    time.sleep(8)
    data["settled"]=memory()
    Path(path).write_text(json.dumps(data,indent=2))
    for field in ["cold","hot"]:
        v=sorted(s[field][1] for s in data["samples"])
        print(field, statistics.median(v),v[math.ceil(len(v)*.95)-1])


if __name__ == "__main__":
    main()
