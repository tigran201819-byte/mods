import os
import re
import shutil
import subprocess
import sys
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
TOOLS_DIR = ROOT / ".tools"
GRADLE_VERSION = "8.8"

GRADLE_MIRRORS = [
    f"https://mirrors.cloud.tencent.com/gradle/gradle-{GRADLE_VERSION}-bin.zip",
    f"https://emas-devops-cdn.aliyuncs.com/distributions/gradle-{GRADLE_VERSION}-bin.zip",
    f"https://services.gradle.org/distributions/gradle-{GRADLE_VERSION}-bin.zip",
]


def parse_java_major(java_exe: str) -> int:
    try:
        res = subprocess.run([java_exe, "-version"], capture_output=True, text=True)
        out = (res.stderr or "") + (res.stdout or "")
        m = re.search(r'version "(\d+)(?:\.(\d+))?', out)
        if not m:
            return 0
        major = int(m.group(1))
        if major == 1 and m.group(2):
            return int(m.group(2))
        return major
    except Exception:
        return 0


def find_java_home() -> str | None:
    # 1. Проверяем текущую java в PATH
    java_in_path = shutil.which("java")
    if java_in_path:
        ver = parse_java_major(java_in_path)
        if 17 <= ver <= 21:
            print(f"[*] Найдена подходящая Java {ver} в PATH: {java_in_path}")
            return str(Path(java_in_path).resolve().parent.parent)
        else:
            print(f"[!] В PATH стоит Java {ver} (для сборки лучше JDK 17 или JDK 21). Ищу другие JDK...")

    # 2. Автопоиск JDK 17 / 21 на Windows
    candidates = []
    search_roots = [
        Path(os.environ.get("JAVA_HOME", "")) if os.environ.get("JAVA_HOME") else None,
        Path(r"C:\Program Files\Eclipse Adoptium"),
        Path(r"C:\Program Files\Java"),
        Path(r"C:\Program Files\Microsoft"),
        Path(r"C:\Program Files\BellSoft"),
        Path.home() / ".jdks",
    ]
    for base in search_roots:
        if not base or not base.exists():
            continue
        for java_bin in base.glob("**/bin/java.exe"):
            ver = parse_java_major(str(java_bin))
            if 17 <= ver <= 21:
                candidates.append((ver, java_bin.parent.parent))

    if candidates:
        # Предпочитаем 17, если нет — 21
        candidates.sort(key=lambda x: (0 if x[0] == 17 else 1, -x[0]))
        ver, jhome = candidates[0]
        print(f"[*] Автоматически найдена Java {ver}: {jhome}")
        return str(jhome)

    if java_in_path:
        print("[!] Другой JDK не найден, попробую собрать на текущей Java из PATH.")
        return None

    print("[!] Java вообще не найдена. Скачай Eclipse Temurin JDK 17 или JDK 21: https://adoptium.net")
    sys.exit(1)


def find_gradle() -> str | None:
    local_bin = TOOLS_DIR / f"gradle-{GRADLE_VERSION}" / "bin" / ("gradle.bat" if os.name == "nt" else "gradle")
    if local_bin.exists():
        return str(local_bin)
    return None


def download_file(url: str, dst: Path) -> None:
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req, timeout=25) as resp, open(dst, "wb") as out:
        total = int(resp.headers.get("Content-Length") or 0)
        done = 0
        while True:
            chunk = resp.read(1024 * 256)
            if not chunk:
                break
            out.write(chunk)
            done += len(chunk)
            if total > 0:
                pct = done * 100 // total
                print(f"\r    Скачано: {pct}% ({done // (1024 * 1024)}/{total // (1024 * 1024)} МБ)", end="", flush=True)
    print()


def download_gradle() -> str:
    TOOLS_DIR.mkdir(exist_ok=True)
    zip_path = TOOLS_DIR / f"gradle-{GRADLE_VERSION}-bin.zip"

    downloaded = False
    for url in GRADLE_MIRRORS:
        print(f"[*] Скачиваю Gradle {GRADLE_VERSION}: {url}")
        try:
            download_file(url, zip_path)
            downloaded = True
            break
        except Exception as e:
            print(f"[!] Зеркало не ответило ({e}), пробую следующее...")
            zip_path.unlink(missing_ok=True)

    if not downloaded:
        print("[!] Не удалось скачать Gradle ни с одного зеркала.")
        sys.exit(1)

    print("[*] Распаковываю Gradle...")
    with zipfile.ZipFile(zip_path, "r") as zf:
        zf.extractall(TOOLS_DIR)
    zip_path.unlink(missing_ok=True)

    bin_path = TOOLS_DIR / f"gradle-{GRADLE_VERSION}" / "bin" / ("gradle.bat" if os.name == "nt" else "gradle")
    if os.name != "nt":
        os.chmod(bin_path, 0o755)
    return str(bin_path)


def check_path_warnings():
    path_str = str(ROOT)
    if "OneDrive" in path_str:
        print("[!] ВНИМАНИЕ: папка лежит внутри OneDrive!")
        print("    OneDrive часто блокирует файлы Gradle. Если вылезет ошибка доступа — перенеси папку в C:\\MYMODS")
    if not path_str.isascii():
        print("[!] ВНИМАНИЕ: в пути есть русские буквы. Лучше перенести папку в C:\\MYMODS")


def main():
    print("=== Автосборка MyClient 1.20.1 Fabric (v4 — все фиксы) ===")
    check_path_warnings()

    java_home = find_java_home()
    env = os.environ.copy()
    if java_home:
        env["JAVA_HOME"] = java_home
        env["PATH"] = str(Path(java_home) / "bin") + os.pathsep + env.get("PATH", "")

    gradle_exe = find_gradle()
    if not gradle_exe:
        gradle_exe = download_gradle()

    init_script = ROOT / "mirror-init.gradle"
    print("[*] Запускаю сборку (попытка 1: через зеркала)...")
    cmd = [gradle_exe, "--init-script", str(init_script), "build", "--no-daemon"]
    result = subprocess.run(cmd, cwd=ROOT, env=env)

    if result.returncode != 0:
        print("\n[!] Попытка через зеркала не прошла, пробую напрямую без mirror-init.gradle...")
        cmd_fallback = [gradle_exe, "build", "--no-daemon"]
        result = subprocess.run(cmd_fallback, cwd=ROOT, env=env)

    if result.returncode != 0:
        print("\n[!] Сборка всё равно не прошла. Скопируй последние 20 строк ошибки выше и пришли мне.")
        sys.exit(result.returncode)

    libs_dir = ROOT / "build" / "libs"
    out_dir = ROOT / "OUTPUT_JAR"
    out_dir.mkdir(exist_ok=True)

    copied = []
    for jar in libs_dir.glob("*.jar"):
        if "-sources" in jar.name:
            continue
        dst = out_dir / jar.name
        shutil.copy2(jar, dst)
        copied.append(dst)

    if copied:
        print("\n[+] ГОТОВО! Файл мода лежит здесь:")
        for p in copied:
            print(f"    {p}")
        print("Кидай его в .minecraft/mods (вместе с Fabric API 1.20.1).")
    else:
        print("[!] Сборка прошла, но .jar в build/libs не найден.")


if __name__ == "__main__":
    main()
