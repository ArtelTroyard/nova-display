# sound.py <name> [seconds]: records what the game plays and prints how loud the test video's two tones are
# in each ear. left-440-right-1000.mp4 has 440 Hz on its left channel only and 1000 Hz on its right one.
import array, math, subprocess, sys

RATE = 44100
name = sys.argv[1]
seconds = int(sys.argv[2]) if len(sys.argv) > 2 else 3
recorder = subprocess.Popen(["parec", "-d", "game.monitor", "--format=s16le", f"--rate={RATE}", "--channels=2", "--raw"],
                            stdout=subprocess.PIPE)
size = seconds * RATE * 4
data = array.array("h", recorder.stdout.read(size))
recorder.terminate()


def level(samples, tone):
    """Loudness of one tone in dB, where 0 is a full-scale sine."""
    n = len(samples)
    step = 2 * math.pi * tone / RATE
    re = sum(s * math.cos(step * i) * (1 - math.cos(2 * math.pi * i / n)) for i, s in enumerate(samples))
    im = sum(s * math.sin(step * i) * (1 - math.cos(2 * math.pi * i / n)) for i, s in enumerate(samples))
    return 20 * math.log10(max(2 * math.hypot(re, im) / n / 32768, 1e-6))


left, right = data[0::2], data[1::2]
low = level(left, 440), level(right, 440)
high = level(left, 1000), level(right, 1000)
print(f"sound {name}: 440 Hz left ear {low[0]:.1f} dB, right ear {low[1]:.1f} dB, difference {low[0] - low[1]:+.1f} | "
      f"1000 Hz left ear {high[0]:.1f} dB, right ear {high[1]:.1f} dB, difference {high[0] - high[1]:+.1f}")
