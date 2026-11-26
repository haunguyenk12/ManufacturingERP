package com.erp.manufacturing.module.inventory.service;

import com.erp.manufacturing.common.AbstractPostgresIntegrationTest;
import com.erp.manufacturing.common.context.TraceIdProvider;
import com.erp.manufacturing.common.idempotency.IdempotencySupport;
import com.erp.manufacturing.module.inventory.domain.*;
import com.erp.manufacturing.module.inventory.repository.InventoryLotRepository;
import com.erp.manufacturing.module.inventory.repository.ItemRepository;
import com.erp.manufacturing.module.inventory.repository.StockBalanceRepository;
import com.erp.manufacturing.module.inventory.repository.StockMovementRepository;
import com.erp.manufacturing.module.organization.domain.*;
import com.erp.manufacturing.module.organization.repository.CompanyRepository;
import com.erp.manufacturing.module.organization.repository.PlantRepository;
import com.erp.manufacturing.module.organization.repository.WarehouseRepository;
import com.erp.manufacturing.module.organization.service.OrganizationLookupService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * FX-1126: on-hand snapshot of each ledger row on a real database (rule T2 — the figure comes from a JPQL
 * sum, a Postgres advisory lock and the V101 constraints, none of which a mock can answer).
 *
 * <p>The wrapping {@code @DataJpaTest} transaction is off ({@code NOT_SUPPORTED}): each service call commits
 * on its own as in production, so the race test sees real commit ordering.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({InventoryMovementService.class, OnHandSnapshotService.class, OrganizationLookupService.class,
        IdempotencySupport.class, TraceIdProvider.class, MovementOnHandSnapshotIT.Config.class})
class MovementOnHandSnapshotIT extends AbstractPostgresIntegrationTest {

    private static final int ROUNDS = 5;

