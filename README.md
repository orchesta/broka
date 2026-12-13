<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="assets/broka-dark.png">
    <img src="assets/broka-light.png" alt="BROKA" width="320">
  </picture>
</p>

<p align="center">
  A self-hosted operations console for Kafka, Redis, RabbitMQ, Apache Artemis and Memcached.
</p>

<p align="center">
  <a href="https://broka.dev">Website</a> ·
  <a href="https://broka.dev/docs">Documentation</a> ·
  <a href="https://broka.dev/guides">Guides</a> ·
  <a href="https://broka.dev/learn">Learn</a> ·
  <a href="https://broka.dev/download">Download</a>
</p>

---

This repository holds the installation recipe for the Community edition, the runnable environments
behind the BROKA guides, and the code behind the Learn tutorials.

## Install

```bash
cd install
cp .env.example .env    # fill in the four secrets
docker compose up -d
```

Open http://localhost:3000 and complete the first-run setup. See [`install/`](install/) for details.

## Labs

Each lab starts the brokers a guide uses, seeds them, and reproduces the situation the guide walks through.

| Lab | Guide | Edition |
|---|---|---|
| [`consumer-lag`](labs/consumer-lag/) | [Investigating consumer lag without guesswork](https://broka.dev/guides/consumer-lag-without-guesswork) | Community |
| [`redis-pending`](labs/redis-pending/) | [Redis Streams in production: the pending entries list](https://broka.dev/guides/redis-pending-entries) | Community |
| [`rabbitmq-routing`](labs/rabbitmq-routing/) | [Reading a routing problem from the bindings out](https://broka.dev/guides/routing-from-the-bindings-out) | Community |
| [`queue-backlogs`](labs/queue-backlogs/) | [Queue backlogs: drain, divert, or let it run](https://broka.dev/guides/queue-backlogs) | Community |
| [`permission-model`](labs/permission-model/) | [Operating every broker with one permission model](https://broka.dev/guides/one-permission-model) | Community |
| [`hardening`](labs/hardening/) | [Hardening a self-hosted operations console](https://broka.dev/guides/hardening-a-self-hosted-console) | Community |
| [`audit-trail`](labs/audit-trail/) | [What a tamper-evident audit trail actually buys you](https://broka.dev/guides/tamper-evident-audit-trail) | Community |
| [`schema-registry`](labs/schema-registry/) | [Schema Registry without guesswork](https://broka.dev/guides/schema-registry-without-guesswork) | Community |
| [`rabbitmq-policies`](labs/rabbitmq-policies/) | [Policies in RabbitMQ: only one applies](https://broka.dev/guides/rabbitmq-policies-only-one-applies) | Community |
| [`artemis-addresses`](labs/artemis-addresses/) | [Where an Artemis message went: reading from the address down](https://broka.dev/guides/artemis-from-the-address-down) | Community |
| [`memcached-evictions`](labs/memcached-evictions/) | [Memcached evicts before it looks full](https://broka.dev/guides/memcached-evicts-before-it-looks-full) | Community |
| [`inherited-kafka`](labs/inherited-kafka/) | [Reading a Kafka cluster you did not build](https://broka.dev/guides/reading-a-kafka-cluster-you-did-not-build) | Community |

Requirements: Docker with Compose v2.

## Learn

The lessons on [broka.dev/learn](https://broka.dev/learn) explain how the platforms themselves work. Each tutorial's
code lives here under `learn/<platform>/`, numbered in lesson order, and runs on its own; BROKA is optional.

| Code | Lesson | Edition |
|---|---|---|
| [`kafka/01-single-node-kraft`](learn/kafka/01-single-node-kraft/) | [A single-node Kafka cluster with KRaft](https://broka.dev/learn/kafka/single-node-kraft-cluster) | Community |
| [`kafka/02-topics-and-partitions`](learn/kafka/02-topics-and-partitions/) | [Topics, partitions and the log underneath](https://broka.dev/learn/kafka/topics-partitions-and-the-log) | Community |
| [`kafka/03-producers`](learn/kafka/03-producers/) | [Producing: keys, partitions and ordering](https://broka.dev/learn/kafka/producing-keys-partitions-and-ordering) | Community |
| [`kafka/04-consumers`](learn/kafka/04-consumers/) | [Consuming: offsets, groups and where to start](https://broka.dev/learn/kafka/consuming-offsets-and-where-to-start) | Community |
| [`kafka/05-consumer-groups`](learn/kafka/05-consumer-groups/) | [Consumer groups and partition assignment](https://broka.dev/learn/kafka/consumer-groups-and-partition-assignment) | Community |
| [`kafka/06-consumer-lag`](learn/kafka/06-consumer-lag/) | [Consumer lag and resetting offsets safely](https://broka.dev/learn/kafka/consumer-lag-and-resetting-offsets) | Community |
| [`kafka/07-records`](learn/kafka/07-records/) | [What a record carries: headers, timestamps and compression](https://broka.dev/learn/kafka/records-headers-timestamps-and-compression) | Community |

## License

The files in this repository are licensed under the [Apache License 2.0](LICENSE).
BROKA itself is distributed under its own terms; see [broka.dev](https://broka.dev).
