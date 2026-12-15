import zlib,struct,sys
W,H=256,256
px=[[(0,0,0,0)]*W for _ in range(H)]
def rect(x,y,w,h,c):
    for j in range(y,y+h):
        for i in range(x,x+w): px[j][i]=c
def frame(x,y,w,h,fill,hi,lo):
    rect(x,y,w,h,fill); rect(x,y,w,1,hi); rect(x,y,1,h,hi); rect(x,y+h-1,w,1,lo); rect(x+w-1,y,1,h,lo)
def slot(x,y):
    rect(x-1,y-1,18,18,(55,55,55,255)); rect(x,y,17,17,(255,255,255,255)); rect(x,y,16,16,(139,139,139,255))
G=(198,198,198,255)
# whole window, minecraft grey
frame(0,0,256,190,G,(255,255,255,255),(85,85,85,255))
# left: wood frame + parchment
frame(6,6,124,98,(110,72,38,255),(150,104,60,255),(70,44,22,255))
frame(10,10,116,90,(226,208,160,255),(238,224,182,255),(190,168,120,255))
# right: needs area
frame(132,6,118,76,(139,139,139,255),(85,85,85,255),(255,255,255,255))
for r in range(3):
    for c in range(2):
        slot(137+c*58,26+r*18)
# donation slot area
slot(180,88)
# player inventory
for r in range(3):
    for c in range(9): slot(48+c*18,108+r*18)
for c in range(9): slot(48+c*18,166)
raw=b''.join(b'\x00'+bytes(v for p in row for v in p) for row in px)
def ch(t,d):
    c=struct.pack('>I',len(d))+t+d
    return c+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
png=b'\x89PNG\r\n\x1a\n'+ch(b'IHDR',struct.pack('>IIBBBBB',W,H,8,6,0,0,0))+ch(b'IDAT',zlib.compress(raw,9))+ch(b'IEND',b'')
open(sys.argv[1],'wb').write(png)
