#!/bin/bash

echo "Waiting for Kafka..."

cub kafka-ready -b kafka:9092 1 40

echo "Creating topics..."

TOPICS=(
  "order-events"
  "payment-events"
  "restaurant-events"
  "delivery-events"
  "notification-events"
)

for topic in "${TOPICS[@]}"
do
  kafka-topics \
    --bootstrap-server kafka:9092 \
    --create \
    --if-not-exists \
    --topic "$topic" \
    --replication-factor 1 \
    --partitions 6
done

echo "Topics created!"
