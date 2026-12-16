#!/usr/bin/env python3
"""Synthesize AutoWelcome's built-in sound effects.

Every sound here is generated from scratch with plain math (sine/FM tones,
filtered noise and envelopes), so the output files carry no third-party
audio and no licensing strings attached.

Usage:
    python3 tools/generate_sounds.py [output_dir]

Default output dir: app/src/main/res/raw
Requires: numpy
"""

from __future__ import annotations

import os
import sys
import wave

import numpy as np

SR = 44100
RNG = np.random.default_rng(20261216)


# --------------------------------------------------------------------------
# Building blocks
# --------------------------------------------------------------------------

def t_axis(dur: float) -> np.ndarray:
    return np.arange(int(dur * SR)) / SR


def silence(dur: float) -> np.ndarray:
    return np.zeros(int(dur * SR))


def adsr(n: int, a: float = 0.005, d: float = 0.08, s: float = 0.6, r: float = 0.15) -> np.ndarray:
    a_n, d_n, r_n = int(a * SR), int(d * SR), int(r * SR)
    s_n = max(n - a_n - d_n - r_n, 0)
    env = np.concatenate([
        np.linspace(0, 1, a_n, endpoint=False),
        np.linspace(1, s, d_n, endpoint=False),
        np.full(s_n, s),
        np.linspace(s, 0, r_n),
    ])
    if len(env) < n:
        env = np.pad(env, (0, n - len(env)))
    return env[:n]


def exp_decay(n: int, tau: float, attack: float = 0.004) -> np.ndarray:
    t = np.arange(n) / SR
    env = np.exp(-t / tau)
    a_n = max(int(attack * SR), 1)
    env[:a_n] *= np.linspace(0, 1, a_n)
    return env


def sine(freq, dur: float, phase: float = 0.0) -> np.ndarray:
    t = t_axis(dur)
    if np.isscalar(freq):
        return np.sin(2 * np.pi * freq * t + phase)
    inst = 2 * np.pi * np.cumsum(freq) / SR
    return np.sin(inst + phase)


def glide(f0: float, f1: float, dur: float, curve: str = "exp") -> np.ndarray:
    n = int(dur * SR)
    if curve == "exp":
        return f0 * (f1 / f0) ** np.linspace(0, 1, n)
    return np.linspace(f0, f1, n)


def square(freq: float, dur: float, duty: float = 0.5) -> np.ndarray:
    # Band-limited-ish square via additive odd harmonics (keeps it soft).
    t = t_axis(dur)
    out = np.zeros_like(t)
    k = 1
    while k * freq < SR / 4 and k < 30:
        out += np.sin(2 * np.pi * k * freq * t) / k
        k += 2
    return out * (4 / np.pi) * 0.6


def fm_bell(freq: float, dur: float, ratio: float = 3.5, index: float = 2.2, tau: float = 0.45) -> np.ndarray:
    t = t_axis(dur)
    n = len(t)
    mod_env = exp_decay(n, tau * 0.6)
    mod = index * mod_env * np.sin(2 * np.pi * freq * ratio * t)
    carrier = np.sin(2 * np.pi * freq * t + mod)
    return carrier * exp_decay(n, tau)


def pluck_tone(freq: float, dur: float, tau: float = 0.25) -> np.ndarray:
    t = t_axis(dur)
    tone = (np.sin(2 * np.pi * freq * t)
            + 0.35 * np.sin(2 * np.pi * 2 * freq * t)
            + 0.12 * np.sin(2 * np.pi * 3 * freq * t))
    return tone * exp_decay(len(t), tau)


def lowpass(x: np.ndarray, cutoff) -> np.ndarray:
    """One-pole low-pass; cutoff may be a scalar or per-sample array."""
    cutoff = np.broadcast_to(np.asarray(cutoff, dtype=float), x.shape)
    alpha = 1 - np.exp(-2 * np.pi * cutoff / SR)
    y = np.empty_like(x)
    acc = 0.0
    for i in range(len(x)):
        acc += alpha[i] * (x[i] - acc)
        y[i] = acc
    return y


