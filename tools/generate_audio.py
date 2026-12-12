#!/usr/bin/env python3
"""Generates Moonlit Dreams' original, gentle alarm sounds.

Everything here is synthesised from scratch with additive sine partials and
exponential envelopes - no third-party samples, no default Android alarm tones.
Output is mono 16-bit PCM WAV, 22.05 kHz
(gentle material is low frequency, so this keeps the APK small with no audible loss), which Android plays natively from res/raw.

Run with:  python3 tools/generate_audio.py
"""
import math
import os
import random
import struct
import wave

SR = 22050
OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                       "app", "src", "main", "res", "raw")


def write_wav(name, samples):
    path = os.path.join(OUT_DIR, name)
    peak = max(1e-9, max(abs(s) for s in samples))
    # Gentle headroom; these are meant to be quiet, not loud.
    scale = 0.62 / peak
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        frames = bytearray()
        for s in samples:
            v = int(max(-1.0, min(1.0, s * scale)) * 32000)
            frames += struct.pack("<h", v)
        w.writeframes(bytes(frames))
    print(f"wrote {path} ({len(samples)/SR:.1f}s)")


def env_adsr(n, attack, decay, sustain, release, total):
    """Simple ADSR measured in seconds, returns per-sample gain."""
    out = []
    a = int(attack * SR)
    d = int(decay * SR)
    s = int((total - attack - decay - release) * SR)
    r = int(release * SR)
    for i in range(n):
        if i < a:
            out.append(i / max(1, a))
        elif i < a + d:
            out.append(1.0 - (1.0 - sustain) * ((i - a) / max(1, d)))
        elif i < a + d + s:
            out.append(sustain)
        elif i < a + d + s + r:
            out.append(sustain * (1.0 - (i - a - d - s) / max(1, r)))
        else:
            out.append(0.0)
    return out


def sine_partial(freq, n, amp=1.0, phase=0.0):
    w = 2 * math.pi * freq
    return [amp * math.sin(w * i / SR + phase) for i in range(n)]


def bell(freq, dur=4.0, brightness=0.55):
    """A struck-bell like tone: inharmonic partials with independent decays."""
    n = int(dur * SR)
    partials = [
        (1.00, 1.00, 1.0),
        (2.00, 0.42, 0.62),
        (2.76, 0.22, 0.42),
        (3.99, 0.16, 0.30),
        (5.40, 0.09, 0.20),
        (8.93, 0.05, 0.12),
    ]
    out = [0.0] * n
    for ratio, amp, decay in partials:
        f = freq * ratio
        if f > SR / 2.2:
            continue
        two_pi_f = 2 * math.pi * f
        k = 1.0 / (decay * dur * brightness * 3.0)
        a = amp * 0.30
        for i in range(n):
            t = i / SR
            out[i] += a * math.exp(-t * (1.6 / decay)) * math.sin(two_pi_f * t)
    # soft attack so it never clicks or startles
    att = int(0.004 * SR)
    for i in range(min(att, n)):
        out[i] *= i / att
    return out


def mix_into(dest, src, offset):
    for i, v in enumerate(src):
        j = offset + i
        if 0 <= j < len(dest):
            dest[j] += v


def drone(freqs, dur, level=0.10):
    n = int(dur * SR)
    out = [0.0] * n
    for idx, f in enumerate(freqs):
        detune = 1.0 + 0.0018 * ((idx % 3) - 1)
        ff = f * detune
        two_pi_f = 2 * math.pi * ff
        for i in range(n):
            t = i / SR
            # slow breathing amplitude - never static, never pulsing fast
            breath = 0.65 + 0.35 * math.sin(2 * math.pi * 0.055 * t + idx)
            fade = min(1.0, t / 3.0) * min(1.0, (dur - t) / 4.0)
            out[i] += level * breath * fade * math.sin(two_pi_f * t + idx)
    return out