    @TestConfiguration
    @EnableJpaAuditing(auditorAwareRef = "auditorAware")
    static class Config {
        @Bean
        AuditorAware<UUID> auditorAware() {
            return Optional::empty;
        }

        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper().registerModule(new JavaTimeModule());
        }
    }

    @Autowired InventoryMovementService service;
    @Autowired StockBalanceRepository balanceRepository;
    @Autowired StockMovementRepository movementRepository;
    @Autowired InventoryLotRepository lotRepository;
    @Autowired ItemRepository itemRepository;
    @Autowired CompanyRepository companyRepository;
    @Autowired PlantRepository plantRepository;
    @Autowired WarehouseRepository warehouseRepository;
    @Autowired JdbcTemplate jdbc;

    /**
     * FE request §3 #1 and #2: counting 50 down to 10 records 50/10; a later movement does not rewrite it;
     * taking the last unit out records a real 0, not null.
     */
    @Test
    void count_from50To10_records50And10_laterMovementsChainAndNeverRewriteIt() {
        Fixture f = fixture();
        StockBalance position = balance(f, f.item, null, "50");

        StockMovement counted = service.count(new InventoryCountCommand(f.item.getItemId(),
                f.warehouse.getWarehouseId(), null, new BigDecimal("10"), position.getVersion(),
                "Chưa nhập hàng"), "CNT-" + f.suffix).movement();
        StockMovement received = service.receive(new InventoryReceiveCommand(f.item.getItemId(),
                f.warehouse.getWarehouseId(), null, null, new BigDecimal("5"), "PO", null, null, null, null, null),
                "RCV-" + f.suffix).movement();
        StockMovement emptied = service.adjust(new InventoryAdjustCommand(f.item.getItemId(),
                f.warehouse.getWarehouseId(), null, null, new BigDecimal("-15"), "Scrap", null, null, null, null),
                "ADJ-" + f.suffix).movement();

        assertThat(snapshot(counted.getMovementId())).containsExactly(new BigDecimal("50.000000"), new BigDecimal("10.000000"));
        assertThat(counted.getMovementType()).isEqualTo(MovementType.ADJUST_OUT);
        assertThat(snapshot(received.getMovementId())).containsExactly(new BigDecimal("10.000000"), new BigDecimal("15.000000"));
        assertThat(snapshot(emptied.getMovementId())).containsExactly(new BigDecimal("15.000000"), new BigDecimal("0.000000"));
    }

    /** The scope is the item in the warehouse: every lot, whatever its status — not only the lot that moved. */
    @Test
    void issueFromOneLot_snapshotIsTheTotalOfEveryLotInThatWarehouse_includingAHeldLot() {
        Fixture f = fixture();
        InventoryLot lotA = lot(f, "A", LotStatus.AVAILABLE);
        InventoryLot lotB = lot(f, "B", LotStatus.AVAILABLE);
        InventoryLot held = lot(f, "H", LotStatus.HOLD);
        balance(f, f.lotItem, lotA, "30");
        balance(f, f.lotItem, lotB, "20");
        balance(f, f.lotItem, held, "10");

        StockMovement issued = service.issue(new InventoryIssueCommand(f.lotItem.getItemId(),
                f.warehouse.getWarehouseId(), lotA.getLotId(), null, new BigDecimal("5"), "WO", null, null, null, null),
                "ISS-" + f.suffix).movement();

        assertThat(snapshot(issued.getMovementId())).containsExactly(new BigDecimal("60.000000"), new BigDecimal("55.000000"));
    }

    /** A lot split keeps the item–warehouse total; its two rows still chain: OUT (T, T − q), IN (T − q, T). */
    @Test
    void splitLot_outAndInRowsChainAroundAnUnchangedTotal() {
        Fixture f = fixture();
        InventoryLot parent = lot(f, "P", LotStatus.HOLD);
        balance(f, f.lotItem, parent, "10");

        LotSplitResult result = service.splitLot(new LotSplitCommand(f.lotItem.getItemId(),
                f.warehouse.getWarehouseId(), parent.getLotId(), "P-" + f.suffix + "-A1", LotStatus.AVAILABLE,
                new BigDecimal("4"), "PURCHASE_QC_DECISION", UUID.randomUUID(), "QC ok"), "SPL-" + f.suffix);

        assertThat(snapshot(result.outMovement().getMovementId()))
                .containsExactly(new BigDecimal("10.000000"), new BigDecimal("6.000000"));
        assertThat(snapshot(result.inMovement().getMovementId()))
                .containsExactly(new BigDecimal("6.000000"), new BigDecimal("10.000000"));
    }

    /**
     * Two adjustments on <em>different</em> lots of one item–warehouse share no balance row, so only the
     * advisory lock orders them. Whatever order they commit in, one row must start where the other ended:
     * {50 → 49, 49 → 48}, never two rows that both claim 50 → 49.
     */
    @Test
    void concurrentMovementsOnTwoLotsOfOneItemWarehouse_snapshotsChain() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            Fixture f = fixture();
            InventoryLot lotA = lot(f, "A", LotStatus.AVAILABLE);
            InventoryLot lotB = lot(f, "B", LotStatus.AVAILABLE);
            balance(f, f.lotItem, lotA, "30");
            balance(f, f.lotItem, lotB, "20");

            List<UUID> movementIds = race(f, List.of(lotA, lotB));

            List<List<BigDecimal>> pairs = movementIds.stream().map(this::snapshot)
                    .sorted(Comparator.comparing((List<BigDecimal> pair) -> pair.get(0)).reversed())
                    .toList();
            assertThat(pairs).as("round %d", round).containsExactly(
                    List.of(new BigDecimal("50.000000"), new BigDecimal("49.000000")),
                    List.of(new BigDecimal("49.000000"), new BigDecimal("48.000000")));
        }
    }

    /** V101: the pair is both set or both null — a half-written snapshot is refused by the database. */
    @Test
    void v101_refusesARowWithOnlyOneSideOfTheSnapshot() {
        Fixture f = fixture();
        assertThatThrownBy(() -> jdbc.update("""
                insert into stock_movements (movement_id, item_id, warehouse_id, movement_type, direction, quantity,
                                             idempotency_key, created_at, before_on_hand_quantity)
                values (gen_random_uuid(), ?, ?, 'RECEIVE', 'IN', 1, ?, now(), 5)
                """, f.item.getItemId(), f.warehouse.getWarehouseId(), "HALF-" + f.suffix))
                .hasMessageContaining("chk_stock_movements_on_hand_snapshot_pair");
    }

    private List<UUID> race(Fixture f, List<InventoryLot> lots) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(lots.size());
        try {
            List<Future<UUID>> futures = new ArrayList<>();
            for (InventoryLot lot : lots) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return service.adjust(new InventoryAdjustCommand(f.lotItem.getItemId(),
                            f.warehouse.getWarehouseId(), lot.getLotId(), null, new BigDecimal("-1"), "Race",
                            null, null, null, null), "RACE-" + f.suffix + "-" + lot.getLotCode())
                            .movement().getMovementId();
                }));
            }
            start.countDown();
            List<UUID> ids = new ArrayList<>();
            for (Future<UUID> future : futures) {
                ids.add(future.get(30, TimeUnit.SECONDS));
            }
            return ids;
        } finally {
            pool.shutdownNow();
        }
    }

    private List<BigDecimal> snapshot(UUID movementId) {
        return jdbc.queryForObject(
                "select before_on_hand_quantity, after_on_hand_quantity from stock_movements where movement_id = ?",
                (rs, i) -> Arrays.asList(rs.getBigDecimal(1), rs.getBigDecimal(2)), movementId);
    }

    private StockBalance balance(Fixture f, Item item, InventoryLot lot, String quantity) {
        return balanceRepository.save(StockBalance.builder().item(item).warehouse(f.warehouse).lot(lot)
                .quantity(new BigDecimal(quantity)).build());
    }

    private InventoryLot lot(Fixture f, String code, LotStatus status) {
        return lotRepository.save(InventoryLot.builder().item(f.lotItem).lotCode(code + "-" + f.suffix)
                .status(status).receivedAt(Instant.parse("2026-11-01T00:00:00Z")).build());
    }

    private record Fixture(String suffix, Warehouse warehouse, Item item, Item lotItem) {}

    private Fixture fixture() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Company company = companyRepository.save(Company.builder().code("SC_" + suffix).name("Company " + suffix)
                .status(OrganizationStatus.ACTIVE).build());
        Plant plant = plantRepository.save(Plant.builder().company(company).code("SP_" + suffix)
                .name("Plant " + suffix).status(OrganizationStatus.ACTIVE).build());
        Warehouse warehouse = warehouseRepository.save(Warehouse.builder().plant(plant).code("SW_" + suffix)
                .name("KHO-NVL").type(WarehouseType.RAW_MATERIAL).status(OrganizationStatus.ACTIVE).build());
        Item item = itemRepository.save(Item.builder().company(company).code("SI_" + suffix).name("NVL-OC-VIT")
                .type(ItemType.RAW_MATERIAL).unit("EA").status(ItemStatus.ACTIVE).build());
        Item lotItem = itemRepository.save(Item.builder().company(company).code("SL_" + suffix).name("Lot item")
                .type(ItemType.RAW_MATERIAL).unit("KG").lotTracked(true).status(ItemStatus.ACTIVE).build());
        return new Fixture(suffix, warehouse, item, lotItem);
    }
}
