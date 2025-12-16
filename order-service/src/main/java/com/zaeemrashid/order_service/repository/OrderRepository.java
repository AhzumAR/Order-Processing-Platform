package com.zaeemrashid.order_service.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.core.cql.BoundStatement;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.zaeemrashid.order_service.constants.CassandraQueries;
import com.zaeemrashid.order_service.repository.projection.OrderSnapshot;

@Repository
public class OrderRepository {

    private final CqlSession session;
    private final PreparedStatement selectOrderById;
    private final PreparedStatement updateOrderStatus;
    private final PreparedStatement insertOrder;

    public OrderRepository(CqlSession session) {
        this.session = session;
        this.selectOrderById = session.prepare(CassandraQueries.SELECT_ORDER_BY_ID);
        this.updateOrderStatus = session.prepare(CassandraQueries.UPDATE_ORDER_STATUS);
        this.insertOrder = session.prepare(CassandraQueries.INSERT_ORDER);
    }

    public Optional<OrderSnapshot> getOrderById(String orderId) {
        BoundStatement statement = selectOrderById.bind(orderId);
        Row result = session.execute(statement).one();

        if (result == null) {
            return Optional.empty();
        }

        OrderSnapshot snapshot = new OrderSnapshot(
                orderId,
                result.getInstant("created_at"),
                result.getString("product_id"),
                result.getInt("quantity"),
                result.getString("status"),
                result.getInstant("updated_at"));
        return Optional.of(snapshot);
    }

    public void updateOrderStatus(String orderId, String status) {
        BoundStatement statement = updateOrderStatus.bind(status, orderId);
        session.execute(statement);
    }

    public boolean insertOrder(String orderId, Instant createdAt, String productId, int quantity, String status) {
        BoundStatement statement = insertOrder.bind(orderId, createdAt, productId, quantity, status);
        Row result = session.execute(statement).one();

        return result != null && Boolean.TRUE.equals(result.getBoolean("[applied]"));
    }
}
