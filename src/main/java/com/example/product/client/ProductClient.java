package com.example.product.client;

import com.example.product.Product;
import com.example.product.ProductListRequest;
import com.example.product.ProductListResponse;
import com.example.product.ProductRequest;
import com.example.product.ProductServiceGrpc;
import com.google.protobuf.InvalidProtocolBufferException;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;

/**
 * Client for ProductService. Runs every lab task in order:
 *   4.1 unary calls, 4.2 NOT_FOUND, 4.3 deadline, 4.4 server streaming,
 *   5.1 serialization (5.2 rating is shown in every product printout).
 */
public class ProductClient {

    public static final String HOST = "localhost";
    public static final int PORT = 9090;

    private static final int[] EXISTING_IDS = {101, 104, 108};
    private static final int UNKNOWN_ID = 999;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private final ProductServiceGrpc.ProductServiceBlockingStub blockingStub;

    public ProductClient(ManagedChannel channel) {
        this.blockingStub = ProductServiceGrpc.newBlockingStub(channel);
    }

    public static void main(String[] args) throws Exception {
        ManagedChannel channel = ManagedChannelBuilder.forAddress(HOST, PORT)
                .usePlaintext()
                .build();
        try {
            ProductClient client = new ProductClient(channel);
            client.getProducts();
            client.getAvailableProducts();
            client.getUnknownProduct();
            client.getAvailableProductsWithDeadline();
            client.streamProducts();
            serializationDemo();
        } finally {
            channel.shutdown();
            if (!channel.awaitTermination(5, TimeUnit.SECONDS)) {
                channel.shutdownNow();
            }
            System.out.println("\nChannel closed.");
        }
    }

    // ---- Task 4.1: unary calls -------------------------------------------------

    private void getProducts() {
        header("Task 4.1a - GetProduct (unary)");
        for (int id : EXISTING_IDS) {
            ProductRequest request = ProductRequest.newBuilder().setProductId(id).build();
            try {
                Product product = blockingStub.getProduct(request);
                printProduct(product);
            } catch (StatusRuntimeException e) {
                System.out.println("GetProduct(" + id + ") failed: " + e.getStatus());
            }
        }
    }

    private void getAvailableProducts() {
        header("Task 4.1b - GetAvailableProducts (unary)");
        try {
            ProductListResponse response =
                    blockingStub.getAvailableProducts(ProductListRequest.getDefaultInstance());
            System.out.println(response.getProductsCount() + " available products:");
            response.getProductsList().forEach(ProductClient::printProduct);
        } catch (StatusRuntimeException e) {
            System.out.println("GetAvailableProducts failed: " + e.getStatus());
        }
    }

    // ---- Task 4.2: NOT_FOUND ---------------------------------------------------

    private void getUnknownProduct() {
        header("Task 4.2 - Error handling (unknown ID " + UNKNOWN_ID + ")");
        ProductRequest request = ProductRequest.newBuilder().setProductId(UNKNOWN_ID).build();
        try {
            Product product = blockingStub.getProduct(request);
            System.out.println("Unexpected: product returned -> " + product.getName());
        } catch (StatusRuntimeException e) {
            Status.Code code = e.getStatus().getCode();
            if (code == Status.Code.NOT_FOUND) {
                System.out.println("OK: received NOT_FOUND -> " + e.getStatus().getDescription());
            } else {
                System.out.println("Unexpected status: " + e.getStatus());
            }
        }
    }

    // ---- Task 4.3: deadline ----------------------------------------------------

    private void getAvailableProductsWithDeadline() {
        header("Task 4.3 - GetAvailableProducts with a 2-second deadline");
        long start = System.nanoTime();
        try {
            ProductListResponse response = blockingStub
                    .withDeadlineAfter(2, TimeUnit.SECONDS)
                    .getAvailableProducts(ProductListRequest.getDefaultInstance());
            System.out.printf("Completed within deadline in %d ms (%d products).%n",
                    elapsedMs(start), response.getProductsCount());
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.DEADLINE_EXCEEDED) {
                System.out.printf("Handled DEADLINE_EXCEEDED after %d ms: the server did not "
                        + "respond within 2 seconds.%n", elapsedMs(start));
            } else {
                System.out.println("Call failed: " + e.getStatus());
            }
        }
    }

    // ---- Task 4.4: server streaming -------------------------------------------

    private void streamProducts() {
        header("Task 4.4 - StreamProducts (server streaming)");
        int count = 0;
        try {
            Iterator<Product> stream =
                    blockingStub.streamProducts(ProductListRequest.getDefaultInstance());
            // Each hasNext()/next() blocks only until the NEXT message arrives,
            // so products are printed one by one as they are received.
            while (stream.hasNext()) {
                Product product = stream.next();
                count++;
                System.out.print("[" + LocalTime.now().format(TIME) + "] received #" + count + "  ");
                printProduct(product);
            }
            System.out.println("Stream completed: " + count + " products received.");
        } catch (StatusRuntimeException e) {
            System.out.println("Stream failed after " + count + " products: " + e.getStatus());
        }
    }

    // ---- Task 5.1: serialization ----------------------------------------------

    private static void serializationDemo() throws InvalidProtocolBufferException {
        header("Task 5.1 - Protobuf serialization");
        ProductRequest request = ProductRequest.newBuilder()
                .setProductId(150)
                .build();
        byte[] data = request.toByteArray();

        System.out.print("Serialized bytes (hex): ");
        for (byte value : data) {
            System.out.printf("%02X ", value & 0xFF);
        }
        System.out.println();

        ProductRequest decoded = ProductRequest.parseFrom(data);
        System.out.println("Decoded productId: " + decoded.getProductId());
        System.out.println(decoded.getProductId() == 150
                ? "OK: round-trip successful"
                : "ERROR: decoded value does not match");
    }

    // ---- helpers ----------------------------------------------------------------

    private static void printProduct(Product p) {
        System.out.printf("ID=%d | %-40s | %-11s | %9.2f TL | rating=%.1f | %s%n   %s%n",
                p.getProductId(), p.getName(), p.getCategory(), p.getPrice(),
                p.getRating(), p.getAvailable() ? "available" : "unavailable",
                p.getDescription());
    }

    private static void header(String title) {
        System.out.println("\n=== " + title + " ===");
    }

    private static long elapsedMs(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }
}
