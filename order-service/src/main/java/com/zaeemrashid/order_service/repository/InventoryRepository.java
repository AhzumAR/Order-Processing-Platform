package com.zaeemrashid.order_service.repository;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.core.cql.BoundStatement;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.zaeemrashid.order_service.constants.CassandraQueries;
import com.zaeemrashid.order_service.repository.projection.InventorySnapshot;

@Repository
public class InventoryRepository {
    private final CqlSession session;
    private final PreparedStatement selectInventoryByProductStmt;
    private final PreparedStatement allocateInventoryStmt;

    public InventoryRepository(CqlSession session) {
        this.session = session;
        this.selectInventoryByProductStmt = session.prepare(CassandraQueries.SELECT_INVENTORY_BY_PRODUCT);
        this.allocateInventoryStmt = session.prepare(CassandraQueries.UPDATE_INVENTORY_IF_MATCHES);
    }

    public Optional<InventorySnapshot> getProductById(String productId) {
        BoundStatement statement = selectInventoryByProductStmt.bind(productId);
        ResultSet result = session.execute(statement);
        Row row = result.one();

        if (row == null) {
            return Optional.empty();
        }

        InventorySnapshot snapshot = new InventorySnapshot(
                productId,
                row.getInt("available_quantity"),
                row.getInt("reserved_quantity"));
        return Optional.of(snapshot);
    }

    public boolean reserveInventory(String productId, int oldAvailable, int oldReserved, int newReserved,
            int newAvailable) {
        BoundStatement statement = allocateInventoryStmt.bind(newReserved, newAvailable, productId, oldAvailable,
                oldReserved);
        ResultSet result = session.execute(statement);
        Row row = result.one();
        return row != null && Boolean.TRUE.equals(row.getBoolean("[applied]"));
    }

}
