"""Dedicated Fabric server + client in one container (no ai-mine bridge).
usage: server.py <mc-version> <xmx> <wait-for-log-line> [timeout-s]
Server in /srv (flat world, offline mode, 127.0.0.1). Client = `headlessmc launch fabric <mc>`.
Your test mod must connect the client itself (e.g. ConnectScreen.connect on the title screen).
Prints server/client log lines that contain <wait-for-log-line>, saves /tmp/server-world.png, kills both."""
import os, re, subprocess, sys, time, urllib.request
mc, xmx, needle = sys.argv[1], sys.argv[2], sys.argv[3]
timeout = int(sys.argv[4]) if len(sys.argv) > 4 else 180
def get(u):
    return urllib.request.urlopen(u, timeout=30).read()
import json
loader = json.loads(get(f'https://meta.fabricmc.net/v2/versions/loader/{mc}'))[0]['loader']['version']
inst = json.loads(get('https://meta.fabricmc.net/v2/versions/installer'))[0]['version']
os.makedirs('/srv', exist_ok=True)
open('/srv/fabric-server.jar', 'wb').write(get(f'https://meta.fabricmc.net/v2/versions/loader/{mc}/{loader}/{inst}/server/jar'))
open('/srv/eula.txt', 'w').write('eula=true\n')
open('/srv/server.properties', 'w').write('online-mode=false\nserver-ip=127.0.0.1\nlevel-type=minecraft\\:flat\n')
if os.path.isdir('/root/game/mods'):
    subprocess.run('mkdir -p /srv/mods && cp /root/game/mods/*.jar /srv/mods/ 2>/dev/null', shell=True)
sl = open('/tmp/server.log', 'w'); cl = open('/tmp/client.log', 'w')
srv = subprocess.Popen(['java', f'-Xmx{xmx}', '-jar', 'fabric-server.jar', 'nogui'], cwd='/srv', stdout=sl, stderr=subprocess.STDOUT)
t0 = time.time()
while time.time() - t0 < 120 and 'Done (' not in open('/tmp/server.log').read():
    time.sleep(2)
cli = subprocess.Popen(['headlessmc', 'launch', 'fabric', mc, '-res', '1600x900', '-j', f'-Xmx{xmx}'], cwd='/root', stdout=cl, stderr=subprocess.STDOUT)
hit = False
while time.time() - t0 < timeout and not hit:
    time.sleep(3)
    hit = needle in open('/tmp/server.log').read() or needle in open('/tmp/client.log').read()
time.sleep(5)
subprocess.run(['import', '-window', 'root', '/tmp/server-world.png'])
for f in ('/tmp/server.log', '/tmp/client.log'):
    for l in open(f, errors='replace'):
        if needle in l:
            print(f, l.rstrip())
srv.kill(); cli.kill()
print('FOUND' if hit else 'TIMEOUT', f'{time.time()-t0:.0f}s')
sys.exit(0 if hit else 1)
