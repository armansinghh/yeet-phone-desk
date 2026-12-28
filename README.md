# Yeet: Wireless Phone Desk

Yeet is an open-source project that connects android phone to PC over the local network. Use the phone as extra display, move your PC mouse and keyboard onto it, and play its audio through PC headphones. All over local wifi, with no account or cloud.

## Status

- Audio: Done (kinda🤔)
- Mouse and keyboard: planned
- Extended display: planned


## Planned connection modes

Mouse and keyboard need `adb`, so Yeet will support three ways to connect:

1. **USB:** plug in the cable. No network needed, and it's the fastest
2. **Hotspot:** plug in USB once to enable wireless mode, then unplug
3. **Wi-Fi:** pair once with Android's Wireless debugging (may not work on public or shared networks, which often block device-to-device traffic)

