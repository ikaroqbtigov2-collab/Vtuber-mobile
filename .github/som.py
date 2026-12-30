import os,glob,subprocess,sys,time,math,struct
h=os.environ['ANDROID_HOME'];p=glob.glob(h+'/emulator/lib/emulator_controller.proto')[0];os.makedirs('/tmp/pb',exist_ok=True)
subprocess.check_call([sys.executable,'-m','grpc_tools.protoc','-I'+os.path.dirname(p),'-I'+os.path.dirname(__import__('grpc_tools').__file__)+'/_proto','--python_out=/tmp/pb','--grpc_python_out=/tmp/pb',p]);sys.path.insert(0,'/tmp/pb')
import grpc,emulator_controller_pb2 as m,emulator_controller_pb2_grpc as g
R=44100;N=R//50;n=0
def gen():
    global n
    t0=time.time();k=0
    while True:
        b=bytearray()
        for _ in range(N):
            v=0.45*(math.sin(2*math.pi*220*n/R)+.5*math.sin(2*math.pi*900*n/R)) if (n/R)%.6<.35 else 0
            b+=struct.pack('<h',int(v*21000));n+=1
        yield m.AudioPacket(format=m.AudioFormat(samplingRate=R,channels=m.AudioFormat.Mono,format=m.AudioFormat.AUD_FMT_S16,mode=m.AudioFormat.MODE_REAL_TIME),audio=bytes(b));k+=1
        d=t0+k*.02-time.time()
        if d>0: time.sleep(d)
while True:
    try: print('injetando',flush=True);g.EmulatorControllerStub(grpc.insecure_channel('127.0.0.1:8554')).injectAudio(gen())
    except Exception as e: print('som',str(e).replace('\n',' ')[:300],flush=True);time.sleep(2)
