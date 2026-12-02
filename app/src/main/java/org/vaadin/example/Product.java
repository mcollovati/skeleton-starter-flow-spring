package org.vaadin.example;

import java.util.List;
import java.util.stream.IntStream;

public record Product(String sku, String name, int stock) {

    public static List<Product> all() {
        return IntStream.rangeClosed(1, 60)
                .mapToObj(i -> new Product("SKU-" + (1000 + i),
                        "Product " + i, (i * 37) % 100))
                .toList();
    }
}
