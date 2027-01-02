package com.ridepulse.api.pipeline;

import com.ridepulse.api.security.AuthResolver;
import com.ridepulse.api.security.JwtService;
import com.ridepulse.api.security.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PipelineExecutorTest {

    private JwtService jwtService;
    private RecordingTransactionManager txManager;
    private PipelineExecutor executor;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("unit-test-secret-key-at-least-32-characters-long", 3600);
        AuthResolver authResolver = new AuthResolver(jwtService);
        txManager = new RecordingTransactionManager();
        executor = new PipelineExecutor(authResolver, txManager);
    }

    @Test
    void readOnlyPipelineExecutesInReadOnlyTransactionAndCommits() {
        String output = executor.execute(
                EndpointPipelineSpec.of("test.read", OperationType.READ_ONLY)
                        .publicAccess()
                        .prepare(ctx -> "normalized")
                        .executeDb(ctx -> ctx.payload() + "-db")
                        .mapResponse(val -> val + "-mapped")
        );

        assertEquals("normalized-db-mapped", output);
        assertEquals(1, txManager.beginCount());
        assertEquals(1, txManager.commitCount());
        assertEquals(0, txManager.rollbackCount());
        assertTrue(txManager.lastReadOnly());
    }

    @Test
    void writeTransactionalPipelineRollsBackAndFiresHookOnExceptionWithoutRunningPostProcess() {
        String token = "Bearer " + jwtService.createToken(42L, "soham_rides");
        AtomicBoolean rollbackHookCalled = new AtomicBoolean(false);
        AtomicBoolean postProcessCalled = new AtomicBoolean(false);

        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> executor.execute(
                        EndpointPipelineSpec.of("test.writeFail", OperationType.WRITE_TRANSACTIONAL)
                                .requireAuth(token)
                                .prepare(ctx -> "valid-input")
                                .executeDb(ctx -> {
                                    assertEquals(42L, ctx.callerRiderId());
                                    throw new IllegalStateException("Simulated multi-table failure");
                                })
                                .onRollback((ctx, err) -> rollbackHookCalled.set(true))
                                .mapResponse(val -> {
                                    postProcessCalled.set(true);
                                    return val;
                                })
                )
        );

        assertEquals("Simulated multi-table failure", thrown.getMessage());
        assertEquals(1, txManager.beginCount());
        assertEquals(0, txManager.commitCount());
        assertEquals(1, txManager.rollbackCount());
        assertFalse(txManager.lastReadOnly());
        assertTrue(rollbackHookCalled.get());
        assertFalse(postProcessCalled.get());
    }

    @Test
    void authOrPrepareFailureAbortsBeforeOpeningAnyDatabaseTransaction() {
        assertThrows(
                UnauthorizedException.class,
                () -> executor.execute(
                        EndpointPipelineSpec.of("test.unauth", OperationType.WRITE_TRANSACTIONAL)
                                .requireAuth(null)
                                .executeDb(ctx -> "never-reached")
                                .build()
                )
        );
        assertEquals(0, txManager.beginCount());

        assertThrows(
                IllegalArgumentException.class,
                () -> executor.execute(
                        EndpointPipelineSpec.of("test.badInput", OperationType.WRITE_TRANSACTIONAL)
                                .publicAccess()
                                .prepare(ctx -> {
                                    throw new IllegalArgumentException("Bad input");
                                })
                                .executeDb(ctx -> "never-reached")
                                .build()
                )
        );
        assertEquals(0, txManager.beginCount());
    }
}
