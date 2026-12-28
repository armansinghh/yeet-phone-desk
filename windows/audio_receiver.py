import array
import os
import socket
import time
import sounddevice as sd

HOST = os.environ.get("PHONE_HOST", "127.0.0.1")
PORT = 5556
SECRET = os.environ.get("AUDIO_SECRET", "secret")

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

s = socket.create_connection((HOST, PORT))
s.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
s.sendall(f"AUTH {SECRET}\n".encode())
print(f"Connected to {HOST}:{PORT}, streaming...")

total, peak, last = 0, 0, time.time()
leftover = b""
with sd.RawOutputStream(samplerate=48000, channels=2, dtype="int16",
                        latency="low", blocksize=960,
                        device=DEVICE, extra_settings=extra) as out:
    while True:
        d = s.recv(3840)
        if not d:
            print("Stream closed by phone.")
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
        cut = len(d) - (len(d) % 4)
        out.write(d[:cut])
        leftover = d[cut:]