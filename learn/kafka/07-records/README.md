# Lab: headers, timestamps and compression

A single-node Kafka 4.3 cluster in KRaft mode, a producer that writes bike rides with a timestamp and
headers of their own, and a reader that prints every part of each record except the value, both
written in Java and in Python. You create the topics yourself. The lesson uses the lab to show what a
record carries besides its key and value, how a topic treats the timestamps of its records,
`CreateTime` or `LogAppendTime`, how the log on disk holds records in batches, and how compression on
the producer or on the topic changes the size of those batches.

**Edition:** Community

## Requirements

- Docker with Compose v2.20 or later
- A bash-style shell; on Windows, run the commands in WSL
- JDK 21 with Maven 3.9 or later, or Python 3.12 to 3.14 with `pip`
- On Ubuntu 24.04, also under WSL: the `maven` package is 3.8, which fails on this project with "Source
  option 5 is no longer supported", so install Maven 3.9 from maven.apache.org; for Python, install the
  `python3-venv` package first
- If `python3 --version` prints 3.15: the lab's Kafka client, `confluent-kafka` 2.16.1, has no prebuilt
  package for Python 3.15, so `pip` tries to build the package from source and usually fails; install
  Python 3.14 as well, for example with `brew install python@3.14` on a Mac, and in step 4 create the
  virtual environment with `python3.14 -m venv --clear .venv` instead of `python3 -m venv .venv`
  (`--clear` empties a `.venv` an earlier attempt left behind)
- Host ports 19236 and 19136 free, or change them in `.env`
- BROKA, if you want to read the cluster from its pages, for example from [`install/`](../../../install/)

The lab runs next to the earlier labs of the series without conflict: different project name,
different ports, different volume.

## Run

You need two terminals: one for the commands, in the lab's folder, and one for the programs.

