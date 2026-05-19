# KAFKA-CONCEPTS.md - Deep Dive into Kafka Architecture

## Table of Contents
1. [Kafka Internal Architecture](#kafka-internal-architecture)
2. [Producer Flow](#producer-flow-deep-dive)
3. [Consumer Flow](#consumer-flow-deep-dive)
4. [Partition Assignment Strategies](#partition-assignment-strategies)
5. [Replication and Durability](#replication-and-durability)
6. [Offset Management](#offset-management)
7. [Exactly-Once Semantics](#exactly-once-semantics)

---

## Kafka Internal Architecture

### Kafka Cluster Components

```
                    KAFKA CLUSTER
    ┌────────────────────────────────────────────┐
    │                                            │
    │  ┌──────────┐  ┌──────────┐  ┌─────────┐ │
    │  │ Broker 0 │  │ Broker 1 │  │Broker 2 │ │
    │  └────┬─────┘  └────┬─────┘  └────┬────┘ │
    │       │             │             │      │
    │       └─────────────┴─────────────┘      │
    │              All coordinated by           │
    │              Zookeeper/KRaft              │
    └────────────────────────────────────────────┘
          ↓
    ┌─────────────────────────────────────┐
    │  Topic: order-topic (RF=3)          │
    │  ├─ Partition 0                     │
    │  │  ├─ Leader: Broker 0             │
    │  │  ├─ Replicas: [0, 1, 2]         │
    │  │  └─ ISR: [0, 1, 2]              │
    │  ├─ Partition 1                     │
    │  │  ├─ Leader: Broker 1             │
    │  │  ├─ Replicas: [1, 2, 0]         │
    │  │  └─ ISR: [1, 2, 0]              │
    │  └─ Partition 2                     │
    │     ├─ Leader: Broker 2             │
    │     ├─ Replicas: [2, 0, 1]         │
    │     └─ ISR: [2, 0, 1]              │
    └─────────────────────────────────────┘
```

### Key Terms

**Leader**
- One broker per partition is responsible for reads/writes
- Handles all producer and consumer requests
- Maintains in-sync replicas (ISR)

**Followers (Replicas)**
- Non-leader replicas
- Continuously pull data from leader
- Act as backup for failover

**In-Sync Replicas (ISR)**
- Replicas that are up-to-date with leader
- If follower lag > replica.lag.time.max.ms, removed from ISR
- Recovery: When follower catches up, added back to ISR

---

## Producer Flow (Deep Dive)

### Step 1: Producer Creation

```java
KafkaProducer<String, OrderCreatedEvent> producer = new KafkaProducer<>(configMap);
```

### Step 2: Message Batching

```
Producer Buffer
├─ Batch 1 (Partition 0): [Msg1, Msg2, Msg3]  ← linger-ms or batch-size reached
├─ Batch 2 (Partition 1): [Msg4, Msg5]        ← Send when ready
└─ Batch 3 (Partition 2): [Msg6]
```

### Step 3: Partition Selection

```java
// Key-based routing
String key = order.getOrderReference();  // "ORD-123"
Partition = Hash(key) % NumPartitions
// If key="ORD-123" → Partition = hash(ORD-123) % 3 = 1
// Always route to same partition
```

### Step 4: Serialization

```
OrderCreatedEvent Object
        ↓
JsonSerilaizer
        ↓
ByteArray (JSON)
        ↓
["{\"orderId\":1,\"customerId\":42,...}"]
```

### Step 5: Message Transmission

```
Producer                  Broker (Leader)
    │                          │
    ├─ Send Request ───────→   │
    │ (Batch with messages)     │
    │                      Append to log
    │                      Flush to disk
    │                           │
    │  ← ACK Response ───────   │
    │                           │
Confirm Send             Log Position: offset 123
```

### Step 6: Acknowledgment Modes

```yaml
acks: 0  # Fire and forget
     │   (No ACK, even if failed)
     └── Fastest, least reliable
     
acks: 1  # Leader ACK
     │   (ACK when leader writes)
     └── Default, moderate reliability
     
acks: all # All ISR ACK
     │   (ACK when all ISR replicas write)
     └── Slowest, most reliable
```

### Complete Producer Flow Example

```
Order Service Publishes Event
        ↓
KafkaTemplate.send(message)
        ↓
Serialize to JSON
        ↓
Route to Partition (based on key)
        ↓
Add to Producer Buffer
        ↓
Wait for:
  - batch-size reached OR
  - linger-ms elapsed
        ↓
Send to Broker Leader
        ↓
Broker appends to log
        ↓
Replicate to followers
        ↓
Send ACK back
        ↓
Producer confirms
```

---

## Consumer Flow (Deep Dive)

### Step 1: Consumer Group Creation

```java
@KafkaListener(
    topics = "order-topic",
    groupId = "notification-service-group"
)
public void consume(OrderCreatedEvent event) { }
```

creates:

```
Consumer Group: notification-service-group
├─ Member 1 (Notification Service Instance 1)
├─ Member 2 (Notification Service Instance 2)
└─ Member 3 (Notification Service Instance 3)
```

### Step 2: Partition Assignment

```
Topic: order-topic (3 partitions)
Consumer Group: notification-service-group (3 members)

┌─────────────────────────────────────────┐
│   ASSIGNMENT STRATEGY                   │
│   (Default: RangeAssignor)              │
└─────────────────────────────────────────┘

Partition 0 → Member 1
Partition 1 → Member 2
Partition 2 → Member 3

Each member processes one partition
Sequential processing within partition
Parallel processing across partitions
```

### Step 3: Offset Management

```
First Run (No previous offset):
  ├─ auto.offset.reset = earliest
  └─ Start from Partition beginning

Subsequent Runs:
  ├─ Read last committed offset
  ├─ Start from offset + 1
  └─ Continue from last position

Committed Offset Storage:
  └─ __consumer_offsets topic
     (Special internal topic)
```

### Step 4: Fetch & Poll

```
Consumer Poll Cycle (Duration: max.poll.interval.ms)

Poll Interval: 30 seconds (default)

Consumer ─ Poll Request →  Broker
         (What's new starting from offset 42?)
                │
          Broker Response:
          {
            "messages": [
              {"offset": 42, "value": "OrderEvent1"},
              {"offset": 43, "value": "OrderEvent2"},
              {"offset": 44, "value": "OrderEvent3"}
            ]
          }
                │
Consumer ←─────┘

Max Batch: max.poll.records (500 default)
```

### Step 5: Processing & Offset Commit

```java
@KafkaListener(...)
public void consume(OrderCreatedEvent event, Acknowledgment ack) {
    
    // Step 1: Processing
    try {
        notificationService.sendNotification(event);
        // Takes 500ms
        
        // Step 2: Acknowledgment (Manual)
        ack.acknowledge();  // Commit offset
        // Offset 42 → committed
        
    } catch (Exception e) {
        // Don't acknowledge
        // Offset stays uncommitted
        // Will be reprocessed on next poll
    }
}
```

### Step 6: Rebalancing

```
Rebalance Trigger:
├─ New consumer added to group
├─ Consumer removed/failed
├─ New partition added
└─ Topic subscription changed

Rebalance Process:

1. Revoke Phase
   All consumers stop processing
   Commit current offsets
   Release partition assignments
           ↓
2. Assign Phase
   Recompute partition assignments
           ↓
3. Resume Phase
   Consumers resume from committed offsets
   Resume processing
```

### Complete Consumer Flow Example

```
Notification Service Starts
        ↓
Join Consumer Group
        ↓
Broker assigns partitions
        ↓
Set Fetch Position
        ↓
Poll Loop (every 300ms)
        ├─ Request messages
        ├─ Receive batch
        ├─ User callback (consume method)
        ├─ Process message
        ├─ Acknowledge
        └─ Commit offset
        ↓
Repeat until shutdown
        ↓
Graceful Shutdown
├─ Leave group
├─ Rebalance triggered
├─ Partitions revoked
└─ Final offset commit
```

---

## Partition Assignment Strategies

### 1. RangeAssignor (Default)

```
Topic: order-topic (6 partitions)
Consumers: 2 consumers

Range assignment:
├─ Member 1: [0, 1, 2]
└─ Member 2: [3, 4, 5]

Uneven distribution (3 vs 3) ✓ Good
Small number of partitions
```

### 2. RoundRobinAssignor

```
Topic: order-topic (6 partitions)
Consumers: 3 consumers

Round-robin assignment:
├─ Member 1: [0, 3]
├─ Member 2: [1, 4]
└─ Member 3: [2, 5]

Even distribution ✓ Better
Multiple topics with different partitions
```

### 3. StickyAssignor

```
Current Assignment:
├─ Member 1: [0, 2]
└─ Member 2: [1, 3]

New Member Added:
Before (if not sticky): [0, 1, 2, 3] → Reassign all!
After (sticky):
├─ Member 1: [0, 2]      ← Unchanged
├─ Member 2: [1]         ← Partial change
└─ Member 3: [3]         ← New assignment

Minimal movement ✓ Best for large clusters
```

---

## Replication and Durability

### Replication Factor & ISR

```
Configuration: Replication Factor = 3

Scenario 1: All Replicas Up
Leader (Broker 0): [data_at_42]
Replica1 (Broker 1): [data_at_42]
Replica2 (Broker 2): [data_at_42]
ISR = [0, 1, 2]          ← All in-sync
Production ready ✓


Scenario 2: Replica 1 Fails
Leader (Broker 0): [data_at_42]
Replica1 (Broker 1): [DOWN]
Replica2 (Broker 2): [data_at_42]
ISR = [0, 2]             ← One removed

Min ISR Check:
If min.insync.replicas = 3:
  Producer gets ERROR → Cannot write
If min.insync.replicas = 2:
  Producer succeeds ✓


Scenario 3: Leader Fails
Leader (Broker 0): [DOWN]
Replica1 (Broker 1): [data_at_42] → Elected NEW LEADER
Replica2 (Broker 2): [data_at_42]
ISR = [1, 2]
```

### Durability Guarantees

```
Broker Disk:
┌──────────────────────────────┐
│ Page Cache (OS Buffer)       │ ← Fast, may be lost
├──────────────────────────────┤
│ Disk (fsync)                 │ ← Durable, slower
└──────────────────────────────┘

Configuration: log.flush.interval.messages = 1000
After every 1000 messages:
fsync() calls → Writes to disk
Durable persistence ✓

In Our Config (application.yml):
log.retention.hours = 24
log.retention.bytes = 1GB (1073741824)
```

---

## Offset Management

### Offset Storage

```
OLD WAY (< Kafka 0.9):
└─ Zookeeper stores offsets
   ├─ Slower
   ├─ Extra Zookeeper load
   └─ Lost if Zookeeper down

NEW WAY (>= Kafka 0.9):
└─ __consumer_offsets topic
   ├─ Kafka built-in topic
   ├─ Replicated
   ├─ Durable
   └─ Faster
```

### Offset Commit Strategies

**Auto-Commit (default)**
```yaml
enable.auto.commit: true
auto.commit.interval.ms: 5000

Problem:
Process message
  ↓
Auto-commit offset (5 sec)
  ↓
Message processing fails
  ↓
Too late! Offset already committed
  ↓
Message lost
```

**Manual Commit**
```yaml
enable.auto.commit: false

Process message
  ↓
Success?
  ├─ YES → Commit offset
  └─ NO → Exception (will retry)
```

---

## Exactly-Once Semantics

### Delivery Guarantees

```
AT_MOST_ONCE (0 times or 1 time)
├─ No retry
├─ Message may be lost
└─ Use case: Metrics, logs

AT_LEAST_ONCE (1 time or more)
├─ With retry
├─ Message may be duplicated
└─ Use case: Order processing

EXACTLY_ONCE (exactly 1 time)
├─ Deduplication
├─ Idempotent writes
└─ Use case: Financial transactions
```

### Achieving Exactly-Once

**Option 1: Idempotent Producer**

```java
configProps.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
configProps.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);

How it works:
├─ Producer assigns each message a PID + Sequence Number
├─ Broker detects duplicate
│  (same PID, older sequence number)
├─ Broker ignores duplicate
└─ Only one write per sequencenum
```

**Option 2: Deduplication on Consumer**

```java
Map<String, Boolean> processedMessages = new ConcurrentHashMap<>();

@KafkaListener(...)
public void consume(OrderCreatedEvent event, Acknowledgment ack) {
    if (processedMessages.containsKey(event.getCorrelationId())) {
        ack.acknowledge();
        return;  // Already processed
    }
    
    processOrder(event);
    processedMessages.put(event.getCorrelationId(), true);
    ack.acknowledge();
}
```

**Option 3: Transactional Writes**

```java
@Transactional
public void processOrderTransaction(OrderCreatedEvent event) {
    // Begin transaction
    
    // Database operation
    saveOrderToDb(event);
    
    // Kafka operation (within same transaction)
    sendToKafka(enrichedEvent);
    
    // Commit both or rollback both
}
```

---

## Performance Characteristics

```
Throughput Optimization:
├─ Batch Size: 16KB (default)
│  └─ larger = more throughput, higher latency
├─ Linger Time: 10ms (default)
│  └─ longer = more throughput, higher latency
├─ Compression: snappy/lz4
│  └─ reduces network traffic 2-10x
└─ Partitions: More partitions = More parallelism
   └─ 1000s msg/sec per partition typical

Typical Numbers:
├─ Single partition: 100-500 msg/sec (latency optimized)
├─ Single producer: 1-10 million msg/sec (throughput optimized)
└─ Cluster: Petabytes of data
```


