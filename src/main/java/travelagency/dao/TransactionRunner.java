package travelagency.dao;

import java.util.function.Consumer;

/**
 * Выполняет составную операцию в одной транзакции: либо все изменения применяются (commit),
 * либо при любой ошибке откатываются (rollback).
 */
public interface TransactionRunner {

    <T> T execute(TransactionalWork<T> work);

    default void executeVoid(Consumer<DaoContext> work) {
        execute(ctx -> {
            work.accept(ctx);
            return null;
        });
    }

    /** Блок кода, выполняемый внутри транзакции. */
    @FunctionalInterface
    interface TransactionalWork<T> {
        T run(DaoContext context);
    }
}
