import sys
from datetime import datetime

from confluent_kafka import OFFSET_BEGINNING, TIMESTAMP_LOG_APPEND_TIME, Consumer, TopicPartition

topic = sys.argv[1]

consumer = Consumer({
    "bootstrap.servers": "localhost:19236",
    # This client wants a group id, but the program joins no group and commits nothing.
    "group.id": "record-reader",
    "enable.auto.commit": False,
})

# No group: the program takes every partition of the topic and reads each from its start.
metadata = consumer.list_topics(topic, timeout=10)
partitions = [TopicPartition(topic, p, OFFSET_BEGINNING) for p in metadata.topics[topic].partitions]
consumer.assign(partitions)

# It reads each partition up to the end it has now, then stops.
ends = {}
for tp in partitions:
    start, end = consumer.get_watermark_offsets(tp, timeout=10)
    if end > start:
        ends[tp.partition] = end

while ends:
    msg = consumer.poll(1.0)
    if msg is None:
        continue
    if msg.error():
        print(f"error: {msg.error()}")
        continue
    kind, millis = msg.timestamp()
    name = "LogAppendTime" if kind == TIMESTAMP_LOG_APPEND_TIME else "CreateTime"
    line = f"offset {msg.offset()}  {name} {datetime.fromtimestamp(millis / 1000):%H:%M:%S}  {msg.key().decode()}"
    # Header values are bytes; these are text.
    for key, value in msg.headers() or []:
        line += f"  {key}={value.decode()}"
    print(line)

    if msg.offset() + 1 >= ends.get(msg.partition(), 0):
        ends.pop(msg.partition(), None)

consumer.close()
