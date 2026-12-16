"""Launch the optional PC service. Bind both listeners to this computer only."""
from pathlib import Path
import os, subprocess, time, sys, secrets
from urllib.request import Request,urlopen
import server

def main():
    directory=Path(__file__).resolve().parent
    model=directory/"qwen.gguf"
    engine=directory/"runtime"/"llama-server.exe"
    if not model.is_file() or not engine.is_file():
        sys.exit("Open this script from the extracted local AI kit.")
    secret=secrets.token_hex(24)
    os.environ.update(MODEL_URL="http://127.0.0.1:18790/v1/chat/completions",MODEL_KEY=secret,MODEL_NAME="qwen")
    print("Starting Qwen 2.5 on this PC ...",flush=True)
    app=server.ThreadingHTTPServer(("127.0.0.1",8787),server.Handler)
    with (directory/"runtime.log").open("wb") as log:
        child=subprocess.Popen([str(engine),"-m",str(model),"--host","127.0.0.1","--port","18790",
            "-t","4","-c","4096","-np","1","--no-webui","--api-key",secret],stdout=log,
            stderr=subprocess.STDOUT,cwd=engine.parent)
        try:
            for _ in range(90):
                if child.poll() is not None:raise RuntimeError("See runtime.log")
                try:
                    with urlopen(Request("http://127.0.0.1:18790/health",headers={"Authorization":"Bearer "+secret}),timeout=2) as r:
                        if r.status==200:break
                except OSError: time.sleep(.5)
            else:raise TimeoutError("See runtime.log")
            print("Ready! Android emulator: http://10.0.2.2:8787/guide",flush=True)
            print("Press Ctrl+C to stop.",flush=True)
            app.serve_forever()
        except KeyboardInterrupt:pass
        finally:
            app.server_close()
            child.terminate()
            child.wait(timeout=10)
if __name__=="__main__":main()
