package com.example.product.server;

import com.example.product.Product;
import com.example.product.ProductListRequest;
import com.example.product.ProductListResponse;
import com.example.product.ProductRequest;
import com.example.product.ProductServiceGrpc;
import com.example.product.repository.ProductRepository;
import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;

import java.util.List;

/**
 * gRPC implementation of ProductService.
 *
 * Two optional system properties (set on the SERVER JVM) control demo behaviour:
 *   -Dproduct.simulateDelayMs=3000   artificial delay in GetAvailableProducts,
 *                                    used to trigger DEADLINE_EXCEEDED (default 0 = off)
 *   -Dproduct.streamIntervalMs=500   pause between streamed products so that
 *                                    one-by-one arrival is visible (default 500)
 */
public class ProductServiceImpl extends ProductServiceGrpc.ProductServiceImplBase {

    private final ProductRepository repository;
    private final long simulateDelayMs;
    private final long streamIntervalMs;

    public ProductServiceImpl(ProductRepository repository) {
        this.repository = repository;
        this.simulateDelayMs = Long.getLong("product.simulateDelayMs", 0L);
        this.streamIntervalMs = Long.getLong("product.streamIntervalMs", 500L);
    }

    @Override
    public void getProduct(ProductRequest request, StreamObserver<Product> responseObserver) {
        int id = request.getProductId();
        repository.findById(id).ifPresentOrElse(
                product -> {
                    responseObserver.onNext(product);
                    responseObserver.onCompleted();
                },
                () -> responseObserver.onError(Status.NOT_FOUND
                        .withDescription("Product with ID " + id + " was not found")
                        .asRuntimeException()));
    }

    @Override
    public void getAvailableProducts(ProductListRequest request,
                                     StreamObserver<ProductListResponse> responseObserver) {
        try {
            if (simulateDelayMs > 0) {
                System.out.printf("[server] GetAvailableProducts: simulating %d ms delay%n",
                        simulateDelayMs);
                Thread.sleep(simulateDelayMs);
            }
            ProductListResponse response = ProductListResponse.newBuilder()
                    .addAllProducts(repository.findAvailable())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            responseObserver.onError(Status.CANCELLED
                    .withDescription("Request interrupted").withCause(e).asRuntimeException());
        } catch (RuntimeException e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to load available products").withCause(e)
                    .asRuntimeException());
        }
    }

    @Override
    public void streamProducts(ProductListRequest request, StreamObserver<Product> responseObserver) {
        ServerCallStreamObserver<Product> serverObserver =
                (ServerCallStreamObserver<Product>) responseObserver;
        try {
            List<Product> available = repository.findAvailable();
            for (Product product : available) {
                if (serverObserver.isCancelled()) {
                    System.out.println("[server] StreamProducts: client cancelled, stopping");
                    return;
                }
                responseObserver.onNext(product);
                if (streamIntervalMs > 0) {
                    Thread.sleep(streamIntervalMs);
                }
            }
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            responseObserver.onError(Status.CANCELLED
                    .withDescription("Stream interrupted").withCause(e).asRuntimeException());
        } catch (RuntimeException e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to stream products").withCause(e)
                    .asRuntimeException());
        }
    }
}
