import array
import os
import socket
import time
import sounddevice as sd

PORT = 5556
SECRET = os.environ.get("AUDIO_SECRET")
if not SECRET:
    raise SystemExit("Set AUDIO_SECRET first (same value as audio.secret in android/local.properties).")

DEVICE = os.environ.get("AUDIO_DEVICE")
if DEVICE is not None and DEVICE.isdigit():
    DEVICE = int(DEVICE)

extra = None
if DEVICE is not None:
    info = sd.query_devices(DEVICE)
    api = sd.query_hostapis(info["hostapi"])["name"]
    if "WASAPI" in api:
        extra = sd.WasapiSettings(auto_convert=True)
    print(f"Output: {info['name']} ({api})")


def read_line(conn, limit=128):
    """Read one line (up to a newline) without swallowing audio bytes after it."""
    buf = b""
    while len(buf) < limit:
        c = conn.recv(1)
        if not c:
            return None
        if c == b"\n":
            return buf.decode(errors="replace")
        buf += c
    return None


def stream(conn):
    total, peak, last = 0, 0, time.time()
    leftover = b""
    with sd.RawOutputStream(samplerate=48000, channels=2, dtype="int16",
                            latency="low", blocksize=960,
                            device=DEVICE, extra_settings=extra) as out:
        while True:
            try:
                d = conn.recv(3840)
            except socket.timeout:
                continue
            if not d:
                break
            total += len(d)
            a = array.array("h")
            a.frombytes(d[:len(d) - (len(d) % 2)])
            if a:
                peak = max(peak, max(abs(x) for x in a))
            if time.time() - last >= 1:
                print(f"{total} bytes/s, peak amplitude {peak}")
                total, peak, last = 0, 0, time.time()
            d = leftover + d
            cut = len(d) - (len(d) % 4)  # keep whole stereo frames
            out.write(d[:cut])
            leftover = d[cut:]


server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
server.bind(("0.0.0.0", PORT))
server.listen(1)
server.settimeout(1.0)
ips = socket.gethostbyname_ex(socket.gethostname())[2]
print(f"Waiting for the phone on port {PORT}. This PC's addresses: {', '.join(ips)}")

while True:
    try:
        conn, addr = server.accept()
    except socket.timeout:
        continue
    print(f"Connection from {addr[0]}")
    conn.settimeout(5)
    try:
        line = read_line(conn)
        if line != f"AUTH {SECRET}":
            print("Rejected: wrong secret")
            continue
        conn.settimeout(1.0)
        conn.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
        print("Phone connected, streaming...")
        stream(conn)
    except OSError as e:
        print(f"Connection error: {e}")
    finally:
        conn.close()
    print("Phone disconnected. Waiting again...")