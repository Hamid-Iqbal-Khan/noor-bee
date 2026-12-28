import sys, soundfile as sf, numpy as np
sys.path.insert(0,'.')
from script import SCENES
from kokoro_onnx import Kokoro
k=Kokoro('/home/claude/video/models/model.onnx','/home/claude/video/models/voices.npz')
for sid,_,_,text in SCENES:
    a,sr=k.create(text,voice='af_heart',speed=0.95,lang='en-us')
    sf.write(f'{sid}.wav',a,sr); print(sid, round(len(a)/sr,2))
