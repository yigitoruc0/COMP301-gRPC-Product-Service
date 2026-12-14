package com.example.product.server;

import com.example.product.repository.ProductRepository;
import io.grpc.Server;
import io.grpc.ServerBuilder;

import java.util.concurrent.TimeUnit;

/** Starts the gRPC ProductService on localhost:9090. */
public class ProductServer {

    public static final int PORT = 9090;

    private Server server;

    private void start() throws Exception {
        ProductRepository repository = new ProductRepository();
        ProductServiceImpl service = new ProductServiceImpl(repository);

        server = ServerBuilder.forPort(PORT)
                .addService(service)
                .build()
                .start();

        System.out.println("[server] ProductService started on localhost:" + PORT);
        long delay = Long.getLong("product.simulateDelayMs", 0L);
        if (delay > 0) {
            System.out.println("[server] WARNING: artificial delay of " + delay
                    + " ms enabled for GetAvailableProducts (deadline test mode)");
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("[server] Shutting down...");
            try {
                ProductServer.this.stop();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            System.out.println("[server] Stopped.");
        }));
    }

    private void stop() throws InterruptedException {
        if (server != null) {
            server.shutdown().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private void blockUntilShutdown() throws InterruptedException {
        if (server != null) {
            server.awaitTermination();
        }
    }

    public static void main(String[] args) throws Exception {
        ProductServer productServer = new ProductServer();
        productServer.start();
        productServer.blockUntilShutdown();
    }
}
