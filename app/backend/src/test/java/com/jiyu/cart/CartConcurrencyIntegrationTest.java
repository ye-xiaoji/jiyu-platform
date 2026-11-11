package com.jiyu.cart;

import static org.assertj.core.api.Assertions.assertThat;

import com.jiyu.ai.AiTestConfiguration;
import com.jiyu.TestStoreConfiguration;
import com.jiyu.cart.service.CartService;
import com.jiyu.cart.entity.CartItemDO;
import com.jiyu.cart.mapper.CartItemMapper;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 验证同一用户与 SKU 并发加购不会丢数量。 */
@SpringBootTest
@ActiveProfiles("test")
@Import({AiTestConfiguration.class, TestStoreConfiguration.class})
class CartConcurrencyIntegrationTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private CartService cartService;
    @Autowired
    private CartItemMapper cartItemMapper;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private ExecutorService executor;
    private long userId;
    private long skuId;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(10);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        userId = jdbcTemplate.queryForObject(
                "INSERT INTO sys_user(username, email, password_hash, nickname, role, status, email_verified) "
                        + "VALUES (?, ?, 'test', '并发购物车用户', 'USER', 'NORMAL', TRUE) RETURNING id",
                Long.class, "cart-concurrent-" + suffix, "cart-concurrent-" + suffix + "@example.com");
        long categoryId = jdbcTemplate.queryForObject(
                "INSERT INTO product_category(name, sort, status) VALUES (?, 1, 'ENABLED') RETURNING id", Long.class,
                "并发购物车分类-" + suffix);
        long productId = jdbcTemplate.queryForObject(
                "INSERT INTO product(title, category_id, cover_url, images, params, status) "
                        + "VALUES (?, ?, 'https://example.com/cart.png', '[]'::jsonb, '{}'::jsonb, 'ON_SALE') RETURNING id",
                Long.class, "并发购物车商品-" + suffix, categoryId);
        skuId = jdbcTemplate.queryForObject(
                "INSERT INTO product_sku(product_id, spec_label, spec, price_cents, stock, status) "
                        + "VALUES (?, '标准版', '{}'::jsonb, 1000, 10, 'ENABLED') RETURNING id",
                Long.class, productId);
    }

    @AfterEach
    void tearDown() throws Exception {
        executor.shutdownNow();
        executor.awaitTermination(10, TimeUnit.SECONDS);
    }

    @Test
    void concurrentAddsShouldAtomicallyReachStockBound() throws Exception {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        List<Future<?>> futures = new ArrayList<>();
        for (int index = 0; index < 10; index++) {
            futures.add(executor.submit(
                    () -> transaction.executeWithoutResult(status -> cartService.add(userId, skuId, 1))));
        }
        for (Future<?> future : futures)
            future.get(10, TimeUnit.SECONDS);

        CartItemDO item = cartItemMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CartItemDO>()
                        .eq(CartItemDO::getUserId, userId).eq(CartItemDO::getSkuId, skuId));
        assertThat(item).isNotNull();
        assertThat(item.getQuantity()).isEqualTo(10);
    }
}
