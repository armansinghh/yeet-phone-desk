# Yeet: Wireless Phone Desk

Yeet is an open-source project that connects android phone to PC over the local network. Use the phone as extra display, move your PC mouse and keyboard onto it, and play its audio through PC headphones. All over local wifi, with no account or cloud.

## Status

- Audio: Done (kinda🤔)
- Mouse and keyboard: planned
- Extended display: planned
  

## Run

this was performed using following connection modes:

1. android's hotspot was on and pc was connected from it
2. both android and pc was connected to same wifi network

### On windows

1. set the environment variables"
   ```poweshell
   $env:AUDIO_SECRET="from android/local.properties"
   $env:AUDIO_DEVICE="check from python -m sounddevive"
   ```
2. run `audio_receiver.py`
3. you would see output device name, waiting propmt and ip addresses.
4. you can leave terminal here and continue on android

### On android

1. open the app
2. accept the permissions
3. get IP from windows terminal and type it in text box
4. tap **start** and select **"Share entire screen"**
5. tap **share screen** 

to verify the connection, check the terminal you should see `Connection from 10.143...`, then `Phone connected, streaming...` and bytes/s lines

to exit, tap on stop screen sharing in notfiaction center or just force stop the app.


## Planned connection modes

Mouse and keyboard need `adb`, so Yeet will support three ways to connect:

1. **USB:** plug in the cable. No network needed, and it's the fastest
2. **Hotspot:** plug in USB once to enable wireless mode, then unplug
3. **Wi-Fi:** pair once with Android's Wireless debugging (may not work on public or shared networks, which often block device-to-device traffic)