1. Optional: copy the settings file and change the defaults, such as the ports. You need to do this on
   Linux (see [Connect BROKA](#connect-broka)).

   ```bash
   cp .env.example .env
   ```

2. Start the broker:

   ```bash
   docker compose up -d --wait
   ```

3. Create the topic, with one partition, and list its timestamp and compression settings, all at their
   defaults:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:29092 \
     --create --topic rides.events --partitions 1 --replication-factor 1
   docker compose exec kafka /opt/kafka/bin/kafka-configs.sh --bootstrap-server localhost:29092 \
     --describe --all --entity-type topics --entity-name rides.events | grep -E 'timestamp|compression'
   ```

4. Write five rides, in the second terminal, from the lab's folder. Each carries the time its ride ended
   as its timestamp, and three headers. In Java:

   ```bash
   cd java
   mvn -q compile exec:java -Dexec.args="rides.events 5"
   ```

   or in Python:

   ```bash
   cd python
   python3 -m venv .venv
   . .venv/bin/activate
   pip install -r requirements.txt
   python ride_producer.py rides.events 5
   ```

   The first Maven run downloads the Kafka client and Maven's plugins, and `-q` keeps it silent while
   it does. The producer prints `5 rides written to rides.events, 0 failed`. On a fresh broker, the
   Python producer may print a warning first, a line that ends in `Coordinator load in progress:
   retrying`; the client retries and writes the rides.

5. Read the records back with the lab's reader. In Java, it is the project's second program:

   ```bash
   mvn -q compile exec:java -Dexec.mainClass=learn.RecordReader -Dexec.args=rides.events
   ```

   or in Python:

   ```bash
   python record_reader.py rides.events
   ```

   It prints one line for each record: its offset, the type and time of its timestamp, its key and its
   headers, such as
   `offset 0  CreateTime 23:35:00  bike-1236  event-type=ride.completed  firmware=2.4.1  trace-id=09d32a595d4a987d`.

6. In the first terminal, read the first two records with the console consumer, which prints the
   headers too:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:29092 \
     --topic rides.events --from-beginning --max-messages 2 --formatter-property print.timestamp=true \
     --formatter-property print.headers=true --formatter-property print.key=true
   ```

   Then write a refund with the console producer, with two headers of its own. The line holds the
   headers, the key and the value, separated by tabs:

   ```bash
   printf 'event-type:ride.refunded,reason:double charge\tbike-1236\t{"bike":"bike-1236","refund":2.40}\n' \
     | docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:29092 \
     --topic rides.events --reader-property parse.headers=true --reader-property parse.key=true
   ```

   Run the reader again in the second terminal: the refund is at offset 5, stamped with the time you
   sent it.

7. Narrow the window in which the broker accepts timestamps to two and a half minutes into the past:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-configs.sh --bootstrap-server localhost:29092 \
     --alter --entity-type topics --entity-name rides.events --add-config message.timestamp.before.max.ms=150000
   ```

   Write five rides again, in the second terminal: all five fail. The first three ended too long ago,
   and the broker refuses their batch as a whole. The end of the log is still 6:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-get-offsets.sh --bootstrap-server localhost:29092 \
     --topic rides.events
   ```

   Then have the broker stamp its own time on the records instead:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-configs.sh --bootstrap-server localhost:29092 \
     --alter --entity-type topics --entity-name rides.events --add-config message.timestamp.type=LogAppendTime
   ```

   Write the five rides again and run the reader: they are written this time, and offsets 6 to 10
   carry `LogAppendTime`, one time for all five. The records before them keep their `CreateTime`.

8. Read the batches in the topic's log on disk, then the records in them:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-dump-log.sh \
     --files /var/lib/kafka/data/rides.events-0/00000000000000000000.log
   docker compose exec kafka sh -c '/opt/kafka/bin/kafka-dump-log.sh \
     --files /var/lib/kafka/data/rides.events-0/00000000000000000000.log --print-data-log | head -10'
   ```

   Each line that starts with `baseOffset` is a batch: the five rides, the refund and the five rides
   with `LogAppendTime`. The lines that start with `|` are the records of the batch above them.

9. Compare compression on the producer. Create two more topics:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:29092 \
     --create --topic rides.none --partitions 1 --replication-factor 1
   docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:29092 \
     --create --topic rides.zstd --partitions 1 --replication-factor 1
   ```

   Write 2,000 rides to each, in the second terminal, uncompressed and with zstd. In Java:

   ```bash
   mvn -q compile exec:java -Dexec.args="rides.none 2000 none"
   mvn -q compile exec:java -Dexec.args="rides.zstd 2000 zstd"
   ```

   or in Python:

   ```bash
   python ride_producer.py rides.none 2000 none
   python ride_producer.py rides.zstd 2000 zstd
   ```

   Then compare the sizes of the logs in bytes, and their first batches:

   ```bash
   docker compose exec kafka sh -c 'du -b /var/lib/kafka/data/rides.*-0/*.log'
   docker compose exec kafka sh -c '/opt/kafka/bin/kafka-dump-log.sh \
     --files /var/lib/kafka/data/rides.zstd-0/00000000000000000000.log | head -4'
   docker compose exec kafka sh -c '/opt/kafka/bin/kafka-dump-log.sh \
     --files /var/lib/kafka/data/rides.none-0/00000000000000000000.log | head -4'
   ```

   With zstd, the rides take about a fifth of the space, and the batches say `compresscodec: zstd`.

10. Compare compression on the topic. Create a topic with zstd set on it:

    ```bash
    docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:29092 \
      --create --topic rides.archive --partitions 1 --replication-factor 1 --config compression.type=zstd
    ```

    Write the 2,000 rides to it uncompressed, without a third argument. In Java:

    ```bash
    mvn -q compile exec:java -Dexec.args="rides.archive 2000"
    ```

    or in Python:

    ```bash
    python ride_producer.py rides.archive 2000
    ```

    Then read its first batches:

    ```bash
    docker compose exec kafka sh -c '/opt/kafka/bin/kafka-dump-log.sh \
      --files /var/lib/kafka/data/rides.archive-0/00000000000000000000.log | head -4'
    ```

    The broker compressed each batch before writing it: `compresscodec: zstd`.

## Two ports for clients

The broker listens for clients on two ports, and each one gives clients a different address to come
back to:

| Port | For | Address the broker gives back |
|---|---|---|
| 19236 | programs you run on this machine, such as the lab's producer and reader | `localhost:19236` |
| 19136 | clients in other containers, such as BROKA | `host.docker.internal:19136` |

The producer and the reader connect to `localhost:19236`. If you change `KAFKA_HOST_PORT`, change that
address in the code too. Keep programs on your machine on 19236: port 19136 gives clients back
`host.docker.internal`, a name made for containers, which your machine may not resolve.

## Connect BROKA

Add a Kafka cluster in BROKA, from the cluster selector in the header (**New Kafka cluster**):

| Field | Value |
|---|---|
| Name | `lab-records` |
| Bootstrap servers | `host.docker.internal:19136` on Docker Desktop, `<host-ip>:19136` on Linux |
| Authentication method | None |

Press **Test connection** before **Create connection**: it reports *OK* and how long the broker took to
answer. The new connection appears in the cluster list, and the Kafka pages read it from now on.

The broker gives clients on this port the address in `KAFKA_ADVERTISED_HOST`, and BROKA's containers
must be able to reach it. The default, `host.docker.internal`, works on Docker Desktop. On Linux, set
`KAFKA_ADVERTISED_HOST` in `.env` to the host's IP address before you start the lab, and use that IP in
the connection.

## What to look at

1. **Records.** Kafka ▸ **Topics** ▸ `rides.events` ▸ **Messages**: pick **From the beginning** and press
   **Run**. Each row carries its timestamp, partition, offset, key and value.
2. **Headers and timestamp type.** Open a row: besides the full value, it shows the record's headers and
   its timestamp type, `CreateTime` up to offset 5 and `LogAppendTime` from offset 6.
3. **Search.** The search box looks in the key, the value and the headers at once. Search for
   `ride.refunded` and run the read again: only the refund has it, in a header.
4. **Overrides.** The topic's **Config** tab opens showing only the properties that have been
   overridden: on `rides.events`, the two timestamp settings of step 7; on `rides.archive`, its
   `compression.type`. **Reset to default** removes an override from the broker, as
   `kafka-configs.sh --delete-config` does.

## Clean up

```bash
docker compose down -v
```

The programs leave `java/target` or `python/.venv` behind; delete it too if you want the folder as you
cloned it.

## Lesson

[What a record carries: headers, timestamps and compression](https://broka.dev/learn/kafka/records-headers-timestamps-and-compression)
