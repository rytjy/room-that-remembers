import numpy as np, wave, os

SR = 48000
DUR = 92.0
N = int(SR * DUR)
t = np.arange(N) / SR
rng = np.random.default_rng(20261202)

L = np.zeros(N, dtype=np.float64)
R = np.zeros(N, dtype=np.float64)

def add(sig, start, gain=1.0, pan=0.0):
    i = int(start * SR)
    if i >= N: return
    n = min(len(sig), N - i)
    gl = gain * np.sqrt((1 - pan) / 2)
    gr = gain * np.sqrt((1 + pan) / 2)
    L[i:i+n] += sig[:n] * gl
    R[i:i+n] += sig[:n] * gr

def env_ad(n, attack, decay, curve=3.0):
    a = max(1, int(attack * SR))
    e = np.ones(n)
    e[:a] = np.linspace(0, 1, a) ** 1.4
    tail = np.linspace(0, 1, n - a) if n > a else np.array([])
    if len(tail):
        e[a:] = np.exp(-curve * tail)
    return e

def tone(freq, dur, amp=0.2, attack=0.01, decay=3.0, pan=0.0, harmonics=(1.0, 0.35, 0.12)):
    n = int(dur * SR)
    tt = np.arange(n) / SR
    sig = np.zeros(n)
    for k, h in enumerate(harmonics, start=1):
        sig += h * np.sin(2 * np.pi * freq * k * tt)
    sig *= env_ad(n, attack, decay)
    sig *= amp / max(1e-9, np.max(np.abs(sig)))
    add(sig, 0, 1.0, pan)  # placeholder, actual add done by caller

def bell(freq, dur, amp, start, pan=0.0, attack=0.005, decay=2.2):
    n = int(dur * SR)
    tt = np.arange(n) / SR
    sig = np.zeros(n)
    for k, h in enumerate((1.0, 0.4, 0.18, 0.08), start=1):
        sig += h * np.sin(2 * np.pi * freq * k * tt + 0.03 * k)
    sig *= env_ad(n, attack, decay)
    sig *= amp / max(1e-9, np.max(np.abs(sig)))
    add(sig, start, 1.0, pan)

def lowpass(x, alpha):
    y = np.empty_like(x)
    acc = 0.0
    for i in range(len(x)):
        acc += alpha * (x[i] - acc)
        y[i] = acc
    return y

# room tone: soft filtered noise + low hum
noise = rng.normal(0, 1, N)
room = lowpass(noise, 0.0025)
room = room / max(1e-9, np.max(np.abs(room))) * 0.055
room *= np.minimum(1.0, t / 2.0) * np.minimum(1.0, (DUR - t) / 3.0)
add(room, 0, 1.0, -0.15)
add(room * 0.7, 0, 1.0, 0.15)

hum = 0.012 * np.sin(2 * np.pi * 55.0 * t) + 0.006 * np.sin(2 * np.pi * 110.0 * t + 0.4)
hum *= np.minimum(1.0, t / 4.0) * np.minimum(1.0, (DUR - t) / 4.0)
add(hum, 0, 1.0, 0.0)

# three morning seeds: 12, 24, 36 s
bell(523.25, 4.5, 0.16, 12.0, pan=-0.45, decay=2.6)
bell(392.00, 5.0, 0.14, 24.0, pan=0.10, decay=2.4)
bell(659.25, 5.5, 0.13, 36.0, pan=0.48, decay=2.2)

# evening transition: low drone from 42 s
drone_n = int(50 * SR)
drone_t = np.arange(drone_n) / SR
drone = (np.sin(2 * np.pi * 55.0 * drone_t) + 0.6 * np.sin(2 * np.pi * 82.5 * drone_t + 0.7)) * 0.03
drone *= np.minimum(1.0, drone_t / 6.0) * np.exp(-drone_t / 36.0)
add(drone, 42.0, 1.0, 0.0)

# replay bells: 51, 65, 78 s
bell(783.99, 7.0, 0.15, 51.0, pan=-0.55, decay=1.7)
bell(880.00, 7.0, 0.13, 65.0, pan=0.05, decay=1.6)
bell(987.77, 8.0, 0.12, 78.0, pan=0.55, decay=1.5)

# airy breath swells behind replays
for start, dur, amp in ((50.0, 9.0, 0.018), (64.0, 9.0, 0.016), (77.0, 10.0, 0.014)):
    n = int(dur * SR)
    seg = lowpass(rng.normal(0, 1, n), 0.002)
    seg = seg / max(1e-9, np.max(np.abs(seg)))
    tt = np.arange(n) / SR
    seg *= np.sin(np.pi * np.minimum(1, tt / dur)) ** 2 * amp
    add(seg, start, 1.0, 0.0)

# final pad 84-92 s
pad_n = int(9 * SR)
pad_t = np.arange(pad_n) / SR
pad = (np.sin(2 * np.pi * 220.0 * pad_t) + 0.55 * np.sin(2 * np.pi * 277.18 * pad_t + 0.5) + 0.35 * np.sin(2 * np.pi * 329.63 * pad_t + 1.1)) * 0.032
pad *= np.minimum(1.0, pad_t / 2.5) * np.maximum(0.0, 1.0 - pad_t / 9.0) ** 1.6
add(pad, 83.5, 1.0, 0.0)

mix = np.stack([L, R], axis=1)
mix *= np.minimum(1.0, t / 1.5)[:, None]
mix *= np.minimum(1.0, (DUR - t) / 3.0)[:, None]
peak = np.max(np.abs(mix))
if peak > 0:
    mix = mix / peak * 0.72
pcm = (mix * 32767).astype(np.int16)

out = "/tmp/pico_soundtrack.wav"
with wave.open(out, "wb") as w:
    w.setnchannels(2)
    w.setsampwidth(2)
    w.setframerate(SR)
    w.writeframes(pcm.tobytes())
print(out, os.path.getsize(out), "bytes", round(DUR, 1), "s", "peak", round(float(np.max(np.abs(mix))), 3))
