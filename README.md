# COMP301 – gRPC Product Service

**Course:** COMP301 – Software Architectures and Tools (Fall 2026)
**Assignment:** Building a gRPC-Based Product Service (Laboratory)
**Student:** Yiğit Yakup Oruç – Student No: `<20222905044>`

A standalone Product Service built with gRPC Java and Protocol Buffers. The server keeps an
in-memory catalogue of nine products (Electronics, Books, Home, Accessories; six available,
three unavailable). The client demonstrates unary RPCs, `NOT_FOUND` handling, a two-second
deadline, server streaming, Protobuf serialization and schema evolution.

## Prerequisites

- JDK 21
- Maven 3.9.x (or a compatible Maven 3.x)
- Internet access on the first build (Maven downloads gRPC, Protobuf and `protoc`)

Pinned versions (see `pom.xml`): gRPC Java `1.86.0`, Protobuf `3.25.9`,
`protobuf-maven-plugin` `0.6.1`, `os-maven-plugin` `1.7.1`.

## Project structure

```
src/main/proto/product.proto                                  Protobuf contract
src/main/java/com/example/product/repository/ProductRepository.java   In-memory data
src/main/java/com/example/product/server/ProductServiceImpl.java      RPC implementation
src/main/java/com/example/product/server/ProductServer.java           Server on port 9090
src/main/java/com/example/product/client/ProductClient.java           Client / test runner
```

Generated code is written to `target/generated-sources/` by Maven and is not committed.

## Protobuf contract

| Message | Fields |
|---|---|
| `Product` | `int32 product_id = 1`, `string name = 2`, `string description = 3`, `double price = 4`, `bool available = 5`, `string category = 6`, `float rating = 7` |
| `ProductRequest` | `int32 product_id = 1` |
| `ProductListRequest` | *(empty)* |
| `ProductListResponse` | `repeated Product products = 1` |

| RPC | Type | Signature |
|---|---|---|
| `GetProduct` | Unary | `ProductRequest → Product` |
| `GetAvailableProducts` | Unary | `ProductListRequest → ProductListResponse` |
| `StreamProducts` | Server streaming | `ProductListRequest → stream Product` |

## Build

```bash
mvn clean compile
```

## Run

**Host / port:** `localhost:9090`. Open two terminals in the project root.

**Terminal 1 – server**

```bash
mvn exec:java -Dexec.mainClass="com.example.product.server.ProductServer"
```

**Terminal 2 – client**

```bash
mvn exec:java -Dexec.mainClass="com.example.product.client.ProductClient"
```

The client runs every task in order: GetProduct (IDs 101, 104, 108), GetAvailableProducts,
NOT_FOUND test (ID 999), deadline test, StreamProducts and the serialization demo, then closes
the channel.

### Deadline test (DEADLINE_EXCEEDED)

The client always calls `GetAvailableProducts` with `withDeadlineAfter(2, TimeUnit.SECONDS)`.
In normal mode the call finishes well within the deadline. To force expiration, start the
server with an artificial 3-second delay (disabled by default):

```bash
mvn exec:java -Dexec.mainClass="com.example.product.server.ProductServer" -Dproduct.simulateDelayMs=3000
```

Then run the client as usual. The deadline step prints:

```
Handled DEADLINE_EXCEEDED after ~2000 ms: the server did not respond within 2 seconds.
```

Restart the server without the property for the normal demonstration.

### Server streaming

`StreamProducts` sends each available product with a separate `onNext()` call. The server waits
500 ms between messages so one-by-one arrival is visible; the client prints a timestamp for each
product as it arrives (blocking stub + `Iterator`). The interval can be changed with
`-Dproduct.streamIntervalMs=<ms>` on the server (0 disables it).

## Serialization (Task 5.1)

`ProductRequest` with `productId = 150`, serialized with `toByteArray()`:

```
Serialized bytes (hex): 08 96 01
Decoded productId: 150
OK: round-trip successful
```

- `08` → tag: field number 1, wire type 0 (varint) — `(1 << 3) | 0`
- `96 01` → 150 as a varint: low 7 bits `0x16` with the continuation bit set (`0x96`),
  then `0x01` (1 × 128). 22 + 128 = 150.

## Schema evolution (Task 5.2)

`float rating = 7` was added to `Product` using the next unused field number. Existing field
numbers 1–6 were not changed or reused. All sample products have a rating, and the client
prints it with every product. Because field numbers are stable, older clients that do not know
field 7 simply ignore it, and newer clients reading old data get the default `0.0`.

## Incomplete features

None — all tasks in the laboratory handout are implemented.