def highpass(x: np.ndarray, cutoff: float) -> np.ndarray:
    return x - lowpass(x, cutoff)


def noise(dur: float) -> np.ndarray:
    return RNG.uniform(-1, 1, int(dur * SR))


def place(track: np.ndarray, clip: np.ndarray, at: float, gain: float = 1.0) -> np.ndarray:
    start = int(at * SR)
    end = start + len(clip)
    if end > len(track):
        track = np.pad(track, (0, end - len(track)))
    track[start:end] += clip * gain
    return track


def echo(x: np.ndarray, delay: float = 0.11, feedback: float = 0.32, taps: int = 4) -> np.ndarray:
    d = int(delay * SR)
    out = np.pad(x, (0, d * taps))
    for k in range(1, taps + 1):
        out[d * k:d * k + len(x)] += x * (feedback ** k)
    return out


def fade_tail(x: np.ndarray, dur: float = 0.04) -> np.ndarray:
    n = min(int(dur * SR), len(x))
    x = x.copy()
    x[-n:] *= np.linspace(1, 0, n)
    return x


def finish(x: np.ndarray, target_rms: float = 0.16, peak: float = 0.89) -> np.ndarray:
    x = x - np.mean(x)
    x = highpass(x, 40.0)
    rms = np.sqrt(np.mean(x ** 2))
    if rms > 0:
        x *= target_rms / rms
    p = np.max(np.abs(x))
    if p > peak:
        # Soft-knee limiter: tanh above the knee keeps transients musical.
        x = np.tanh(x / peak * 1.1) * peak / np.tanh(1.1)
        x *= peak / max(np.max(np.abs(x)), 1e-9)
    # Trim trailing near-silence, keep a short tail.
    thresh = 0.002
    idx = np.nonzero(np.abs(x) > thresh)[0]
    if len(idx):
        x = x[: min(len(x), idx[-1] + int(0.05 * SR))]
    return fade_tail(x)


def note(name: str) -> float:
    names = {"C": -9, "C#": -8, "D": -7, "D#": -6, "E": -5, "F": -4, "F#": -3,
             "G": -2, "G#": -1, "A": 0, "A#": 1, "B": 2}
    pitch, octave = name[:-1], int(name[-1])
    return 440.0 * 2 ** ((names[pitch] + 12 * (octave - 4)) / 12)


# --------------------------------------------------------------------------
# Welcome / boot sounds
# --------------------------------------------------------------------------

def hud_boot_sweep() -> np.ndarray:
    """Rising filtered sweep that lands on three confirmation blips."""
    dur = 0.9
    f = glide(180, 1400, dur)
    sweep = sine(f, dur) * 0.5 + sine(f * 2.01, dur) * 0.2
    n = noise(dur) * 0.25
    n = lowpass(n, np.linspace(300, 5000, len(n)))
    body = (sweep + n) * adsr(len(f), a=0.05, d=0.1, s=0.8, r=0.12)
    track = silence(1.9)
    track = place(track, body, 0.0, 0.8)
    for i, fr in enumerate([note("E6"), note("E6"), note("B6")]):
        blip = sine(fr, 0.07) * adsr(int(0.07 * SR), a=0.003, d=0.02, s=0.7, r=0.03)
        track = place(track, blip, 0.95 + i * 0.12, 0.7 if i < 2 else 0.85)
    tail = fm_bell(note("B5"), 0.8, ratio=2.0, index=1.2, tau=0.3)
    track = place(track, tail, 1.3, 0.5)
    return echo(track, 0.09, 0.25, 3)


