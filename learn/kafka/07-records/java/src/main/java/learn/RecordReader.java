package learn;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Properties;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;

public class RecordReader {
    public static void main(String[] args) {
        String topic = args[0];

        var props = new Properties();
        props.put("bootstrap.servers", "localhost:19236");
        props.put("key.deserializer", StringDeserializer.class.getName());
        props.put("value.deserializer", StringDeserializer.class.getName());

        var clock = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

        try (var consumer = new KafkaConsumer<String, String>(props)) {
            // No group: the program takes every partition of the topic and reads each from its start.
            var partitions = consumer.partitionsFor(topic).stream()
                    .map(info -> new TopicPartition(topic, info.partition()))
                    .toList();
            consumer.assign(partitions);
            consumer.seekToBeginning(partitions);

            // It reads each partition up to the end it has now, then stops.
            var starts = consumer.beginningOffsets(partitions);
            var ends = consumer.endOffsets(partitions);
            var unread = new HashSet<TopicPartition>();
            for (var partition : partitions) {
                if (ends.get(partition) > starts.get(partition)) {
                    unread.add(partition);
                }
            }

            while (!unread.isEmpty()) {
                for (var record : consumer.poll(Duration.ofSeconds(1))) {
                    var line = new StringBuilder("offset " + record.offset() + "  " + record.timestampType()
                            + " " + clock.format(Instant.ofEpochMilli(record.timestamp())) + "  " + record.key());
                    // Header values are bytes; these are text.
                    for (var header : record.headers()) {
                        line.append("  ").append(header.key()).append('=')
                                .append(new String(header.value(), StandardCharsets.UTF_8));
                    }
                    System.out.println(line);

                    var partition = new TopicPartition(record.topic(), record.partition());
                    if (record.offset() + 1 >= ends.get(partition)) {
                        unread.remove(partition);
                    }
                }
            }
        }
    }
}
