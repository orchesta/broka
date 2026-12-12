package learn;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Properties;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

public class RideProducer {
    public static void main(String[] args) {
        // The topic, how many rides to write, and a compression type: none (the default), gzip, snappy,
        // lz4 or zstd.
        String topic = args[0];
        int rides = Integer.parseInt(args[1]);
        String compression = args.length > 2 ? args[2] : "none";

        var props = new Properties();
        props.put("bootstrap.servers", "localhost:19236");
        props.put("key.serializer", StringSerializer.class.getName());
        props.put("value.serializer", StringSerializer.class.getName());
        // The producer compresses each batch of records before it sends it.
        props.put("compression.type", compression);

        // The same seed on every run, so every run writes the same rides.
        var random = new Random(7);
        long now = System.currentTimeMillis();
        var written = new AtomicInteger();
        var failed = new AtomicInteger();

        try (var producer = new KafkaProducer<String, String>(props)) {
            for (int ride = 1; ride <= rides; ride++) {
                String bike = "bike-" + (1000 + random.nextInt(1000));
                String value = String.format(
                        "{\"bike\":\"%s\",\"from\":\"station-%02d\",\"to\":\"station-%02d\",\"minutes\":%d}",
                        bike, 1 + random.nextInt(12), 1 + random.nextInt(12), 4 + random.nextInt(55));
                // The lock sends the rides it kept while it had no signal. The first ended as many minutes
                // ago as there are rides, the last one a minute ago.
                int minutesAgo = rides - ride + 1;
                long endedAt = now - minutesAgo * 60_000L;
                // The record's timestamp is the time the ride ended. The partition is left to the producer.
                var record = new ProducerRecord<>(topic, null, endedAt, bike, value);
                record.headers()
                        .add("event-type", "ride.completed".getBytes(StandardCharsets.UTF_8))
                        .add("firmware", "2.4.1".getBytes(StandardCharsets.UTF_8))
                        .add("trace-id", traceId(random).getBytes(StandardCharsets.UTF_8));
                String label = "ride " + ride + " (ended " + minutesAgo + " min ago)";
                producer.send(record, (meta, error) -> {
                    if (error != null) {
                        failed.incrementAndGet();
                        System.out.println(label + " failed: " + error.getMessage());
                    } else {
                        written.incrementAndGet();
                    }
                });
            }
        } // close() waits until every record is sent and its callback has run.
        System.out.println(written + " rides written to " + topic + ", " + failed + " failed");
    }

    // Sixteen hex digits, as a tracing system would put on every message of one request.
    private static String traceId(Random random) {
        var bytes = new byte[8];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