def all_green_triad() -> np.ndarray:
    """Bright major arpeggio, the "system all green" feel."""
    track = silence(1.8)
    for i, nm in enumerate(["C5", "E5", "G5", "C6"]):
        track = place(track, fm_bell(note(nm), 1.1, ratio=2.0, index=1.6, tau=0.35), i * 0.11, 0.55)
    track = place(track, fm_bell(note("G6"), 0.9, ratio=3.0, index=0.8, tau=0.4), 0.48, 0.25)
    return echo(track, 0.13, 0.28, 3)


def warp_engage() -> np.ndarray:
    """Noise riser that drops into a deep boom."""
    rise_d = 0.9
    n = noise(rise_d)
    cutoff = np.geomspace(200, 7000, len(n))
    riser = lowpass(n, cutoff) * np.linspace(0.05, 1.0, len(n)) ** 2
    tone = sine(glide(90, 360, rise_d), rise_d) * np.linspace(0, 0.6, int(rise_d * SR))
    boom_d = 1.1
    boom = sine(glide(110, 42, boom_d), boom_d) * exp_decay(int(boom_d * SR), 0.35)
    shimmer = fm_bell(note("A5"), 1.0, ratio=1.5, index=2.5, tau=0.25)
    track = silence(2.1)
    track = place(track, riser, 0.0, 0.7)
    track = place(track, tone, 0.0, 0.5)
    track = place(track, boom, rise_d, 1.0)
    track = place(track, shimmer, rise_d + 0.02, 0.35)
    return track


def data_handshake() -> np.ndarray:
    """Short digital chirps, like two systems agreeing to talk."""
    track = silence(1.3)
    seq = [1800, 2400, 1200, 3000, 2000, 2600, 1500, 3200]
    for i, fr in enumerate(seq):
        d = 0.045
        chirp = sine(glide(fr, fr * 1.15, d), d) * adsr(int(d * SR), a=0.002, d=0.01, s=0.8, r=0.01)
        track = place(track, chirp, i * 0.065, 0.45)
    lock = pluck_tone(note("A5"), 0.6, 0.18) + 0.6 * pluck_tone(note("E6"), 0.6, 0.18)
    track = place(track, lock, 0.6, 0.6)
    return echo(track, 0.07, 0.2, 2)


def soft_bell() -> np.ndarray:
    """Gentle two-note bell, quiet enough for late-night drives."""
    track = silence(2.2)
    track = place(track, fm_bell(note("G5"), 1.6, ratio=3.5, index=1.0, tau=0.7), 0.0, 0.6)
    track = place(track, fm_bell(note("D6"), 1.6, ratio=3.5, index=0.9, tau=0.7), 0.32, 0.5)
    track = lowpass(track, 4500)
    return echo(track, 0.18, 0.22, 3)


def ignition_pulse() -> np.ndarray:
    """Engine-start heartbeat followed by a rising power tone."""
    track = silence(1.8)
    for i in range(3):
        d = 0.16
        thump = sine(glide(95, 48, d), d) * exp_decay(int(d * SR), 0.06)
        track = place(track, thump, i * 0.2, 1.0)
    rise_d = 0.75
    f = glide(220, 880, rise_d)
    saw_ish = sine(f, rise_d) + 0.5 * sine(f * 2, rise_d) + 0.25 * sine(f * 3, rise_d)
    saw_ish = lowpass(saw_ish, np.linspace(600, 4000, len(saw_ish)))
    track = place(track, saw_ish * adsr(len(f), a=0.02, d=0.05, s=0.9, r=0.1), 0.62, 0.45)
    track = place(track, pluck_tone(note("A5"), 0.5, 0.15), 1.36, 0.6)
    return track


