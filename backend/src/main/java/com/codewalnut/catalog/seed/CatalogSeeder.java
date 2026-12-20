package com.codewalnut.catalog.seed;

import com.codewalnut.catalog.product.Category;
import com.codewalnut.catalog.product.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Loads the spec's 7 fixtures plus N generated rows (50,000 by default) into an
 * empty products collection. Does nothing if there is already data.
 */
@Component
@Order(2)
public class CatalogSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogSeeder.class);
    private static final int BATCH_SIZE = 5_000;

    private final MongoTemplate mongo;
    private final int generatedCount;

    public CatalogSeeder(MongoTemplate mongo, @Value("${catalog.seed.generated-count:50000}") int generatedCount) {
        this.mongo = mongo;
        this.generatedCount = generatedCount;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (mongo.estimatedCount(Product.class) > 0) {
            log.info("products collection already has data, skipping seed");
            return;
        }

        mongo.insert(fixtures(), Product.class);

        List<Product> batch = new ArrayList<>(BATCH_SIZE);
        for (int i = 1; i <= generatedCount; i++) {
            batch.add(generated(i));
            if (batch.size() == BATCH_SIZE) {
                mongo.insert(batch, Product.class);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            mongo.insert(batch, Product.class);
        }
        log.info("Seeded {} products", fixtures().size() + generatedCount);
    }

    public static List<Product> fixtures() {
        return List.of(
                product("FIX-001", "Alpha Drill", Category.TOOLS, 10_000, true),
                product("FIX-002", "Alpha Drill", Category.TOOLS, 12_000, true),
                product("FIX-003", "Alpha Driver", Category.TOOLS, 8_500, true),
                product("FIX-004", "Alpha Hidden", Category.TOOLS, 5_000, false),
                product("FIX-005", "A+B Adapter", Category.ELECTRONICS, 1_999, true),
                product("FIX-006", "AB Adapter", Category.ELECTRONICS, 1_499, true),
                product("FIX-007", "Alpha Notebook", Category.OFFICE, 699, true));
    }

    private static Product generated(int n) {
        Category[] categories = Category.values();
        String id = String.format("ITEM-%05d", n);
        String name = String.format("Item %05d", n);
        long price = 100 + (n * 37L) % 99_900;
        // every 25th generated row is inactive so the active filter actually matters
        return product(id, name, categories[n % categories.length], price, n % 25 != 0);
    }

    private static Product product(String id, String name, Category category, long priceCents, boolean active) {
        return new Product(id, name, name.toLowerCase(Locale.ROOT), category, priceCents, active);
    }
}
