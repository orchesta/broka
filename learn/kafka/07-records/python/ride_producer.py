import json
import random
import sys
import time

from confluent_kafka import Producer

# The topic, how many rides to write, and a compression type: none (the default), gzip, snappy, lz4 or zstd.
topic = sys.argv[1]
rides = int(sys.argv[2])
compression = sys.argv[3] if len(sys.argv) > 3 else "none"

producer = Producer({
    "bootstrap.servers": "localhost:19236",
    # On by default in the Java client, off by default in this one.
    "enable.idempotence": True,
    # The producer compresses each batch of records before it sends it.
    "compression.type": compression,
})

# The same seed on every run, so every run writes the same rides.
rng = random.Random(7)
now = int(time.time() * 1000)
written = 0
failed = 0


def on_delivery(label):
    def report(error, msg):
        global written, failed
        if error is not None:
            failed += 1
            print(f"{label} failed: {error.str()}")
        else:
            written += 1
    return report


for ride in range(1, rides + 1):
    bike = f"bike-{1000 + rng.randrange(1000)}"
    value = json.dumps({
        "bike": bike,
        "from": f"station-{rng.randint(1, 12):02d}",
        "to": f"station-{rng.randint(1, 12):02d}",
        "minutes": rng.randint(4, 58),
    }, separators=(",", ":"))
    # The lock sends the rides it kept while it had no signal. The first ended as many minutes ago as there
    # are rides, the last one a minute ago.
    minutes_ago = rides - ride + 1
    ended_at = now - minutes_ago * 60_000
    headers = [
        ("event-type", b"ride.completed"),
        ("firmware", b"2.4.1"),
        # Sixteen hex digits, as a tracing system would put on every message of one request.
        ("trace-id", rng.randbytes(8).hex().encode()),
    ]
    # The record's timestamp is the time the ride ended. The partition is left to the producer.
    producer.produce(topic, key=bike, value=value, timestamp=ended_at, headers=headers,
                     on_delivery=on_delivery(f"ride {ride} (ended {minutes_ago} min ago)"))

# flush() waits until every record is sent; the callbacks run inside it.
producer.flush()
print(f"{written} rides written to {topic}, {failed} failed")
