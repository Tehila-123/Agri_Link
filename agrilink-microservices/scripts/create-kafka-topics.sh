#!/bin/bash
# Run this once after Kafka starts to create all required topics.
# Requires kafka-topics.sh on your PATH (comes with Kafka installation).

BOOTSTRAP=localhost:9092

topics=(
  "order.placed"
  "order.status.changed"
  "offer.created"
  "offer.accepted"
  "offer.rejected"
  "message.sent"
  "product.created"
  "product.updated"
)

for topic in "${topics[@]}"; do
  echo "Creating topic: $topic"
  kafka-topics.sh \
    --create \
    --if-not-exists \
    --bootstrap-server $BOOTSTRAP \
    --partitions 3 \
    --replication-factor 1 \
    --topic "$topic"
done

echo "All topics created."
kafka-topics.sh --list --bootstrap-server $BOOTSTRAP