def soft_chime(freq, dur=3.2):
    n = int(dur * SR)
    out = [0.0] * n
    for ratio, amp in ((1.0, 1.0), (2.0, 0.25), (3.01, 0.08)):
        f = freq * ratio
        two_pi_f = 2 * math.pi * f
        for i in range(n):
            t = i / SR
            out[i] += amp * math.exp(-t * 1.5) * math.sin(two_pi_f * t) * 0.25
    att = int(0.02 * SR)
    for i in range(min(att, n)):
        out[i] *= i / att
    return out


def gentle_bells():
    """Nine Bells - descending pentatonic bells over a very quiet drone."""
    dur = 19.0
    buf = drone([55.0, 82.5, 110.0], dur, level=0.05)
    # A minor pentatonic, descending slowly.
    notes = [440.00, 392.00, 329.63, 293.66, 261.63, 220.00, 196.00, 164.81, 146.83]
    for i, f in enumerate(notes):
        start = int((i * 1.85) * SR)
        mix_into(buf, bell(f, dur=6.0, brightness=0.42), start)
    write_wav("alarm_gentle_bells.wav", buf)


def midnight_chimes():
    """Midnight Chimes - three rising chimes, very slow and airy."""
    dur = 18.0
    buf = drone([98.0, 146.83, 174.61], dur, level=0.06)
    seq = [261.63, 329.63, 392.00, 329.63, 261.63, 293.66]
    for i, f in enumerate(seq):
        mix_into(buf, soft_chime(f, 5.0), int(i * 2.6 * SR))
    write_wav("alarm_midnight_chimes.wav", buf)


def still_water():
    """Still Water - soft filtered noise swells with a faint singing bowl."""
    dur = 20.0
    n = int(dur * SR)
    random.seed(7)
    buf = [0.0] * n
    # one-pole lowpass noise = ocean-ish breath, deliberately dull
    lp = 0.0
    for i in range(n):
        t = i / SR
        white = random.uniform(-1.0, 1.0)
        lp += 0.0016 * (white - lp)
        swell = 0.45 + 0.55 * (0.5 + 0.5 * math.sin(2 * math.pi * 0.045 * t - 1.2))
        buf[i] = lp * 22.0 * swell * 0.30
    mix_into(buf, drone([73.42, 110.0], dur, level=0.07), 0)
    for i, f in enumerate([220.0, 246.94]):
        mix_into(buf, bell(f, dur=9.0, brightness=0.35), int((3 + i * 6.5) * SR))
    write_wav("alarm_still_water.wav", buf)


def lunar_dawn():
    """Lunar Dawn - slow major-seventh arpeggio, warm and unhurried."""
    dur = 18.0
    buf = drone([65.41, 98.0, 130.81], dur, level=0.06)
    arp = [261.63, 329.63, 392.00, 493.88, 392.00, 329.63, 261.63, 196.00]
    for i, f in enumerate(arp):
        mix_into(buf, bell(f, dur=5.5, brightness=0.30), int(i * 2.1 * SR))
    write_wav("alarm_lunar_dawn.wav", buf)


def night_rain():
    """Night Rain - soft, spectral rain with distant bells."""
    dur = 21.0
    n = int(dur * SR)
    random.seed(11)
    buf = [0.0] * n
    lp = 0.0
    for i in range(n):
        white = random.uniform(-1.0, 1.0)
        lp += 0.0045 * (white - lp)
        t = i / SR
        fade = min(1.0, t / 4.0) * min(1.0, (dur - t) / 5.0)
        buf[i] = lp * 9.0 * fade * 0.55
    mix_into(buf, drone([55.0, 82.41], dur, level=0.05), 0)
    for i, f in enumerate([329.63, 293.66, 246.94]):
        mix_into(buf, soft_chime(f, 6.0), int((4 + i * 5.5) * SR))
    write_wav("alarm_night_rain.wav", buf)


if __name__ == "__main__":
    os.makedirs(OUT_DIR, exist_ok=True)
    gentle_bells()
    midnight_chimes()
    still_water()
    lunar_dawn()
    night_rain()
