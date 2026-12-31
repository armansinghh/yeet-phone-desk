import ctypes
import sys
import time
from ctypes import wintypes

user32 = ctypes.windll.user32
user32.SetProcessDPIAware()

SIDE = (sys.argv[1] if len(sys.argv) > 1 else "right").lower()
if SIDE not in ("left", "right", "top", "bottom"):
    raise SystemExit("Usage: python edge_test.py [left|right|top|bottom]")

PHONE_W, PHONE_H = 1080, 2400  # phone screen size in pixels (demo value)

# the whole desktop (all monitors tgtr)
L = user32.GetSystemMetrics(76)  # left of virtual screen
T = user32.GetSystemMetrics(77)  # top
W = user32.GetSystemMetrics(78)  # width
H = user32.GetSystemMetrics(79)  # height
R, B = L + W - 1, T + H - 1
CX, CY = L + W // 2, T + H // 2
VK_ESCAPE = 0x1B


def get_pos():
    p = wintypes.POINT()
    user32.GetCursorPos(ctypes.byref(p))
    return p.x, p.y


def at_edge(x, y):
    return {"right": x >= R, "left": x <= L, "top": y <= T, "bottom": y >= B}[SIDE]


def enter(x, y):
    # where the pretend phone cursor appears, matching where u left the pc
    fx, fy = (x - L) / W, (y - T) / H
    if SIDE == "right":
        return 0, fy * PHONE_H
    if SIDE == "left":
        return PHONE_W - 1, fy * PHONE_H
    if SIDE == "top":
        return fx * PHONE_W, PHONE_H - 1
    return fx * PHONE_W, 0  # bottom


def returned(vx, vy):
    # true when the phone cursor crosses back over the edge it came in from
    return {"right": vx < 0, "left": vx > PHONE_W - 1,
            "top": vy > PHONE_H - 1, "bottom": vy < 0}[SIDE]


def back_to_pc(vx, vy):
    fx = min(max(vx / PHONE_W, 0), 1)
    fy = min(max(vy / PHONE_H, 0), 1)
    if SIDE == "right":
        return R - 2, T + int(fy * H)
    if SIDE == "left":
        return L + 2, T + int(fy * H)
    if SIDE == "top":
        return L + int(fx * W), T + 2
    return L + int(fx * W), B - 2  # bottom


print(f"phone is on the {SIDE}")
captured = False
vx = vy = 0.0
last_print = 0.0
try:
    while True:
        x, y = get_pos()
        if not captured:
            if at_edge(x, y):
                vx, vy = enter(x, y)
                captured = True
                user32.SetCursorPos(CX, CY)
                print(f"-> phone (enter at {vx:.0f}, {vy:.0f})")
        else:
            dx, dy = x - CX, y - CY
            if dx or dy:
                user32.SetCursorPos(CX, CY) # recenter so we measure the next move
                vx += dx
                vy += dy
                if returned(vx, vy):
                    user32.SetCursorPos(*back_to_pc(vx, vy))
                    captured = False
                    print("<- PC")
                    time.sleep(0.3) # let cursor leave the edge before rechecking
                    continue
                vx = min(max(vx, 0), PHONE_W - 1)
                vy = min(max(vy, 0), PHONE_H - 1)
                now = time.time()
                if now - last_print > 0.1:
                    print(f"phone cursor: {vx:.0f}, {vy:.0f}   (moved {dx}, {dy})")
                    last_print = now
            if user32.GetAsyncKeyState(VK_ESCAPE) & 0x8000:
                captured = False
                user32.SetCursorPos(CX, CY)
                print("released with Esc")
                time.sleep(0.5)
        time.sleep(0.002)
except KeyboardInterrupt:
    print("bye")