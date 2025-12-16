package com.zaeemrashid.order_service.repository;

import java.time.Instant;

import org.springframework.stereotype.Repository;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.core.cql.BoundStatement;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.zaeemrashid.order_service.constants.CassandraConstants;
import com.zaeemrashid.order_service.constants.CassandraQueries;

@Repository
public class ReservationRepository {
    private final CqlSession session;
    private final PreparedStatement setReservationStatusStmt;
    private final PreparedStatement setReservationQuantityStmt;
    private final PreparedStatement claimReservationStmt;

    public ReservationRepository(CqlSession session) {
        this.session = session;
        this.setReservationStatusStmt = session.prepare(CassandraQueries.UPDATE_RESERVATION_STATUS);
        this.setReservationQuantityStmt = session.prepare(CassandraQueries.UPDATE_RESERVATION_QUANTITY);
        this.claimReservationStmt = session.prepare(CassandraQueries.INSERT_RESERVATION_CLAIM_IF_NOT_EXISTS);
    }

    public boolean claimReservation(String orderId, String productId, int requestedQuantity, Instant occurredAt) {
        BoundStatement statement = claimReservationStmt.bind(orderId, productId, requestedQuantity, 0,
                CassandraConstants.PROCESSING, occurredAt);
        ResultSet result = session.execute(statement);
        Row row = result.one();

        return row != null && Boolean.TRUE.equals(row.getBoolean("[applied]"));
    }

    public void updateReservationQuantity(String orderId, int quantity) {
        BoundStatement statement = setReservationQuantityStmt.bind(quantity, orderId);
        session.execute(statement);
    }

    public void updateReservationStatus(String orderId, String status) {
        BoundStatement statement = setReservationStatusStmt.bind(status, orderId);
        session.execute(statement);
    }
}
