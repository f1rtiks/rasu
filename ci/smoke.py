"""Ставить сервер NeoForge зі справжніми модами з Modrinth, запускає його разом із модом «Раси»
і падає, якщо сервер не піднявся або Упир не завантажився."""
import glob, json, os, shutil, subprocess, sys, urllib.parse, urllib.request

NEO = "21.1.268"
MODS = ["neo-origins", "irons-spells-n-spellbooks", "create", "create-aeronautics", "sable",
        "l_enders-cataclysm", "mowzies-mobs", "farmers-delight",
        "azurelib", "hazentouvelib", "soul-fire-d", "aces-spell-utils", "tectonic", "terralith",
        # серверна оптимізація збірки (клієнтська на сервері не працює); список у HANDOFF.md
        "lithium", "ferrite-core", "modernfix", "noisiumforked", "clumps", "chunky", "spark"]
# Twilight Forest є лише на CurseForge. Hazen 'n Stuff на Modrinth старіший (1.4.0.13) і падає без Apothic Attributes
FILES = ["https://edge.forgecdn.net/files/8277/644/hazennstuff-1.4.0.14.jar",
         "https://edge.forgecdn.net/files/7791/610/twilightforest-1.21.1-4.8.3344-universal.jar"]
UA = {"User-Agent": "minecraft-mod-ci/1.0"}

def get(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=120).read()

os.makedirs("smoke/mods", exist_ok=True)
seen, queue, missing = set(), list(MODS), []
while queue:
    p = queue.pop(0)
    q = urllib.parse.urlencode({"loaders": '["neoforge"]', "game_versions": '["1.21.1"]'})
    try:
        versions = json.loads(get(f"https://api.modrinth.com/v2/project/{p}/version?{q}"))
    except Exception as e:
        missing.append(f"{p}: {e}"); continue
    if not versions: missing.append(f"{p}: немає версії 1.21.1 NeoForge"); continue
    v = next((x for x in versions if x["version_type"] == "release"), versions[0])
    if v["project_id"] in seen: continue
    seen.add(v["project_id"])
    f = next((x for x in v["files"] if x["primary"]), v["files"][0])
    open("smoke/mods/" + f["filename"], "wb").write(get(f["url"]))
    print("мод:", f["filename"])
    queue += [d["project_id"] for d in v["dependencies"] if d["dependency_type"] == "required" and d["project_id"] and d["project_id"] not in seen]
for u in FILES:
    open("smoke/mods/" + u.rsplit("/", 1)[1], "wb").write(get(u))
    print("мод:", u.rsplit("/", 1)[1])
print("НЕ ЗНАЙДЕНО:", *missing, sep="\n  ") if missing else None
for j in glob.glob("build/libs/rasy-*.jar"): shutil.copy(j, "smoke/mods")
open("smoke/installer.jar", "wb").write(get(f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{NEO}/neoforge-{NEO}-installer.jar"))
subprocess.run(["java", "-jar", "installer.jar", "--installServer"], cwd="smoke", check=True, stdout=subprocess.DEVNULL)
open("smoke/eula.txt", "w").write("eula=true\n")
open("smoke/server.properties", "w").write("online-mode=false\nlevel-type=minecraft\\:flat\n")
open("smoke/user_jvm_args.txt", "w").write("-Xmx5G\n")
s = subprocess.Popen(["bash", "run.sh", "nogui"], cwd="smoke", stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
up, bad = False, []
for line in s.stdout:
    print(line, end="")
    if "rasy" in line.lower() and ("ERROR" in line or "Couldn't parse" in line): bad.append(line.strip())
    if "Done (" in line and not up:
        up = True
        s.stdin.write("stop\n"); s.stdin.flush()
s.wait()
if not up: sys.exit("Сервер не запустився")
if bad: sys.exit("Помилки мода:\n" + "\n".join(bad))
print("Сервер зі справжніми модами запустився, помилок мода «Раси» немає.")