def retro_arcade() -> np.ndarray:
    """8-bit style start jingle (soft square waves)."""
    track = silence(1.3)
    seq = ["C5", "E5", "G5", "C6", "E6", "G6"]
    for i, nm in enumerate(seq):
        d = 0.085
        tone = square(note(nm), d) * adsr(int(d * SR), a=0.002, d=0.02, s=0.7, r=0.02)
        track = place(track, tone, i * 0.075, 0.35)
    end_d = 0.45
    end = square(note("C7"), end_d) * adsr(int(end_d * SR), a=0.002, d=0.05, s=0.6, r=0.25)
    track = place(track, end, len(seq) * 0.075 + 0.02, 0.32)
    return lowpass(track, 6000)


def cockpit_ready() -> np.ndarray:
    """Two-tone aviation-style "ding-dong" with a soft pad underneath."""
    track = silence(2.0)
    track = place(track, fm_bell(note("E5"), 1.2, ratio=1.0, index=0.6, tau=0.55), 0.0, 0.6)
    track = place(track, fm_bell(note("C5"), 1.4, ratio=1.0, index=0.6, tau=0.65), 0.42, 0.6)
    pad_d = 1.6
    pad = (sine(note("C4"), pad_d) + sine(note("G4"), pad_d) * 0.6) * adsr(int(pad_d * SR), a=0.3, d=0.2, s=0.6, r=0.6)
    track = place(track, pad, 0.1, 0.12)
    return track


# --------------------------------------------------------------------------
# Alert sounds (low battery)
# --------------------------------------------------------------------------

def alert_double_beep() -> np.ndarray:
    track = silence(1.0)
    for rep in range(2):
        for i in range(2):
            d = 0.09
            beep = (sine(1760, d) + 0.3 * sine(3520, d)) * adsr(int(d * SR), a=0.003, d=0.02, s=0.85, r=0.02)
            track = place(track, beep, rep * 0.42 + i * 0.13, 0.6)
    return track


def alert_soft_klaxon() -> np.ndarray:
    """Two-tone attention signal, rounded so it's not harsh in a cabin."""
    track = silence(1.5)
    for i in range(3):
        for j, fr in enumerate([660, 880]):
            d = 0.2
            tone = sine(fr, d) + 0.4 * sine(fr * 2, d) + 0.15 * sine(fr * 3, d)
            tone *= adsr(int(d * SR), a=0.01, d=0.03, s=0.85, r=0.04)
            track = place(track, tone, i * 0.44 + j * 0.21, 0.5)
    return lowpass(track, 5000)


def alert_power_low() -> np.ndarray:
    """Descending "energy draining" tones."""
    track = silence(1.4)
    for i, nm in enumerate(["A5", "F5", "D5"]):
        d = 0.24
        tone = sine(note(nm), d) * adsr(int(d * SR), a=0.004, d=0.05, s=0.7, r=0.08)
        tone += 0.3 * sine(note(nm) * 2, d) * adsr(int(d * SR), a=0.004, d=0.05, s=0.4, r=0.08)
        track = place(track, tone, i * 0.26, 0.6)
    wob_d = 0.5
    wob_f = note("A4") * (1 + 0.03 * np.sin(2 * np.pi * 7 * t_axis(wob_d)))
    wob = sine(wob_f, wob_d) * adsr(int(wob_d * SR), a=0.01, d=0.1, s=0.6, r=0.2)
    track = place(track, wob, 0.8, 0.5)
    return track


def alert_radar_ping() -> np.ndarray:
    """Sonar-like ping, urgent but not alarming."""
    track = silence(1.6)
    for i in range(2):
        ping = fm_bell(1320, 0.7, ratio=1.0, index=0.3, tau=0.18)
        track = place(track, ping, i * 0.55, 0.7)
    return echo(track, 0.16, 0.35, 3)


# --------------------------------------------------------------------------
# Shutdown sounds
# --------------------------------------------------------------------------

