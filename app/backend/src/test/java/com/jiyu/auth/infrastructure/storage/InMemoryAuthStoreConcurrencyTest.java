package com.jiyu.auth.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.jiyu.auth.application.VerificationCodeCheck;
import com.jiyu.auth.domain.CodePurpose;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class InMemoryAuthStoreConcurrencyTest {
    @Test
    void verificationCodeCanBeConsumedOnlyOnceUnderConcurrency() throws Exception {
        InMemoryVerificationCodeStore store = new InMemoryVerificationCodeStore();
        store.save(CodePurpose.VERIFY_EMAIL, "race@example.com", "123456", Duration.ofMinutes(5));
        try (ExecutorService executor = Executors.newFixedThreadPool(12)) {
            List<Callable<VerificationCodeCheck>> tasks = java.util.stream.IntStream.range(0, 24)
                    .<Callable<VerificationCodeCheck>>mapToObj(i -> () -> store.verifyAtomically(
                            CodePurpose.VERIFY_EMAIL, "race@example.com", "123456", 5,
                            Duration.ofMinutes(5), Duration.ofMinutes(30)))
                    .toList();
            List<Future<VerificationCodeCheck>> results = executor.invokeAll(tasks);
            long successes = 0;
            for (Future<VerificationCodeCheck> result : results)
                if (result.get() == VerificationCodeCheck.SUCCESS)
                    successes++;
            assertThat(successes).isEqualTo(1);
        }
    }

    @Test
    void refreshTokenCanBeConsumedOnlyOnceUnderConcurrency() throws Exception {
        InMemoryRefreshTokenStore store = new InMemoryRefreshTokenStore();
        store.save("refresh-race", 42L, Duration.ofMinutes(5));
        try (ExecutorService executor = Executors.newFixedThreadPool(12)) {
            List<Callable<Long>> tasks = java.util.stream.IntStream.range(0, 24)
                    .<Callable<Long>>mapToObj(i -> () -> store.consume("refresh-race"))
                    .toList();
            List<Future<Long>> results = executor.invokeAll(tasks);
            long consumed = 0;
            for (Future<Long> result : results)
                if (result.get() != null)
                    consumed++;
            assertThat(consumed).isEqualTo(1);
        }
    }
}
