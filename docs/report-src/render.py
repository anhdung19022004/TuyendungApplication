import fitz,sys,pathlib
from PIL import Image,ImageDraw
HERE=pathlib.Path(__file__).parent
d=fitz.open(HERE/'v3.pdf'); n=len(d)
W,H=300,424
for k in range(0,n,24):
    sh=Image.new('RGB',(W*6,H*4),(80,80,80))
    for i in range(k,min(n,k+24)):
        px=d[i].get_pixmap(matrix=fitz.Matrix(.5,.5)); im=Image.frombytes('RGB',(px.width,px.height),px.samples); im.thumbnail((W-6,H-6))
        x,y=((i-k)%6)*W+3,((i-k)//6)*H+3; sh.paste(im,(x,y)); ImageDraw.Draw(sh).text((x+4,y+4),str(i+1),fill='red')
    sh.save(HERE/('p%d.jpg'%(k//24)),quality=85); print(k//24)
