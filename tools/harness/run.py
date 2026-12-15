"""Launch the game, create a world over the ai-mine bridge, run commands, report resource use.
usage: run.py <loader> <mc-version> <xmx> [command ...]  (loader: fabric|neoforge|forge|quilt...)"""
import json, subprocess, sys, time, urllib.request, urllib.error
CFG = '/root/game/config/mcpfabric.config.json'
loader, mc, xmx, commands = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4:]

def rpc(method, params=None):
    c = json.load(open(CFG, encoding='utf-8-sig'))
    assert c['instanceName'] == 'qa-docker'
    req = urllib.request.Request(f"http://127.0.0.1:{c['port']}/rpc",
        json.dumps({'method': method, 'params': params or {}}).encode(),
        {'Content-Type': 'application/json', 'Authorization': 'Bearer ' + c.get('token', '')})
    try:
        with urllib.request.urlopen(req, timeout=14) as r:
            return json.load(r)
    except urllib.error.HTTPError as e:
        return json.load(e)

T0 = time.time()
def step(msg):
    print(f'[{time.time()-T0:6.1f}s] {msg}', flush=True)

def wait(f, n=100):
    s = None
    for _ in range(n):
        try:
            s = rpc('screen.get')
            if s.get('ok') and f(s['result']):
                return s['result']
        except Exception as e:
            s = e
        time.sleep(3)
    shot('timeout')
    raise SystemExit(f'timeout {s}')

def shot(name):
    subprocess.run(['import', '-window', 'root', f'/tmp/{name}.png'], check=True)

def usage():
    peak = int(open('/sys/fs/cgroup/memory.peak').read())
    cpu = dict(l.split() for l in open('/sys/fs/cgroup/cpu.stat'))
    return f'memory.peak={peak/2**30:.2f}GiB cpu_seconds={int(cpu["usage_usec"])/1e6:.0f}'

log = open('/tmp/launch.log', 'w')
subprocess.Popen(['headlessmc', 'launch', loader, mc, '-res', '1600x900', '-j', f'-Xmx{xmx}'],
                 cwd='/root', stdout=log, stderr=subprocess.STDOUT, start_new_session=True)
step(wait(lambda r: r['screen'] == 'title'))
shot('title')
rpc('ui.click', {'widget': 'Singleplayer'}); time.sleep(3)
# widget names are for 1.21.1; other versions may differ. 'Create New World' may report False
# because the call blocks while the world loads, so success is judged by inWorld below (timeout = screenshot).
for w in ['Game Mode: Survival', 'Game Mode: Hardcore', 'Create New World']:
    step(f"{w}: {rpc('ui.click', {'widget': w}).get('ok')}"); time.sleep(1)
step(wait(lambda r: r['inWorld'], 60))
for c in commands:
    r = rpc('command.run', {'command': c})
    step(f"{c} => {r.get('result', r)}"[:600])
time.sleep(45)
shot('world')
step(usage())
