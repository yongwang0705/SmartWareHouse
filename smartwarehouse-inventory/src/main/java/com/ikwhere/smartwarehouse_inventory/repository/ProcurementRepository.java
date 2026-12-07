package com.ikwhere.smartwarehouse_inventory.repository;

import com.ikwhere.smartwarehouse_inventory.dto.PurchaseOrderLineResponse;
import com.ikwhere.smartwarehouse_inventory.dto.PurchaseOrderResponse;
import com.ikwhere.smartwarehouse_inventory.model.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ProcurementRepository {

    private static final String HEADER_SELECT = """
            SELECT po.po_id, po.po_number, po.supplier_id,
                   s.code AS supplier_code, s.name AS supplier_name,
                   po.status, po.expected_delivery,
                   po.created_at, po.received_at
            FROM purchase_orders po
            JOIN supplier s ON s.id = po.supplier_id
            WHERE po.po_number IS NOT NULL
            """;

    private static final String LINE_SELECT = """
            SELECT l.line_id, l.po_id, l.product_id,
                   COALESCE(i.product_name, 'PRD-' || l.product_id)
                       AS product_name,
                   i.is_product, l.quantity, l.received_quantity
            FROM purchase_order_line l
            LEFT JOIN inventory i ON i.product_id = l.product_id
            """;

    private final JdbcTemplate jdbcTemplate;

    public ProcurementRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Supplier> supplierRowMapper = (rs, rowNum) ->
            new Supplier(
                    rs.getLong("id"),
                    rs.getString("code"),
                    rs.getString("name"),
                    rs.getString("contact_name"),
                    rs.getString("email"),
                    rs.getString("phone"),
                    rs.getInt("lead_time_days"),
                    rs.getString("status"),
                    rs.getTimestamp("created_at").toLocalDateTime()
            );

    private final RowMapper<PurchaseOrderHeader> purchaseOrderRowMapper =
            (rs, rowNum) -> mapHeader(rs);

    public List<Supplier> findAllSuppliers() {
        String sql = """
                SELECT id, code, name, contact_name, email, phone,
                       lead_time_days, status, created_at
                FROM supplier
                ORDER BY name
                """;

        return jdbcTemplate.query(sql, supplierRowMapper);
    }

    public Optional<Supplier> findSupplierById(Long supplierId) {
        String sql = """
                SELECT id, code, name, contact_name, email, phone,
                       lead_time_days, status, created_at
                FROM supplier
                WHERE id = ?
                """;

        return jdbcTemplate.query(sql, supplierRowMapper, supplierId)
                .stream()
                .findFirst();
    }

    public boolean supplierCodeExists(String code) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM supplier
                WHERE code = ?
                """, Integer.class, code);

        return count != null && count > 0;
    }

    public Long insertSupplier(String code,
                               String name,
                               String contactName,
                               String email,
                               String phone,
                               Integer leadTimeDays) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO supplier
                    (code, name, contact_name, email, phone,
                     lead_time_days, status)
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                code,
                name,
                contactName,
                email,
                phone,
                leadTimeDays
        );
    }

    public List<PurchaseOrderResponse> findAllPurchaseOrders() {
        List<PurchaseOrderHeader> headers = jdbcTemplate.query(
                HEADER_SELECT + " ORDER BY po.created_at DESC, po.po_id DESC",
                purchaseOrderRowMapper
        );

        Map<Long, List<PurchaseOrderLineResponse>> linesByOrder =
                findAllLinesByPurchaseOrder();

        return headers.stream()
                .map(header -> toResponse(
                        header,
                        linesByOrder.getOrDefault(header.id(), List.of())
                ))
                .toList();
    }

    private Map<Long, List<PurchaseOrderLineResponse>>
    findAllLinesByPurchaseOrder() {

        Map<Long, List<PurchaseOrderLineResponse>> linesByOrder =
                new HashMap<>();

        jdbcTemplate.query(
                LINE_SELECT + " ORDER BY l.po_id, l.line_id",
                rs -> {
                    long orderId = rs.getLong("po_id");
                    linesByOrder
                            .computeIfAbsent(
                                    orderId,
                                    key -> new ArrayList<>()
                            )
                            .add(mapLine(rs));
                }
        );

        return linesByOrder;
    }

    public Optional<PurchaseOrderResponse> findPurchaseOrderById(Long orderId) {
        return jdbcTemplate.query(
                        HEADER_SELECT + " AND po.po_id = ?",
                        purchaseOrderRowMapper,
                        orderId
                )
                .stream()
                .findFirst()
                .map(header -> toResponse(
                        header,
                        findLinesByPurchaseOrder(header.id())
                ));
    }

    public List<PurchaseOrderLineResponse> findLinesByPurchaseOrder(
            Long orderId) {

        return jdbcTemplate.query(
                LINE_SELECT + " WHERE l.po_id = ? ORDER BY l.line_id",
                (rs, rowNum) -> mapLine(rs),
                orderId
        );
    }

    /**
     * Locks the purchase order row for the remainder of the transaction so
     * two goods receipts cannot add the same stock twice.
     */
    public Optional<PurchaseOrderHeader> lockPurchaseOrder(Long orderId) {
        return jdbcTemplate.query(
                        HEADER_SELECT + " AND po.po_id = ? FOR UPDATE OF po",
                        purchaseOrderRowMapper,
                        orderId
                )
                .stream()
                .findFirst();
    }

    public Long insertPurchaseOrder(Long supplierId,
                                    LocalDate expectedDelivery) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO purchase_orders
                    (po_number, supplier_id, status, expected_delivery)
                VALUES (?, ?, 'ORDERED', ?)
                RETURNING po_id
                """,
                Long.class,
                "TMP-" + UUID.randomUUID(),
                supplierId,
                expectedDelivery == null
                        ? null
                        : Timestamp.valueOf(expectedDelivery.atStartOfDay())
        );
    }

    public int updatePurchaseOrderNumber(Long orderId,
                                         String purchaseOrderNumber) {
        return jdbcTemplate.update("""
                UPDATE purchase_orders
                SET po_number = ?
                WHERE po_id = ?
                """, purchaseOrderNumber, orderId);
    }

    public int insertPurchaseOrderLine(Long orderId,
                                       Long productId,
                                       Integer quantity) {
        return jdbcTemplate.update("""
                INSERT INTO purchase_order_line
                    (po_id, product_id, quantity)
                VALUES (?, ?, ?)
                """, orderId, productId, quantity);
    }

    public int markLinesReceived(Long orderId) {
        return jdbcTemplate.update("""
                UPDATE purchase_order_line
                SET received_quantity = quantity
                WHERE po_id = ?
                """, orderId);
    }

    public int markPurchaseOrderReceived(Long orderId) {
        return jdbcTemplate.update("""
                UPDATE purchase_orders
                SET status = 'RECEIVED',
                    received_at = CURRENT_TIMESTAMP
                WHERE po_id = ?
                  AND status = 'ORDERED'
                """, orderId);
    }

    public int markPurchaseOrderCancelled(Long orderId) {
        return jdbcTemplate.update("""
                UPDATE purchase_orders
                SET status = 'CANCELLED'
                WHERE po_id = ?
                  AND status = 'ORDERED'
                """, orderId);
    }

    private PurchaseOrderHeader mapHeader(ResultSet rs) throws SQLException {
        Timestamp expectedDelivery = rs.getTimestamp("expected_delivery");
        Timestamp receivedAt = rs.getTimestamp("received_at");
        Timestamp createdAt = rs.getTimestamp("created_at");

        return new PurchaseOrderHeader(
                rs.getLong("po_id"),
                rs.getString("po_number"),
                rs.getLong("supplier_id"),
                rs.getString("supplier_code"),
                rs.getString("supplier_name"),
                rs.getString("status"),
                expectedDelivery == null
                        ? null
                        : expectedDelivery.toLocalDateTime().toLocalDate(),
                createdAt.toLocalDateTime(),
                receivedAt == null
                        ? null
                        : receivedAt.toLocalDateTime()
        );
    }

    private PurchaseOrderLineResponse mapLine(ResultSet rs)
            throws SQLException {

        return new PurchaseOrderLineResponse(
                rs.getLong("line_id"),
                rs.getLong("product_id"),
                rs.getString("product_name"),
                rs.getObject("is_product", Boolean.class),
                rs.getInt("quantity"),
                rs.getInt("received_quantity")
        );
    }

    private PurchaseOrderResponse toResponse(
            PurchaseOrderHeader header,
            List<PurchaseOrderLineResponse> lines) {

        int orderedUnits = lines.stream()
                .mapToInt(PurchaseOrderLineResponse::quantity)
                .sum();
        int receivedUnits = lines.stream()
                .mapToInt(PurchaseOrderLineResponse::receivedQuantity)
                .sum();

        return new PurchaseOrderResponse(
                header.id(),
                header.poNumber(),
                header.supplierId(),
                header.supplierCode(),
                header.supplierName(),
                header.status(),
                header.expectedDelivery(),
                header.createdAt(),
                header.receivedAt(),
                orderedUnits,
                receivedUnits,
                lines
        );
    }

    public record PurchaseOrderHeader(
            Long id,
            String poNumber,
            Long supplierId,
            String supplierCode,
            String supplierName,
            String status,
            LocalDate expectedDelivery,
            LocalDateTime createdAt,
            LocalDateTime receivedAt
    ) {
    }
}