def power_down_sweep() -> np.ndarray:
    dur = 1.2
    f = glide(900, 70, dur)
    tone = sine(f, dur) + 0.4 * sine(f * 1.5, dur)
    tone = lowpass(tone, np.geomspace(5000, 300, len(tone)))
    tone *= adsr(len(f), a=0.01, d=0.1, s=0.85, r=0.4)
    track = silence(1.5)
    track = place(track, tone, 0.0, 0.8)
    click = noise(0.012) * exp_decay(int(0.012 * SR), 0.003)
    track = place(track, click, 1.25, 0.6)
    return track


def goodbye_chime() -> np.ndarray:
    """Warm descending triad, "see you next drive"."""
    track = silence(2.0)
    for i, nm in enumerate(["G5", "E5", "C5"]):
        track = place(track, fm_bell(note(nm), 1.2, ratio=2.0, index=1.2, tau=0.45), i * 0.17, 0.55)
    track = place(track, fm_bell(note("C4"), 1.4, ratio=1.0, index=0.4, tau=0.6), 0.5, 0.3)
    return echo(lowpass(track, 5000), 0.15, 0.25, 3)


def system_offline() -> np.ndarray:
    """Descending HUD blips, then the screen "switches off"."""
    track = silence(1.4)
    for i, fr in enumerate([2400, 1900, 1500, 1150]):
        d = 0.06
        blip = sine(fr, d) * adsr(int(d * SR), a=0.002, d=0.015, s=0.7, r=0.02)
        track = place(track, blip, i * 0.09, 0.5)
    off_d = 0.5
    off = sine(glide(600, 40, off_d), off_d) * exp_decay(int(off_d * SR), 0.12)
    track = place(track, off, 0.42, 0.8)
    hum = sine(50, 0.4) * np.linspace(0.3, 0, int(0.4 * SR))
    track = place(track, hum, 0.42, 0.25)
    return track


def night_fade() -> np.ndarray:
    """Very soft pad that fades out, gentle for night parking."""
    dur = 1.9
    t = t_axis(dur)
    chord = sum(np.sin(2 * np.pi * note(nm) * t) for nm in ["A3", "E4", "A4", "C#5"])
    chord *= adsr(len(t), a=0.25, d=0.2, s=0.6, r=1.0)
    chord = lowpass(chord, np.geomspace(3000, 400, len(t)))
    return chord


SOUNDS = {
    # welcome
    "builtin_hud_boot": hud_boot_sweep,
    "builtin_all_green": all_green_triad,
    "builtin_warp_engage": warp_engage,
    "builtin_data_handshake": data_handshake,
    "builtin_soft_bell": soft_bell,
    "builtin_ignition_pulse": ignition_pulse,
    "builtin_retro_arcade": retro_arcade,
    "builtin_cockpit_ready": cockpit_ready,
    # alerts
    "builtin_alert_double_beep": alert_double_beep,
    "builtin_alert_klaxon": alert_soft_klaxon,
    "builtin_alert_power_low": alert_power_low,
    "builtin_alert_radar_ping": alert_radar_ping,
    # shutdown
    "builtin_power_down_sweep": power_down_sweep,
    "builtin_goodbye_chime": goodbye_chime,
    "builtin_system_offline": system_offline,
    "builtin_night_fade": night_fade,
}


# Calm sounds are mastered a little quieter on purpose.
QUIET = {"builtin_soft_bell", "builtin_night_fade", "builtin_cockpit_ready"}
QUIET_RMS = 0.11


def write_wav(path: str, x: np.ndarray) -> None:
    pcm = np.clip(x * 32767, -32768, 32767).astype("<i2")
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())


def main() -> None:
    out_dir = sys.argv[1] if len(sys.argv) > 1 else os.path.join(
        os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res", "raw")
    os.makedirs(out_dir, exist_ok=True)
    for name, fn in SOUNDS.items():
        audio = finish(fn(), target_rms=QUIET_RMS if name in QUIET else 0.16)
        path = os.path.join(out_dir, f"{name}.wav")
        write_wav(path, audio)
        print(f"{name}.wav  {len(audio) / SR:.2f}s")


if __name__ == "__main__":
    main()
