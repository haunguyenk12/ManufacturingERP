package com.erp.manufacturing.module.workorder.service.execution;

import com.erp.manufacturing.common.context.TraceIdProvider;
import com.erp.manufacturing.common.idempotency.IdempotencySupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.erp.manufacturing.common.audit.SecurityAuditorAware;
import com.erp.manufacturing.common.exception.AppException;
import com.erp.manufacturing.common.exception.MultiErrorException;
import com.erp.manufacturing.common.exception.AuthErrorCode;
import com.erp.manufacturing.common.exception.BusinessErrorCode;
import com.erp.manufacturing.common.exception.ValidationErrorCode;
import com.erp.manufacturing.module.bom.domain.BomHeader;
import com.erp.manufacturing.module.bom.domain.BomStatus;
import com.erp.manufacturing.module.inventory.domain.*;
import com.erp.manufacturing.module.inventory.service.InventoryAdjustCommand;
import com.erp.manufacturing.module.inventory.service.InventoryAvailabilityService;
import com.erp.manufacturing.module.inventory.service.InventoryMovementResult;
import com.erp.manufacturing.module.inventory.service.InventoryMovementService;
import com.erp.manufacturing.module.inventory.service.InventoryReceiveCommand;
import com.erp.manufacturing.module.inventory.service.ItemLookupService;
import com.erp.manufacturing.module.inventory.service.LotStatusChangeCommand;
import com.erp.manufacturing.module.organization.domain.*;
import com.erp.manufacturing.module.organization.service.OrganizationLookupService;
import com.erp.manufacturing.module.workorder.domain.*;
import com.erp.manufacturing.module.workorder.dto.execution.ProductionReceiptPostRequest;
import com.erp.manufacturing.module.workorder.dto.execution.ProductionReceiptQcDispositionRequest;
import com.erp.manufacturing.module.workorder.dto.execution.ProductionQcDecisionRequest;
import com.erp.manufacturing.module.inventory.service.LotSplitCommand;
import com.erp.manufacturing.module.inventory.service.LotSplitResult;
import com.erp.manufacturing.module.workorder.service.query.LotQcOriginLookupService;
import com.erp.manufacturing.module.workorder.dto.execution.ProductionReceiptReasonRequest;
import com.erp.manufacturing.module.workorder.dto.execution.ProductionReceiptVersionRequest;
import com.erp.manufacturing.module.workorder.dto.execution.ProductionReceiptUpdateRequest;
import com.erp.manufacturing.module.workorder.dto.execution.ProductionReceiptEventResponse;
import com.erp.manufacturing.module.organization.security.PermissionGuard;
import com.erp.manufacturing.module.workorder.repository.WorkOrderIdempotencyRecordRepository;
import com.erp.manufacturing.module.workorder.service.WorkOrderIdempotency;
import com.erp.manufacturing.module.workorder.mapper.ManufacturingExecutionMapper;
import com.erp.manufacturing.module.user.service.UserLookupService;
import com.erp.manufacturing.module.workorder.repository.ProductionExecutionRepository;
import com.erp.manufacturing.module.workorder.repository.ProductionReceiptLineRepository;
import com.erp.manufacturing.module.workorder.repository.OpenReceiptQuantityProjection;
import com.erp.manufacturing.module.workorder.repository.ProductionReceiptRepository;
import com.erp.manufacturing.module.workorder.repository.ProductionReceiptContributionRepository;
import com.erp.manufacturing.module.workorder.repository.ProductionQualityDecisionRepository;
import com.erp.manufacturing.module.workorder.repository.KeyedQuantityProjection;
import com.erp.manufacturing.module.workorder.repository.WorkOrderOperationRepository;
import com.erp.manufacturing.module.workorder.repository.MaterialIssueLineRepository;
import com.erp.manufacturing.module.workorder.repository.MaterialReturnLineRepository;
import com.erp.manufacturing.module.workorder.repository.ProductionExecutionConsumptionRepository;
import com.erp.manufacturing.module.workorder.repository.QualityDispositionRepository;
import com.erp.manufacturing.module.workorder.repository.WorkOrderRepository;
import com.erp.manufacturing.module.workorder.service.WorkOrderDemandAllocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductionReceiptService tests")
class ProductionReceiptServiceTest {

    @Mock ProductionReceiptRepository receiptRepository;
    @Mock ProductionReceiptLineRepository receiptLineRepository;
    @Mock ProductionExecutionRepository executionRepository;
    @Mock UserLookupService userLookupService;
    @Mock QualityDispositionRepository dispositionRepository;
    @Mock InventoryMovementService movementService;
    @Mock WipTransactionService wipTransactionService;
    @Mock WorkOrderRepository workOrderRepository;
    @Mock OrganizationLookupService organizationLookupService;
    @Mock InventoryAvailabilityService inventoryAvailabilityService;
    @Mock ItemLookupService itemLookupService;
    @Mock SecurityAuditorAware auditorAware;
    @Mock WorkOrderDemandAllocationService allocationService;
    @Mock WorkOrderIdempotencyRecordRepository idempotencyRecordRepository;
    @Mock PermissionGuard permissionGuard;
    @Mock ProductionReceiptContributionRepository contributionRepository;
    @Mock ProductionQualityDecisionRepository qualityDecisionRepository;
    @Mock WorkOrderOperationRepository operationRepository;
    @Mock MaterialIssueLineRepository issueLineRepository;
    @Mock ProductionExecutionConsumptionRepository consumptionRepository;
    @Mock MaterialReturnLineRepository returnLineRepository;

    /** The requester: G9a lets only the person who created a receipt edit, submit, withdraw or cancel it. */
    static final UUID USER = UUID.randomUUID();
    static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));

    ProductionReceiptService service;

    @BeforeEach
    void setUp() {
        WorkOrderExecutionSupport support = new WorkOrderExecutionSupport(
                workOrderRepository, organizationLookupService, inventoryAvailabilityService);
        service = new ProductionReceiptService(
                receiptRepository,
                workOrderRepository,
                receiptLineRepository,
                executionRepository,
                dispositionRepository,
                movementService,
                wipTransactionService,
                itemLookupService,
                userLookupService,
                auditorAware,
                allocationService,
                support,
                new ManufacturingExecutionMapper(),
                new IdempotencySupport(new ObjectMapper().findAndRegisterModules()),
                new TraceIdProvider(),
                new WorkOrderIdempotency(idempotencyRecordRepository, new IdempotencySupport(new ObjectMapper().findAndRegisterModules())),
                permissionGuard,
                contributionRepository,
                new ReceiptContributionLedger(executionRepository, operationRepository, contributionRepository, receiptRepository),
                new MaterialSourceLedger(issueLineRepository, consumptionRepository, returnLineRepository),
                qualityDecisionRepository);
        lenient().when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(USER));
        // G9b: unless a test says otherwise, a work order's final good was reported in one execution large enough
        // that the contribution ledger never refuses before the quota does, and no legacy receipt is unrecorded.
        lenient().when(executionRepository.findByWorkOrderWorkOrderIdOrderByCreatedAtAsc(any()))
                .thenAnswer(invocation -> List.of(report(null, "1000000", Instant.parse("2026-10-01T00:00:00Z"))));
        lenient().when(receiptRepository.sumLiveWithoutContributions(any(), any())).thenReturn(BigDecimal.ZERO);
        lenient().when(qualityDecisionRepository.save(any(ProductionQualityDecision.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static ProductionExecution report(WorkOrderOperation operation, String good, Instant endedAt) {
        return ProductionExecution.builder()
                .productionExecutionId(UUID.randomUUID())
                .code("PE-" + good)
                .operation(operation)
                .goodQuantity(new BigDecimal(good))
                .actualEndedAt(endedAt)
                .build();
    }

    private static KeyedQuantityProjection claimed(UUID executionId, String quantity) {
        return new KeyedQuantityProjection() {
            @Override public UUID getRefId() { return executionId; }
            @Override public BigDecimal getQuantity() { return new BigDecimal(quantity); }
        };
    }

    @SuppressWarnings("unchecked")
    private List<ProductionReceiptContribution> savedContributions() {
        ArgumentCaptor<List<ProductionReceiptContribution>> captor = ArgumentCaptor.forClass(List.class);
        verify(contributionRepository).saveAll(captor.capture());
        return captor.getValue();
    }

    private static ProductionReceiptVersionRequest versions() {
        return new ProductionReceiptVersionRequest(0L, 0L);
    }

    private void stubOutputWarehouse(WorkOrder workOrder) {
        when(organizationLookupService.getActiveWarehouseInPlant(
                workOrder.getOutputWarehouse().getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(workOrder.getOutputWarehouse());
    }

    /**
     * The receipt candidates screen (spec §6.2, invariant B76). What the <em>filtering</em> does is
     * JPQL and lives in {@code WorkOrderRepositoryIT} (rule R7); what is asserted here is the Java
     * half — that {@code COMPLETED} is in the status set the query is asked for.
     *
     * <p>🔴 That status is the whole point of B76 and the thing debt #25 (D11) was: the shop floor
     * being done does not mean the goods reached the racks, so the last receipt of every work order
     * is made against a {@code COMPLETED} one.
     */
    @Test
    void listCandidates_asksForCompletedWorkOrdersToo_unlikeTheExecutionCandidates() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.COMPLETED, new BigDecimal("10"));
        UUID plantId = workOrder.getPlant().getPlantId();
        when(workOrderRepository.findReceiptCandidates(eq(plantId), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(workOrder)));
        when(receiptRepository.sumOpenQuantityByWorkOrderIds(any())).thenReturn(List.of());

        var page = service.listCandidates(plantId, null, null, PageRequest.of(0, 20));

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).workOrderId()).isEqualTo(workOrder.getWorkOrderId());
        assertThat(page.content().get(0).uom()).isEqualTo("EA");
        assertThat(page.content().get(0).outputTrackingMethod()).isEqualTo("NON_TRACKED");

        ArgumentCaptor<Collection<WorkOrderStatus>> statuses = ArgumentCaptor.forClass(Collection.class);
        verify(workOrderRepository).findReceiptCandidates(eq(plantId), statuses.capture(), any(), any(), any());
        assertThat(statuses.getValue()).containsExactlyInAnyOrder(
                WorkOrderStatus.RELEASED, WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.COMPLETED);
    }

    /**
     * The number on the row must be the one {@code postNew} will actually accept — i.e. already net
     * of receipts still open (B16). {@code availableToReceipt()} alone does not deduct them, so a
     * mapper working off the entity by itself would advertise 10 where only 4 can be claimed.
     *
     * <p>The deduction is fetched once for the whole page (rule C15), never per row.
     */
    @Test
    void listCandidates_reportsTheCeilingNetOfOpenReceipts_inOneBatchQuery() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        UUID plantId = workOrder.getPlant().getPlantId();
        when(workOrderRepository.findReceiptCandidates(eq(plantId), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(workOrder)));
        when(receiptRepository.sumOpenQuantityByWorkOrderIds(any()))
                .thenReturn(List.of(openQuantity(workOrder.getWorkOrderId(), new BigDecimal("6"))));

        var row = service.listCandidates(plantId, null, null, PageRequest.of(0, 20)).content().get(0);

        assertThat(row.actualGoodQuantity()).isEqualByComparingTo("10");
        assertThat(row.receiptedQuantity()).isEqualByComparingTo("0");
        assertThat(row.availableToReceipt()).isEqualByComparingTo("4");
        verify(receiptRepository, times(1)).sumOpenQuantityByWorkOrderIds(any());
    }

    private OpenReceiptQuantityProjection openQuantity(UUID workOrderId, BigDecimal quantity) {
        return new OpenReceiptQuantityProjection() {
            @Override public UUID getWorkOrderId() { return workOrderId; }
            @Override public BigDecimal getOpenQuantity() { return quantity; }
        };
    }

    @Test
    void post_shouldCreateDraftReceipt_withoutInventoryMovement() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-RECEIPT")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(Optional.of(workOrder));
        when(organizationLookupService.getActiveWarehouseInPlant(warehouse.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(warehouse);
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(BigDecimal.ZERO);
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.post(workOrder.getWorkOrderId(), receiptRequest(warehouse, new BigDecimal("10")), "KEY-RECEIPT");

        ArgumentCaptor<ProductionReceipt> captor = ArgumentCaptor.forClass(ProductionReceipt.class);
        verify(receiptRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(ProductionReceiptStatus.DRAFT);
        assertThat(captor.getValue().getSubmittedAt()).isNull();
        assertThat(captor.getValue().getLines().get(0).getStockMovement()).isNull();
        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("0");
        assertThat(workOrder.getStatus()).isEqualTo(WorkOrderStatus.IN_PROGRESS);
        verifyNoInteractions(movementService, wipTransactionService);
    }

    @Test
    void post_lotTrackedOutputWithoutLot_shouldThrowLotRequired() {
        // Spec §6.3: a lot-tracked output can never leave HOLD without a lot, so refuse at create
        // time instead of failing at approval.
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-NOLOT")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(Optional.of(workOrder));
        when(organizationLookupService.getActiveWarehouseInPlant(warehouse.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(warehouse);
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(BigDecimal.ZERO);

        UUID workOrderId = workOrder.getWorkOrderId();
        ProductionReceiptPostRequest request = receiptRequest(warehouse, new BigDecimal("10"));

        assertThatThrownBy(() -> service.post(workOrderId, request, "KEY-NOLOT"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(ValidationErrorCode.LOT_REQUIRED));

        verify(receiptRepository, never()).saveAndFlush(any());
        verifyNoInteractions(movementService, wipTransactionService);
    }

    // ── Serial-tracked output (P5) ──────────────────────────────────────────

    @Test
    void post_serialTrackedOutputWithoutSerial_shouldThrowSerialRequired() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        workOrder.getProductItem().setSerialTracked(true);
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-NOSERIAL")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(Optional.of(workOrder));
        when(organizationLookupService.getActiveWarehouseInPlant(warehouse.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(warehouse);
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(BigDecimal.ZERO);

        UUID workOrderId = workOrder.getWorkOrderId();
        ProductionReceiptPostRequest request = receiptRequest(warehouse, BigDecimal.ONE);

        assertThatThrownBy(() -> service.post(workOrderId, request, "KEY-NOSERIAL"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(ValidationErrorCode.SERIAL_REQUIRED));

        verify(receiptRepository, never()).saveAndFlush(any());
        verifyNoInteractions(movementService, wipTransactionService);
    }

    @Test
    void post_serialTrackedOutputWithQuantityOtherThanOne_shouldThrowOperationNotAllowed() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        workOrder.getProductItem().setSerialTracked(true);
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-SN-QTY")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(Optional.of(workOrder));
        when(organizationLookupService.getActiveWarehouseInPlant(warehouse.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(warehouse);
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(BigDecimal.ZERO);

        UUID workOrderId = workOrder.getWorkOrderId();
        ProductionReceiptPostRequest request = serialReceiptRequest(warehouse, new BigDecimal("2"), "SN-1");

        assertThatThrownBy(() -> service.post(workOrderId, request, "KEY-SN-QTY"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.OPERATION_NOT_ALLOWED));

        verify(receiptRepository, never()).saveAndFlush(any());
        verifyNoInteractions(movementService, wipTransactionService);
    }

    @Test
    void post_serialTrackedOutputWithSerial_setsRequestedSerialCodeOnTheLine() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        workOrder.getProductItem().setSerialTracked(true);
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-SN-OK")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(Optional.of(workOrder));
        when(organizationLookupService.getActiveWarehouseInPlant(warehouse.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(warehouse);
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(BigDecimal.ZERO);
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.post(workOrder.getWorkOrderId(), serialReceiptRequest(warehouse, BigDecimal.ONE, "SN-1"), "KEY-SN-OK");

        ArgumentCaptor<ProductionReceipt> captor = ArgumentCaptor.forClass(ProductionReceipt.class);
        verify(receiptRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getLines().get(0).getRequestedSerialCode()).isEqualTo("SN-1");
        verifyNoInteractions(movementService);
    }

    @Test
    void approve_serialTrackedOutput_createsSerialAndSetsItOnTheLine() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, BigDecimal.ONE);
        workOrder.getProductItem().setSerialTracked(true);
        Warehouse warehouse = workOrder.getOutputWarehouse();
        ProductionReceipt receipt = receiptWithSerial(workOrder, warehouse, BigDecimal.ONE,
                ProductionReceiptStatus.PENDING_APPROVAL, "SN-2");
        SerialNumber serial = SerialNumber.builder()
                .serialId(UUID.randomUUID())
                .item(workOrder.getProductItem())
                .serialCode("SN-2")
                .status(SerialStatus.AVAILABLE)
                .build();
        StockMovement movement = StockMovement.builder()
                .movementId(UUID.randomUUID())
                .item(workOrder.getProductItem())
                .warehouse(warehouse)
                .serial(serial)
                .movementType(MovementType.RECEIVE)
                .direction(MovementDirection.IN)
                .quantity(BigDecimal.ONE)
                .idempotencyKey("KEY")
                .createdAt(Instant.now())
                .build();

        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(movementService.receive(any(InventoryReceiveCommand.class),
                eq(receipt.getIdempotencyKey() + ":approve:L1"), eq(LotStatus.HOLD), eq(false)))
                .thenReturn(new InventoryMovementResult(movement, true));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        stubOutputWarehouse(workOrder);

        service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        ArgumentCaptor<InventoryReceiveCommand> commandCaptor = ArgumentCaptor.forClass(InventoryReceiveCommand.class);
        verify(movementService).receive(commandCaptor.capture(), anyString(), eq(LotStatus.HOLD), eq(false));
        assertThat(commandCaptor.getValue().serialCode()).isEqualTo("SN-2");
        assertThat(receipt.getLines().get(0).getSerial()).isSameAs(serial);
        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("1");
    }

    // ── QC disposition on serial-tracked output (P5) ────────────────────────

    @Test
    void qcDisposition_available_onSerialTrackedOutput_fulfilsAndMarksSerialAvailable() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, BigDecimal.ONE);
        workOrder.getProductItem().setSerialTracked(true);
        SerialNumber serial = SerialNumber.builder()
                .serialId(UUID.randomUUID())
                .item(workOrder.getProductItem())
                .serialCode("SN-3")
                .status(SerialStatus.AVAILABLE)
                .build();
        ProductionReceipt receipt = receiptWithApprovedSerial(workOrder, workOrder.getOutputWarehouse(),
                BigDecimal.ONE, serial);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, "Passed"));

        assertThat(serial.getStatus()).isEqualTo(SerialStatus.AVAILABLE);
        verify(allocationService).fulfill(same(workOrder), argThat(quantity ->
                quantity.compareTo(BigDecimal.ONE) == 0));
        verify(movementService, never()).adjust(any(), anyString());
        verify(movementService, never()).changeLotStatus(any(), anyString());
        verifyNoInteractions(dispositionRepository);
    }

    @Test
    void qcDisposition_rejected_onSerialTrackedOutput_withdrawsAndMarksSerialRejected() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, BigDecimal.ONE);
        workOrder.getProductItem().setSerialTracked(true);
        SerialNumber serial = SerialNumber.builder()
                .serialId(UUID.randomUUID())
                .item(workOrder.getProductItem())
                .serialCode("SN-4")
                .status(SerialStatus.AVAILABLE)
                .build();
        Warehouse warehouse = workOrder.getOutputWarehouse();
        ProductionReceipt receipt = receiptWithApprovedSerial(workOrder, warehouse, BigDecimal.ONE, serial);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.REJECTED, "Damaged"));

        assertThat(serial.getStatus()).isEqualTo(SerialStatus.REJECTED);
        ArgumentCaptor<InventoryAdjustCommand> commandCaptor = ArgumentCaptor.forClass(InventoryAdjustCommand.class);
        verify(movementService).adjust(commandCaptor.capture(),
                eq(receipt.getIdempotencyKey() + ":qc-reject:L1"));
        assertThat(commandCaptor.getValue().serialId()).isEqualTo(serial.getSerialId());
        assertThat(commandCaptor.getValue().quantityDelta()).isEqualByComparingTo("-1");
        verifyNoInteractions(allocationService, dispositionRepository);
    }

    @Test
    void submit_draftReceipt_movesToPendingApproval_withoutInventoryImpact() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("10"), ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.submit(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.PENDING_APPROVAL);
        assertThat(receipt.getSubmittedAt()).isNotNull();
        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("0");
        verifyNoInteractions(movementService, wipTransactionService);
    }

    @Test
    void submit_alreadySubmittedReceipt_shouldThrowStateConflict() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("10"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();

        assertThatThrownBy(() -> service.submit(workOrderId, receiptId, versions(), null))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verify(receiptRepository, never()).saveAndFlush(any());
        verifyNoInteractions(movementService, wipTransactionService);
    }

    @Test
    void post_onBlockedWorkOrder_shouldThrow() {
        // B13: a BLOCKED work order must not be able to submit a production receipt.
        WorkOrder workOrder = workOrder(WorkOrderStatus.BLOCKED, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-BLOCKED")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(Optional.of(workOrder));

        UUID workOrderId = workOrder.getWorkOrderId();
        ProductionReceiptPostRequest request = receiptRequest(warehouse, new BigDecimal("5"));

        assertThatThrownBy(() -> service.post(workOrderId, request, "KEY-BLOCKED"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService, wipTransactionService);
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    /**
     * Debt #25, fixed in D11. B53 completes the work order the instant cumulative good reaches the
     * plan, but {@code completedQuantity} — what has actually been warehoused — lags behind it, so
     * gating receipts on {@code canExecute()} stranded the last receipt of every work order planned
     * for exactly the quantity that had to be received. {@code COMPLETED} says the shop floor is
     * finished, not that the goods are in the racks (B13, split a second time).
     */
    @Test
    void post_onCompletedWorkOrder_receiptsTheOutputThatIsNotWarehousedYet() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.COMPLETED, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-COMPLETED")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(Optional.of(workOrder));
        when(organizationLookupService.getActiveWarehouseInPlant(warehouse.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(warehouse);
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(BigDecimal.ZERO);
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.post(workOrder.getWorkOrderId(), receiptRequest(warehouse, new BigDecimal("10")), "KEY-COMPLETED");

        ArgumentCaptor<ProductionReceipt> captor = ArgumentCaptor.forClass(ProductionReceipt.class);
        verify(receiptRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(ProductionReceiptStatus.DRAFT);
        assertThat(workOrder.getStatus()).isEqualTo(WorkOrderStatus.COMPLETED);
    }

    /**
     * Nothing about D11 widens B16. The ceiling is still what the shop floor made and has not
     * warehoused yet, which is the one thing that keeps a {@code COMPLETED} work order from becoming
     * an open door — this is the gap that would open if the quantity check were ever moved behind
     * the status gate.
     */
    @Test
    void post_onCompletedWorkOrder_stillCannotExceedWhatWasProduced() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.COMPLETED, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        workOrder.setCompletedQuantity(new BigDecimal("8"));
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-COMPLETED-OVER")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(Optional.of(workOrder));
        when(organizationLookupService.getActiveWarehouseInPlant(warehouse.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(warehouse);
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(BigDecimal.ZERO);

        // 10 produced − 8 already warehoused leaves 2; asking for 3 must still fail.
        ProductionReceiptPostRequest request = receiptRequest(warehouse, new BigDecimal("3"));
        UUID workOrderId = workOrder.getWorkOrderId();

        assertThatThrownBy(() -> service.post(workOrderId, request, "KEY-COMPLETED-OVER"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.PLANNED_QUANTITY_EXCEEDED));

        verify(receiptRepository, never()).saveAndFlush(any());
        verifyNoInteractions(movementService, wipTransactionService);
    }

    /** D11 opened exactly one status. A cancelled work order is dead, and stays refused (B13). */
    @Test
    void post_onCancelledWorkOrder_shouldThrow() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.CANCELLED, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-CANCELLED")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(Optional.of(workOrder));

        UUID workOrderId = workOrder.getWorkOrderId();
        ProductionReceiptPostRequest request = receiptRequest(warehouse, new BigDecimal("5"));

        assertThatThrownBy(() -> service.post(workOrderId, request, "KEY-CANCELLED"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService, wipTransactionService);
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    /** P6: a CLOSED work order is reconciled and locked completely — no further receipt, ever. */
    @Test
    void post_onClosedWorkOrder_shouldThrow() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.CLOSED, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-CLOSED")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(Optional.of(workOrder));

        UUID workOrderId = workOrder.getWorkOrderId();
        ProductionReceiptPostRequest request = receiptRequest(warehouse, new BigDecimal("5"));

        assertThatThrownBy(() -> service.post(workOrderId, request, "KEY-CLOSED"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService, wipTransactionService);
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    /**
     * The whole receipt lifecycle had to move to the new gate, not just {@code post}: leaving
     * {@code submit} or {@code approve} on {@code canExecute()} would let a draft be created on a
     * {@code COMPLETED} work order and then never be warehoused — the same bug, one step later.
     */
    @Test
    void submit_onCompletedWorkOrder_isAllowed() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.COMPLETED, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("10"), ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.submit(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.PENDING_APPROVAL);
        verifyNoInteractions(movementService, wipTransactionService);
    }

    @Test
    void approve_onCompletedWorkOrder_warehousesTheOutputAndRaisesCompletedQuantity() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.COMPLETED, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        ProductionReceipt receipt = pendingReceipt(workOrder, warehouse, new BigDecimal("10"));
        StockMovement movement = movement(workOrder.getProductItem(), warehouse);

        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(movementService.receive(any(InventoryReceiveCommand.class), anyString(), eq(LotStatus.HOLD), eq(false)))
                .thenReturn(new InventoryMovementResult(movement, true));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        stubOutputWarehouse(workOrder);

        service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        verify(movementService).receive(any(InventoryReceiveCommand.class), anyString(), eq(LotStatus.HOLD), eq(false));
        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.APPROVED);
        // This is the number debt #25 could never reach: everything produced is now warehoused.
        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("10");
        assertThat(workOrder.getStatus()).isEqualTo(WorkOrderStatus.COMPLETED);
        verify(wipTransactionService).recordOutputReceipted(eq(workOrder), eq(new BigDecimal("10")), any());
    }

    @Test
    void post_idempotency_sameKeyTwice_returnsExistingPendingReceipt() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt existing = ProductionReceipt.builder()
                .receiptId(UUID.randomUUID())
                .workOrder(workOrder)
                .status(ProductionReceiptStatus.PENDING_APPROVAL)
                .idempotencyKey("KEY-IDEM")
                .lines(new ArrayList<>())
                .build();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-IDEM")).thenReturn(Optional.of(existing));

        service.post(workOrder.getWorkOrderId(), receiptRequest(workOrder.getOutputWarehouse(), new BigDecimal("10")), "KEY-IDEM");

        verify(receiptRepository, never()).saveAndFlush(any());
        verifyNoInteractions(movementService, workOrderRepository);
    }

    @Test
    void post_exceedProducedGoodIncludingOpenReceipts_shouldThrow() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-PENDING")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(Optional.of(workOrder));
        when(organizationLookupService.getActiveWarehouseInPlant(warehouse.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(warehouse);
        // 7 already claimed by open receipts, so only 3 of the 10 produced remain (B16 after F5).
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(new BigDecimal("7"));

        ProductionReceiptPostRequest request = receiptRequest(warehouse, new BigDecimal("4"));
        UUID workOrderId = workOrder.getWorkOrderId();

        assertThatThrownBy(() -> service.post(workOrderId, request, "KEY-PENDING"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.PLANNED_QUANTITY_EXCEEDED));

        verifyNoInteractions(movementService);
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    @Test
    void post_overProducedGoodQuantity_failsBeforeMovement() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        when(receiptRepository.findWithLinesByIdempotencyKey("KEY-OVER")).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(Optional.of(workOrder));
        when(organizationLookupService.getActiveWarehouseInPlant(warehouse.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(warehouse);
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId()))
                .thenReturn(BigDecimal.ZERO);

        ProductionReceiptPostRequest request = receiptRequest(warehouse, new BigDecimal("11"));
        UUID workOrderId = workOrder.getWorkOrderId();

        assertThatThrownBy(() -> service.post(workOrderId, request, "KEY-OVER"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.PLANNED_QUANTITY_EXCEEDED));

        verify(movementService, never()).receive(any(), anyString(), any());
    }

    @Test
    void approve_shouldCreateReceiveMovementWithHoldLot_withoutCompletingWorkOrder() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        ProductionReceipt receipt = pendingReceipt(workOrder, warehouse, new BigDecimal("10"));
        StockMovement movement = movement(workOrder.getProductItem(), warehouse);

        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(movementService.receive(any(InventoryReceiveCommand.class),
                eq(receipt.getIdempotencyKey() + ":approve:L1"), eq(LotStatus.HOLD), eq(false)))
                .thenReturn(new InventoryMovementResult(movement, true));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        stubOutputWarehouse(workOrder);

        service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        verify(movementService).receive(any(InventoryReceiveCommand.class),
                eq(receipt.getIdempotencyKey() + ":approve:L1"), eq(LotStatus.HOLD), eq(false));
        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.APPROVED);
        assertThat(receipt.getApprovedAt()).isNotNull();
        assertThat(receipt.getLines().get(0).getStockMovement()).isSameAs(movement);
        // B17 after F5: approval records that output was warehoused. Completion belongs to
        // Production Execution alone, so the status must NOT move even at full quantity.
        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("10");
        assertThat(workOrder.getStatus()).isEqualTo(WorkOrderStatus.IN_PROGRESS);
        verify(wipTransactionService).recordOutputReceipted(eq(workOrder), eq(new BigDecimal("10")), any());
        // F6: approval is not a fulfilment trigger either — the goods are still on HOLD and cannot
        // ship. Only a QC disposition of AVAILABLE moves a sales order (spec §7.1).
        verifyNoInteractions(allocationService);
    }

    @Test
    void approve_partialQuantity_shouldNotCompleteWorkOrder() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        ProductionReceipt receipt = pendingReceipt(workOrder, warehouse, new BigDecimal("4"));
        StockMovement movement = movement(workOrder.getProductItem(), warehouse);

        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(movementService.receive(any(InventoryReceiveCommand.class), anyString(), eq(LotStatus.HOLD), eq(false)))
                .thenReturn(new InventoryMovementResult(movement, true));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        stubOutputWarehouse(workOrder);

        service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("4");
        assertThat(workOrder.getStatus()).isEqualTo(WorkOrderStatus.IN_PROGRESS);
    }

    @Test
    void approve_alreadyApproved_shouldThrowStateConflict() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("10"));
        receipt.setStatus(ProductionReceiptStatus.APPROVED);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();

        assertThatThrownBy(() -> service.approve(workOrderId, receiptId, versions(), null))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService, wipTransactionService);
    }

    @Test
    void approve_draftReceipt_shouldThrowStateConflict() {
        // A DRAFT must go through submit first — approving it would skip the hand-off entirely.
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("10"), ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();

        assertThatThrownBy(() -> service.approve(workOrderId, receiptId, versions(), null))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService, wipTransactionService);
    }

    @Test
    void approve_receiptOfAnotherWorkOrder_shouldThrow() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("10"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID otherWorkOrderId = UUID.randomUUID();
        UUID receiptId = receipt.getReceiptId();

        assertThatThrownBy(() -> service.approve(otherWorkOrderId, receiptId, versions(), null))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService);
    }

    @Test
    void reject_pendingReceipt_shouldRejectWithoutInventoryImpact() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("10"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.reject(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptReasonRequest(0L, 0L, " Quality failed "), null);

        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.REJECTED);
        assertThat(receipt.getRejectReason()).isEqualTo("Quality failed");
        assertThat(receipt.getRejectedAt()).isNotNull();
        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("0");
        verifyNoInteractions(movementService, wipTransactionService);
    }

    @Test
    void reject_blankReason_shouldThrow() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("10"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();
        ProductionReceiptReasonRequest request = new ProductionReceiptReasonRequest(0L, 0L, "   ");

        assertThatThrownBy(() -> service.reject(workOrderId, receiptId, request, null))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(ValidationErrorCode.APPROVAL_REASON_REQUIRED));

        verify(receiptRepository, never()).saveAndFlush(any());
    }

    // ── QC disposition (spec §6.1) ─────────────────────────────────────────

    @Test
    void qcDisposition_available_releasesLotAndRecordsDecision() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot lot = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("10"), ProductionReceiptStatus.APPROVED, lot);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, " Passed visual "));

        ArgumentCaptor<LotStatusChangeCommand> commandCaptor =
                ArgumentCaptor.forClass(LotStatusChangeCommand.class);
        verify(movementService).changeLotStatus(commandCaptor.capture(),
                eq(receipt.getIdempotencyKey() + ":qc:L1"));
        assertThat(commandCaptor.getValue().newStatus()).isEqualTo(LotStatus.AVAILABLE);
        assertThat(commandCaptor.getValue().lotId()).isEqualTo(lot.getLotId());
        assertThat(commandCaptor.getValue().quantity()).isEqualByComparingTo("10");

        ArgumentCaptor<QualityDisposition> dispositionCaptor =
                ArgumentCaptor.forClass(QualityDisposition.class);
        verify(dispositionRepository).save(dispositionCaptor.capture());
        assertThat(dispositionCaptor.getValue().getResult()).isEqualTo(QualityDispositionResult.AVAILABLE);
        assertThat(dispositionCaptor.getValue().getReason()).isEqualTo("Passed visual");
        assertThat(dispositionCaptor.getValue().getLot()).isSameAs(lot);

        // The receipt stays APPROVED: QC rules on the lot, it never un-does received stock.
        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.APPROVED);
        assertThat(receipt.getQcResult()).isEqualTo(QualityDispositionResult.AVAILABLE);
        assertThat(receipt.getQcAt()).isNotNull();
        verifyNoInteractions(wipTransactionService);
    }

    @Test
    void qcDisposition_rejected_sendsLotToRejectedWithoutTouchingWorkOrder() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot lot = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("10"), ProductionReceiptStatus.APPROVED, lot);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.REJECTED, "Failed hardness"));

        ArgumentCaptor<LotStatusChangeCommand> commandCaptor =
                ArgumentCaptor.forClass(LotStatusChangeCommand.class);
        verify(movementService).changeLotStatus(commandCaptor.capture(), anyString());
        assertThat(commandCaptor.getValue().newStatus()).isEqualTo(LotStatus.REJECTED);
        assertThat(receipt.getQcResult()).isEqualTo(QualityDispositionResult.REJECTED);
        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("0");
        verify(movementService, never()).receive(any(), anyString(), any());
    }

    /**
     * Spec §7.1 / invariant B62: releasing the lot to AVAILABLE is the one and only trigger that
     * turns produced goods into fulfilled sales order quantity.
     */
    @Test
    void qcDisposition_available_fulfilsTheAllocatedSalesOrderQuantity() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot lot = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("7"), ProductionReceiptStatus.APPROVED, lot);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, "Passed"));

        // The quantity handed over is what QC just released, not the work order's planned or
        // completed quantity (CLAUDE.md §0.5 — those three columns mean different things).
        verify(allocationService).fulfill(same(workOrder), argThat(quantity ->
                quantity.compareTo(new BigDecimal("7")) == 0));
    }

    /**
     * Rule R5: the REJECTED branch must prove it never reaches fulfilment. Rejected output stays on
     * hand but unusable — a customer order it cannot ship against must not move.
     */
    @Test
    void qcDisposition_rejected_neverReachesFulfilment() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot lot = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("7"), ProductionReceiptStatus.APPROVED, lot);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.REJECTED, "Failed hardness"));

        verifyNoInteractions(allocationService);
    }

    @Test
    void qcDisposition_onPendingApprovalReceipt_shouldThrowStateConflict() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot lot = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("10"), ProductionReceiptStatus.PENDING_APPROVAL, lot);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();
        ProductionReceiptQcDispositionRequest request =
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, "Passed");

        assertThatThrownBy(() -> service.qcDisposition(workOrderId, receiptId, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService, dispositionRepository);
    }

    @Test
    void qcDisposition_blankReason_shouldThrowApprovalReasonRequired() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot lot = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("10"), ProductionReceiptStatus.APPROVED, lot);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();
        ProductionReceiptQcDispositionRequest request =
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, "   ");

        assertThatThrownBy(() -> service.qcDisposition(workOrderId, receiptId, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(ValidationErrorCode.APPROVAL_REASON_REQUIRED));

        assertThat(lot.getStatus()).isEqualTo(LotStatus.HOLD);
        verifyNoInteractions(movementService, dispositionRepository);
    }

    @Test
    void qcDisposition_twice_shouldThrowStateConflict() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot lot = lot(workOrder.getProductItem(), LotStatus.AVAILABLE);
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("10"), ProductionReceiptStatus.APPROVED, lot);
        // G9c: "already judged" is nothing pending on the line (V85 backfills the totals of every old verdict).
        receipt.getLines().get(0).recordQualityDecision(new BigDecimal("10"), BigDecimal.ZERO);
        receipt.recordQcDecision(QualityDispositionResult.AVAILABLE, "Passed", Instant.now(), null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();
        ProductionReceiptQcDispositionRequest request =
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.REJECTED, "Changed my mind");

        assertThatThrownBy(() -> service.qcDisposition(workOrderId, receiptId, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService, dispositionRepository);
    }

    // ── QC disposition on output that is not lot-tracked (D5, debt #17) ────

    /**
     * Replaces {@code qcDisposition_nonLotTrackedOutput_shouldThrowStateConflict} (R10: the old case
     * asserted exactly the behaviour D5 removes, so it is rewritten rather than deleted). Before D5
     * this receipt was refused with {@code STATE_CONFLICT}, which left every non-lot-tracked finished
     * good stranded: allocations existed but nothing could ever fulfil them.
     */
    @Test
    void qcDisposition_available_onOutputWithoutALot_releasesQualityHoldAndFulfils() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("6"), ProductionReceiptStatus.APPROVED, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, " Passed visual "));

        // The trap this test exists for: dispositionedQuantity used to be summed from lot lines only,
        // so a receipt without a lot would hand fulfilment a silent zero. Assert the real number.
        verify(allocationService).fulfill(same(workOrder), argThat(quantity ->
                quantity.compareTo(new BigDecimal("6")) == 0));
        verify(movementService).releaseQualityHold(
                workOrder.getProductItem().getItemId(),
                workOrder.getOutputWarehouse().getWarehouseId(),
                new BigDecimal("6"));
        // No lot exists, so there is no lot status to change and no per-lot audit row to write
        // (decision A2: quality_dispositions is one row per lot by definition).
        verify(movementService, never()).changeLotStatus(any(), anyString());
        // On-hand does not move; AVAILABLE releases only the explicit non-lot quality hold.
        verify(movementService, never()).adjust(any(), anyString());
        verifyNoInteractions(dispositionRepository, wipTransactionService);

        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.APPROVED);
        assertThat(receipt.getQcResult()).isEqualTo(QualityDispositionResult.AVAILABLE);
        assertThat(receipt.getQcReason()).isEqualTo("Passed visual");
        assertThat(receipt.getQcAt()).isNotNull();
    }

    /**
     * Defective output that is not lot-tracked stays on hand and quality-held. It never becomes
     * reservable and is not silently erased from inventory history.
     */
    @Test
    void qcDisposition_rejected_onOutputWithoutALot_keepsQualityHoldAndNeverFulfils() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        Warehouse warehouse = workOrder.getOutputWarehouse();
        ProductionReceipt receipt = receipt(workOrder, warehouse,
                new BigDecimal("6"), ProductionReceiptStatus.APPROVED, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.REJECTED, "Failed hardness"));

        verify(movementService, never()).changeLotStatus(any(), anyString());
        verify(movementService, never()).releaseQualityHold(any(), any(), any());
        verify(movementService, never()).adjust(any(), anyString());
        assertThat(receipt.getQcResult()).isEqualTo(QualityDispositionResult.REJECTED);
        // B62 still holds on the new path: rejected output never reaches a sales order.
        verifyNoInteractions(allocationService, dispositionRepository);
    }

    /** B38 is not relaxed on the new path: a receipt still has to be APPROVED to be judged. */
    @Test
    void qcDisposition_onOutputWithoutALot_stillRequiresAnApprovedReceipt() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("6"), ProductionReceiptStatus.PENDING_APPROVAL, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();
        ProductionReceiptQcDispositionRequest request =
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, "Passed");

        assertThatThrownBy(() -> service.qcDisposition(workOrderId, receiptId, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService, allocationService);
    }

    /** B38 is not relaxed on the new path: one verdict per receipt, so fulfilment cannot double-count. */
    @Test
    void qcDisposition_onOutputWithoutALot_stillRefusesASecondVerdict() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("6"), ProductionReceiptStatus.APPROVED, null);
        receipt.getLines().get(0).recordQualityDecision(new BigDecimal("6"), BigDecimal.ZERO);
        receipt.recordQcDecision(QualityDispositionResult.AVAILABLE, "Passed", Instant.now(), null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();
        ProductionReceiptQcDispositionRequest request =
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, "Passed again");

        assertThatThrownBy(() -> service.qcDisposition(workOrderId, receiptId, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.STATE_CONFLICT));

        verifyNoInteractions(movementService, allocationService);
    }

    /** B38 is not relaxed on the new path: a verdict without a reason is not auditable. */
    @Test
    void qcDisposition_onOutputWithoutALot_stillRequiresAReason() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("6"), ProductionReceiptStatus.APPROVED, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();
        ProductionReceiptQcDispositionRequest request =
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.REJECTED, "   ");

        assertThatThrownBy(() -> service.qcDisposition(workOrderId, receiptId, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(ValidationErrorCode.APPROVAL_REASON_REQUIRED));

        assertThat(receipt.getQcResult()).isNull();
        verifyNoInteractions(movementService, allocationService);
    }

    @Test
    void qcDisposition_lotNoLongerOnHold_shouldThrowLotNotEligibleBeforeAnyChange() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot lot = lot(workOrder.getProductItem(), LotStatus.EXPIRED);
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(),
                new BigDecimal("10"), ProductionReceiptStatus.APPROVED, lot);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        UUID workOrderId = workOrder.getWorkOrderId();
        UUID receiptId = receipt.getReceiptId();
        ProductionReceiptQcDispositionRequest request =
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, "Passed");

        assertThatThrownBy(() -> service.qcDisposition(workOrderId, receiptId, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(BusinessErrorCode.LOT_NOT_ELIGIBLE));

        assertThat(lot.getStatus()).isEqualTo(LotStatus.EXPIRED);
        assertThat(receipt.getQcResult()).isNull();
        verifyNoInteractions(movementService, dispositionRepository);
    }

    // ---------------------------------------------------------------------------------------
    // G9a — lifecycle, versions, quota min(P, G), dates, reads (NEXT_PHASE_PLAN.md §16)
    // ---------------------------------------------------------------------------------------

    private void stubCreate(WorkOrder workOrder, String key, BigDecimal openClaims) {
        when(receiptRepository.findWithLinesByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(workOrderRepository.findWithDetailsByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(Optional.of(workOrder));
        lenient().when(organizationLookupService.getActiveWarehouseInPlant(
                workOrder.getOutputWarehouse().getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(workOrder.getOutputWarehouse());
        lenient().when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(openClaims);
    }

    private ProductionReceiptPostRequest request(Warehouse warehouse, String quantity, Long version,
                                                 LocalDate receivedOn, LocalDate expiresOn, String lotNumber) {
        return new ProductionReceiptPostRequest(warehouse.getWarehouseId(), null, lotNumber, null,
                new BigDecimal(quantity), null, null, version, receivedOn, expiresOn);
    }

    private static void assertCode(Throwable thrown, Object code) {
        assertThat(thrown).isInstanceOf(AppException.class);
        assertThat(((AppException) thrown).getErrorCode()).isEqualTo(code);
    }

    /** The ceiling is C − A − D: 10 produced, 7 already claimed ⇒ 4 is refused on its field, before any write. */
    @Test
    void post_aboveWhatIsUnclaimed_isRefusedOnTheQuantityField() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", new BigDecimal("7"));

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "4", 0L, TODAY, null, null), "K"));

        assertCode(thrown, BusinessErrorCode.PLANNED_QUANTITY_EXCEEDED);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("quantity");
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    @Test
    void post_withoutTheWorkOrderVersion_isAFieldErrorBeforeAnyWrite() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", BigDecimal.ZERO);

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "1", null, TODAY, null, null), "K"));

        assertCode(thrown, ValidationErrorCode.INVALID_INPUT);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("expectedWorkOrderVersion");
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    @Test
    void post_staleWorkOrderVersion_isConcurrentModification() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", BigDecimal.ZERO);

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "1", 7L, TODAY, null, null), "K"));

        assertCode(thrown, BusinessErrorCode.CONCURRENT_MODIFICATION);
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    @Test
    void post_withoutReceivedOn_isAFieldError() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", BigDecimal.ZERO);

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "1", 0L, null, null, null), "K"));

        assertCode(thrown, ValidationErrorCode.INVALID_INPUT);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("receivedOn");
    }

    @Test
    void post_receivedOnAfterThePlantsToday_isAFieldError() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", BigDecimal.ZERO);

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "1", 0L, TODAY.plusDays(1), null, null), "K"));

        assertCode(thrown, ValidationErrorCode.INVALID_INPUT);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("receivedOn");
    }

    @Test
    void post_expiryOnOutputThatIsNotLotTracked_isAFieldError() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", BigDecimal.ZERO);

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "1", 0L, TODAY, TODAY.plusDays(30), null), "K"));

        assertCode(thrown, ValidationErrorCode.INVALID_INPUT);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("expiresOn");
    }

    @Test
    void post_expiryNotAfterReceivedOn_isAFieldError() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        stubCreate(workOrder, "K", BigDecimal.ZERO);

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "1", 0L, TODAY, TODAY, "LOT-9"), "K"));

        assertCode(thrown, ValidationErrorCode.INVALID_INPUT);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsEntry("expiresOn", "must be after receivedOn");
    }

    /** FE R02: the destination is the work order's output warehouse, never another one of the plant. */
    @Test
    void post_toAnotherWarehouseOfThePlant_isAScopeMismatch() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        Warehouse other = warehouse(UUID.randomUUID(), workOrder.getPlant());
        stubCreate(workOrder, "K", BigDecimal.ZERO);
        when(organizationLookupService.getActiveWarehouseInPlant(other.getWarehouseId(), workOrder.getPlant().getPlantId()))
                .thenReturn(other);

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(other, "1", 0L, TODAY, null, null), "K"));

        assertCode(thrown, BusinessErrorCode.RESOURCE_SCOPE_MISMATCH);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("destinationWarehouseId");
    }

    /** FE Q8: a lot number any lot of the item already uses — whatever its case — is refused, on the field. */
    @Test
    void post_lotNumberAlreadyUsedInAnotherCase_isLotCodeAlreadyExists() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        stubCreate(workOrder, "K", BigDecimal.ZERO);
        when(itemLookupService.lotCodeExistsIgnoreCase(workOrder.getProductItem().getItemId(), "lot-9")).thenReturn(true);

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "1", 0L, TODAY, null, " lot-9 "), "K"));

        assertCode(thrown, BusinessErrorCode.LOT_CODE_ALREADY_EXISTS);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("lotNumber");
    }

    /** FE Q12: a new receipt claims output of the work order, so the work order's version moves on — written once. */
    @Test
    void post_writesTheReceiptAndTheTouchedWorkOrder() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        stubCreate(workOrder, "K", BigDecimal.ZERO);
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "4", 0L, TODAY.minusDays(1), TODAY.plusDays(90), "LOT-9"), "K");

        assertThat(workOrder.getUpdatedAt()).isNotNull();
        verify(workOrderRepository).saveAndFlush(workOrder);
        assertThat(response.receivedOn()).isEqualTo(TODAY.minusDays(1));
        assertThat(response.expiresOn()).isEqualTo(TODAY.plusDays(90));
        assertThat(response.status()).isEqualTo("DRAFT");
    }

    @Test
    void update_byAnotherUser_isRefused() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        receipt.setCreatedBy(UUID.randomUUID());
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.update(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptUpdateRequest(0L, 0L, new BigDecimal("5"), null, TODAY, null, null), null));

        assertCode(thrown, AuthErrorCode.ACCESS_DENIED);
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    /** FE R04: editing gives the draft's own claim back first — 4 claimed of 10 ⇒ it may grow to 10, not to 11. */
    @Test
    void update_quotaExcludesTheDraftsOwnClaim() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(new BigDecimal("4"));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Throwable tooMuch = catchThrowable(() -> service.update(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptUpdateRequest(0L, 0L, new BigDecimal("11"), null, TODAY, null, null), null));
        assertCode(tooMuch, BusinessErrorCode.PLANNED_QUANTITY_EXCEEDED);

        service.update(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptUpdateRequest(0L, 0L, new BigDecimal("10"), null, TODAY.minusDays(2), null, " edited "),
                null);
        assertThat(receipt.getLines().get(0).getQuantity()).isEqualByComparingTo("10");
        assertThat(receipt.getReceivedOn()).isEqualTo(TODAY.minusDays(2));
        assertThat(receipt.getNote()).isEqualTo("edited");
    }

    /**
     * B112: an edit that changes only the quantity touches the line alone; the receipt must still be dirtied so its
     * version moves — the G9a smoke caught a second edit leaving it where it was.
     */
    @Test
    void update_quantityOnly_stillDirtiesTheReceipt() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(new BigDecimal("4"));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        assertThat(receipt.getUpdatedAt()).isNull();

        service.update(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptUpdateRequest(0L, 0L, new BigDecimal("5"), null, TODAY, null, null), null);

        assertThat(receipt.getUpdatedAt()).isNotNull();
    }

    @Test
    void update_pendingReceipt_isAStateConflict() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.update(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptUpdateRequest(0L, 0L, new BigDecimal("5"), null, TODAY, null, null), null));

        assertCode(thrown, BusinessErrorCode.STATE_CONFLICT);
    }

    @Test
    void submit_staleReceiptVersion_isConcurrentModificationBeforeAnyWrite() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        receipt.setVersion(3L);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.submit(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                versions(), null));

        assertCode(thrown, BusinessErrorCode.CONCURRENT_MODIFICATION);
        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.DRAFT);
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    @Test
    void submit_byAnotherUser_isRefused() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        receipt.setCreatedBy(UUID.randomUUID());
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.submit(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                versions(), null));

        assertCode(thrown, AuthErrorCode.ACCESS_DENIED);
    }

    @Test
    void withdraw_pendingReceipt_goesBackToDraftKeepingItsClaim() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.withdraw(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptReasonRequest(0L, 0L, "  wrong lot number  "), null);

        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.DRAFT);
        assertThat(receipt.isOpen()).isTrue();
        assertThat(receipt.getWithdrawReason()).isEqualTo("wrong lot number");
        assertThat(receipt.getWithdrawnBy()).isEqualTo(USER);
        verify(workOrderRepository).saveAndFlush(workOrder);
        verifyNoInteractions(movementService);
    }

    @Test
    void withdraw_withoutAReason_isApprovalReasonRequired() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.withdraw(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptReasonRequest(0L, 0L, "  "), null));

        assertCode(thrown, ValidationErrorCode.APPROVAL_REASON_REQUIRED);
    }

    @Test
    void withdraw_reasonShorterThanFive_isAFieldError() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.withdraw(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptReasonRequest(0L, 0L, "abcd"), null));

        assertCode(thrown, ValidationErrorCode.INVALID_INPUT);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("reason");
    }

    /** A cancelled receipt leaves the claim sum (B16): it is no longer open, so its output is free exactly once. */
    @Test
    void cancel_draft_isTerminalAndNoLongerOpen() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.cancel(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptReasonRequest(0L, 0L, "Entered twice"), null);

        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.CANCELLED);
        assertThat(receipt.isOpen()).isFalse();
        assertThat(receipt.getCancelReason()).isEqualTo("Entered twice");
        assertThat(receipt.getCancelledAt()).isNotNull();
        verifyNoInteractions(movementService);
    }

    @Test
    void cancel_approvedReceipt_isAStateConflict() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.APPROVED, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.cancel(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptReasonRequest(0L, 0L, "Entered twice"), null));

        assertCode(thrown, BusinessErrorCode.STATE_CONFLICT);
    }

    @Test
    void cancel_byAnotherUser_isRefused() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        receipt.setCreatedBy(UUID.randomUUID());
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.cancel(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptReasonRequest(0L, 0L, "Entered twice"), null));

        assertCode(thrown, AuthErrorCode.ACCESS_DENIED);
    }

    /** FE R08: approval re-checks A + q ≤ min(P, G) against the current work order, before any stock moves. */
    @Test
    void approve_overTheCurrentCap_isRefusedBeforeAnyMovement() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        workOrder.setActualGoodQuantity(new BigDecimal("8"));
        workOrder.setCompletedQuantity(new BigDecimal("5"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        receipt.setCreatedBy(UUID.randomUUID()); // FX-1215: approved by someone other than its requester
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        stubOutputWarehouse(workOrder);

        Throwable thrown = catchThrowable(() -> service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                versions(), null));

        assertCode(thrown, BusinessErrorCode.PLANNED_QUANTITY_EXCEEDED);
        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("5");
        verifyNoInteractions(movementService, wipTransactionService);
    }

    /** FE Q23: the lot expires at the start of expiresOn in the plant's time zone. */
    @Test
    void approve_passesTheExpiryAsTheStartOfThePlantDay() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        receipt.setCreatedBy(UUID.randomUUID()); // FX-1215: approved by someone other than its requester
        receipt.getLines().get(0).setRequestedLotCode("LOT-9");
        receipt.setExpiresOn(TODAY.plusDays(30));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        stubOutputWarehouse(workOrder);
        when(movementService.receive(any(), any(), any(), anyBoolean()))
                .thenReturn(new InventoryMovementResult(movement(workOrder.getProductItem(), workOrder.getOutputWarehouse()), true));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        ArgumentCaptor<InventoryReceiveCommand> command = ArgumentCaptor.forClass(InventoryReceiveCommand.class);
        verify(movementService).receive(command.capture(), any(), eq(LotStatus.HOLD), eq(false));
        assertThat(command.getValue().expiresAt())
                .isEqualTo(TODAY.plusDays(30).atStartOfDay(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant());
    }

    /** A date that was fine when saved but has passed since is a 409 at approval, not a 400. */
    @Test
    void approve_expiredSinceTheDraftWasSaved_isLotNotEligible() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        receipt.setCreatedBy(UUID.randomUUID()); // FX-1215: approved by someone other than its requester
        receipt.getLines().get(0).setRequestedLotCode("LOT-9");
        receipt.setReceivedOn(TODAY.minusDays(10));
        receipt.setExpiresOn(TODAY);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                versions(), null));

        assertCode(thrown, BusinessErrorCode.LOT_NOT_ELIGIBLE);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("expiresOn");
        verifyNoInteractions(movementService);
    }

    /**
     * The +2 version trap of G8b: every change to the work order happens before the movements can flush it, so
     * completedQuantity is already raised when the RECEIVE runs.
     */
    @Test
    void approve_raisesCompletedQuantityBeforeTheMovementCanFlushTheWorkOrder() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        receipt.setCreatedBy(UUID.randomUUID()); // FX-1215: approved by someone other than its requester
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        stubOutputWarehouse(workOrder);
        List<BigDecimal> completedAtReceive = new ArrayList<>();
        when(movementService.receive(any(), any(), any(), anyBoolean())).thenAnswer(invocation -> {
            completedAtReceive.add(workOrder.getCompletedQuantity());
            return new InventoryMovementResult(movement(workOrder.getProductItem(), workOrder.getOutputWarehouse()), true);
        });
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        assertThat(completedAtReceive).singleElement().satisfies(value -> assertThat(value).isEqualByComparingTo("4"));
    }

    /** CLAUDE.md §0.51 #3: what a command answers must be what a later read returns — microseconds, like Postgres. */
    @Test
    void lifecycleInstants_areCutToMicroseconds() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        receipt.setCreatedBy(UUID.randomUUID()); // FX-1215: approved by someone other than its requester
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        stubOutputWarehouse(workOrder);
        when(movementService.receive(any(), any(), any(), anyBoolean()))
                .thenReturn(new InventoryMovementResult(movement(workOrder.getProductItem(), workOrder.getOutputWarehouse()), true));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        assertThat(receipt.getApprovedAt().getNano() % 1000).isZero();
        assertThat(ProductionReceipt.builder().build().getPostedAt().getNano() % 1000).isZero();
    }

    /** FX-1215 (B228): the requester cannot approve their own receipt; nothing is checked or written after that. */
    @Test
    void approve_byTheRequester_isDeniedBeforeAnyChange() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                versions(), null));

        assertCode(thrown, AuthErrorCode.ACCESS_DENIED);
        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.PENDING_APPROVAL);
        assertThat(receipt.getApprovedBy()).isNull();
        assertThat(workOrder.getCompletedQuantity()).isEqualByComparingTo("0");
        verifyNoInteractions(movementService, wipTransactionService);
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    /** FX-1215: another approver may approve, and is the one recorded. */
    @Test
    void approve_bySomeoneOtherThanTheRequester_recordsTheApprover() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        UUID requester = UUID.randomUUID();
        receipt.setCreatedBy(requester);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        stubOutputWarehouse(workOrder);
        when(movementService.receive(any(), any(), any(), anyBoolean()))
                .thenReturn(new InventoryMovementResult(movement(workOrder.getProductItem(), workOrder.getOutputWarehouse()), true));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), null);

        assertThat(receipt.getStatus()).isEqualTo(ProductionReceiptStatus.APPROVED);
        assertThat(receipt.getApprovedBy()).isEqualTo(USER).isNotEqualTo(receipt.getCreatedBy());
    }

    /** FX-1215: the requester's pending receipt offers no APPROVE even with the permission; another approver sees it. */
    @Test
    void get_pendingReceipt_offersApproveOnlyToSomeoneOtherThanTheRequester() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        lenient().when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(new BigDecimal("4"));
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_RECEIPT_MANAGE"), eq("PLANT"), any())).thenReturn(true);
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_RECEIPT_APPROVE"), eq("PLANT"), any())).thenReturn(true);

        assertThat(service.get(workOrder.getWorkOrderId(), receipt.getReceiptId()).allowedActions())
                .containsExactly("WITHDRAW", "CANCEL", "REJECT");

        receipt.setCreatedBy(UUID.randomUUID());
        assertThat(service.get(workOrder.getWorkOrderId(), receipt.getReceiptId()).allowedActions())
                .containsExactly("APPROVE", "REJECT");
    }

    /** R9: a replayed approval answers the receipt as it is now, with no second movement. */
    @Test
    void approve_replayedKey_runsNothingAgain() throws Exception {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.APPROVED, null);
        IdempotencySupport idempotencySupport = new IdempotencySupport(new ObjectMapper().findAndRegisterModules());
        String hash = idempotencySupport.payloadHash(new WorkOrderIdempotency.Fingerprint(receipt.getReceiptId(), versions()));
        when(idempotencyRecordRepository.findByIdempotencyKeyAndCommand("APPROVE-1", WorkOrderCommand.RECEIPT_APPROVE))
                .thenReturn(Optional.of(WorkOrderIdempotencyRecord.builder()
                        .idempotencyKey("APPROVE-1").command(WorkOrderCommand.RECEIPT_APPROVE)
                        .resourceId(receipt.getReceiptId()).payloadHash(hash).build()));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        var response = service.approve(workOrder.getWorkOrderId(), receipt.getReceiptId(), versions(), "APPROVE-1");

        assertThat(response.status()).isEqualTo("APPROVED");
        verifyNoInteractions(movementService, wipTransactionService);
        verify(receiptRepository, never()).saveAndFlush(any());
    }

    @Test
    void reject_recordsWhoRejected() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = pendingReceipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"));
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.reject(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptReasonRequest(0L, 0L, "Count does not match"), null);

        assertThat(receipt.getRejectedBy()).isEqualTo(USER);
        assertThat(receipt.isOpen()).isFalse();
    }

    /** FE §1.3: QC alone reads approved receipts only; a draft is refused, not hidden as a 404. */
    @Test
    void get_withQualityPermissionsOnly_refusesADraft() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_QC_READ"), eq("PLANT"), any())).thenReturn(true);

        Throwable thrown = catchThrowable(() -> service.get(workOrder.getWorkOrderId(), receipt.getReceiptId()));

        assertCode(thrown, AuthErrorCode.ACCESS_DENIED);
    }

    @Test
    void listByPlant_withQualityPermissionsOnly_readsApprovedReceiptsAndNothingElse() {
        UUID plantId = UUID.randomUUID();
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_QUALITY_DISPOSITION"), eq("PLANT"), eq(plantId))).thenReturn(true);
        when(receiptRepository.findByPlant(eq(plantId), eq(ProductionReceiptStatus.APPROVED), any(), any(), any(), any(),
                any(), any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of()));

        service.listByPlant(plantId, null, null, null, null, null, null, null, null, null, PageRequest.of(0, 20));
        var drafts = service.listByPlant(plantId, ProductionReceiptStatus.DRAFT, null, null, null, null, null, null, null, null,
                PageRequest.of(0, 20));

        assertThat(drafts.totalElements()).isZero();
        verify(receiptRepository, times(1)).findByPlant(eq(plantId), eq(ProductionReceiptStatus.APPROVED), any(), any(),
                any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void listByPlant_receivedFromAfterReceivedTo_isAFieldError() {
        Throwable thrown = catchThrowable(() -> service.listByPlant(UUID.randomUUID(), null, null, null,
                TODAY, TODAY.minusDays(1), null, null, null, null, PageRequest.of(0, 20)));

        assertCode(thrown, ValidationErrorCode.INVALID_INPUT);
        verifyNoInteractions(receiptRepository);
    }

    /** The detail carries the quota of the work order (FE §3.1) and the requester's buttons. */
    @Test
    void get_reportsTheQuotaAndTheRequestersActions() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        workOrder.setActualGoodQuantity(new BigDecimal("9"));
        workOrder.setCompletedQuantity(new BigDecimal("2"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(new BigDecimal("4"));
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_RECEIPT_MANAGE"), eq("PLANT"), any())).thenReturn(true);

        var response = service.get(workOrder.getWorkOrderId(), receipt.getReceiptId());

        assertThat(response.actualFinalGoodQuantity()).isEqualByComparingTo("9");
        assertThat(response.receiptableGoodCap()).isEqualByComparingTo("9");
        assertThat(response.approvedReceiptQuantity()).isEqualByComparingTo("2");
        assertThat(response.claimedQuantity()).isEqualByComparingTo("4");
        assertThat(response.awaitingReceiptQuantity()).isEqualByComparingTo("7");
        assertThat(response.unclaimedReceiptQuantity()).isEqualByComparingTo("3");
        assertThat(response.allowedActions()).containsExactly("EDIT", "SUBMIT", "CANCEL");
        assertThat(response.version()).isZero();
        assertThat(response.workOrderVersion()).isZero();
    }

    @Test
    void get_anotherUsersDraft_offersNoAction() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        receipt.setCreatedBy(UUID.randomUUID());
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_RECEIPT_MANAGE"), eq("PLANT"), any())).thenReturn(true);

        assertThat(service.get(workOrder.getWorkOrderId(), receipt.getReceiptId()).allowedActions()).isEmpty();
    }

    @Test
    void events_listsTheStepsThatHappenedOldestFirst() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.CANCELLED, null);
        Instant created = Instant.parse("2026-10-20T01:00:00Z");
        receipt.setCreatedAt(created);
        receipt.setSubmittedAt(created.plusSeconds(60));
        receipt.setSubmittedBy(USER);
        receipt.setCancelledAt(created.plusSeconds(120));
        receipt.setCancelledBy(USER);
        receipt.setCancelReason("Entered twice");
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_RECEIPT_READ"), eq("PLANT"), any())).thenReturn(true);
        when(userLookupService.findUsernames(List.of(USER))).thenReturn(java.util.Map.of(USER, "thukho"));

        var page = service.events(workOrder.getWorkOrderId(), receipt.getReceiptId(), PageRequest.of(0, 20));

        assertThat(page.content()).extracting(ProductionReceiptEventResponse::action)
                .containsExactly("CREATED", "SUBMITTED", "CANCELLED");
        assertThat(page.content().get(2).reason()).isEqualTo("Entered twice");
        assertThat(page.content().get(1).actorName()).isEqualTo("thukho");
    }


    // ---------------------------------------------------------------------------------------
    // G9b — contributions by final-good report (NEXT_PHASE_PLAN.md §16, B231–B233)
    // ---------------------------------------------------------------------------------------

    /** D3: the server takes the receipt from the oldest report first — 3 from the 08:00 report, 2 from the 09:00 one. */
    @Test
    void post_allocatesTheReceiptToTheOldestReportsFirst() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", BigDecimal.ZERO);
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ProductionExecution later = report(null, "5", Instant.parse("2026-10-20T02:00:00Z"));
        ProductionExecution earlier = report(null, "3", Instant.parse("2026-10-20T01:00:00Z"));
        when(executionRepository.findByWorkOrderWorkOrderIdOrderByCreatedAtAsc(workOrder.getWorkOrderId()))
                .thenReturn(List.of(later, earlier));

        service.post(workOrder.getWorkOrderId(), request(workOrder.getOutputWarehouse(), "5", 0L, TODAY, null, null), "K");

        List<ProductionReceiptContribution> saved = savedContributions();
        assertThat(saved).extracting(ProductionReceiptContribution::getExecution).containsExactly(earlier, later);
        assertThat(saved).extracting(ProductionReceiptContribution::getQuantity)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("3"), new BigDecimal("2"));
    }

    /** B232: what another live receipt already claims of a report is not free for this one. */
    @Test
    void post_skipsWhatOtherReceiptsAlreadyClaimOfAReport() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", new BigDecimal("2"));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ProductionExecution first = report(null, "3", Instant.parse("2026-10-20T01:00:00Z"));
        ProductionExecution second = report(null, "5", Instant.parse("2026-10-20T02:00:00Z"));
        when(executionRepository.findByWorkOrderWorkOrderIdOrderByCreatedAtAsc(workOrder.getWorkOrderId()))
                .thenReturn(List.of(first, second));
        when(contributionRepository.sumLiveByExecution(workOrder.getWorkOrderId(), null))
                .thenReturn(List.of(claimed(first.getProductionExecutionId(), "2")));

        service.post(workOrder.getWorkOrderId(), request(workOrder.getOutputWarehouse(), "4", 0L, TODAY, null, null), "K");

        assertThat(savedContributions()).extracting(contribution -> contribution.getQuantity().stripTrailingZeros().toPlainString())
                .containsExactly("1", "3");
    }

    /** B231: a receipt written before V84 has no rows; its quantity is charged to the oldest reports first. */
    @Test
    void post_chargesUnrecordedLegacyReceiptsToTheOldestReports() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", new BigDecimal("3"));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ProductionExecution first = report(null, "3", Instant.parse("2026-10-20T01:00:00Z"));
        ProductionExecution second = report(null, "5", Instant.parse("2026-10-20T02:00:00Z"));
        when(executionRepository.findByWorkOrderWorkOrderIdOrderByCreatedAtAsc(workOrder.getWorkOrderId()))
                .thenReturn(List.of(first, second));
        when(receiptRepository.sumLiveWithoutContributions(workOrder.getWorkOrderId(), null)).thenReturn(new BigDecimal("3"));

        service.post(workOrder.getWorkOrderId(), request(workOrder.getOutputWarehouse(), "4", 0L, TODAY, null, null), "K");

        List<ProductionReceiptContribution> saved = savedContributions();
        assertThat(saved).extracting(ProductionReceiptContribution::getExecution).containsExactly(second);
        assertThat(saved.get(0).getQuantity()).isEqualByComparingTo("4");
    }

    /** B219: only the last operation's reports are final good — the earlier operation's output is not a source. */
    @Test
    void post_drawsOnlyOnTheLastOperationsReports() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", BigDecimal.ZERO);
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        WorkOrderOperation cut = WorkOrderOperation.builder().workOrderOperationId(UUID.randomUUID()).sequence(10).build();
        WorkOrderOperation weld = WorkOrderOperation.builder().workOrderOperationId(UUID.randomUUID()).sequence(20).build();
        when(operationRepository.findByWorkOrderWorkOrderIdOrderBySequenceAsc(workOrder.getWorkOrderId()))
                .thenReturn(List.of(cut, weld));
        ProductionExecution cutReport = report(cut, "10", Instant.parse("2026-10-20T01:00:00Z"));
        ProductionExecution weldReport = report(weld, "4", Instant.parse("2026-10-20T02:00:00Z"));
        when(executionRepository.findByWorkOrderWorkOrderIdOrderByCreatedAtAsc(workOrder.getWorkOrderId()))
                .thenReturn(List.of(cutReport, weldReport));

        service.post(workOrder.getWorkOrderId(), request(workOrder.getOutputWarehouse(), "4", 0L, TODAY, null, null), "K");

        assertThat(savedContributions()).extracting(ProductionReceiptContribution::getExecution).containsExactly(weldReport);
    }

    /** A ledger that drifted from the quota is refused on the quantity field, before the receipt is written. */
    @Test
    void post_reportsThatNoLongerCoverTheReceipt_isRefusedBeforeAnyWrite() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        stubCreate(workOrder, "K", BigDecimal.ZERO);
        when(executionRepository.findByWorkOrderWorkOrderIdOrderByCreatedAtAsc(workOrder.getWorkOrderId()))
                .thenReturn(List.of(report(null, "2", Instant.parse("2026-10-20T01:00:00Z"))));

        Throwable thrown = catchThrowable(() -> service.post(workOrder.getWorkOrderId(),
                request(workOrder.getOutputWarehouse(), "3", 0L, TODAY, null, null), "K"));

        assertCode(thrown, BusinessErrorCode.PLANNED_QUANTITY_EXCEEDED);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("quantity");
        verify(receiptRepository, never()).saveAndFlush(any());
        verify(contributionRepository, never()).saveAll(any());
    }

    /** A draft edit gives its own claims back, drops its old rows and allocates the new quantity from scratch. */
    @Test
    void update_reallocatesTheDraftFromScratch() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        when(receiptRepository.sumOpenQuantityByWorkOrderId(workOrder.getWorkOrderId())).thenReturn(new BigDecimal("4"));
        when(receiptRepository.saveAndFlush(any(ProductionReceipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.update(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptUpdateRequest(0L, 0L, new BigDecimal("6"), null, TODAY, null, null), null);

        verify(contributionRepository).sumLiveByExecution(workOrder.getWorkOrderId(), receipt.getReceiptId());
        verify(receiptRepository).sumLiveWithoutContributions(workOrder.getWorkOrderId(), receipt.getReceiptId());
        var order = inOrder(contributionRepository);
        order.verify(contributionRepository).deleteByReceiptId(receipt.getReceiptId());
        order.verify(contributionRepository).saveAll(any());
        assertThat(savedContributions().get(0).getQuantity()).isEqualByComparingTo("6");
        assertThat(savedContributions().get(0).getReceipt()).isSameAs(receipt);
    }

    /** R22: the detail names the reports a receipt draws from. */
    @Test
    void get_carriesTheContributionsOfTheReceipt() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        WorkOrderOperation weld = WorkOrderOperation.builder().workOrderOperationId(UUID.randomUUID()).sequence(20).build();
        ProductionExecution execution = report(weld, "4", Instant.parse("2026-10-20T02:00:00Z"));
        when(contributionRepository.findByReceiptReceiptIdIn(List.of(receipt.getReceiptId()))).thenReturn(List.of(
                ProductionReceiptContribution.builder().receipt(receipt).execution(execution)
                        .quantity(new BigDecimal("4")).build()));
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_RECEIPT_MANAGE"), eq("PLANT"), any())).thenReturn(true);

        var response = service.get(workOrder.getWorkOrderId(), receipt.getReceiptId());

        assertThat(response.outputEvidenceKnown()).isTrue();
        assertThat(response.outputUnknownReason()).isNull();
        assertThat(response.contributions()).singleElement().satisfies(contribution -> {
            assertThat(contribution.executionId()).isEqualTo(execution.getProductionExecutionId());
            assertThat(contribution.operationId()).isEqualTo(weld.getWorkOrderOperationId());
            assertThat(contribution.operationSequence()).isEqualTo(20);
            assertThat(contribution.quantity()).isEqualByComparingTo("4");
        });
    }

    /** R22: the detail of a receipt written before V84 says its output source is unknown, not that it has none. */
    @Test
    void get_ofALegacyReceipt_reportsTheOutputSourceAsUnknown() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_RECEIPT_MANAGE"), eq("PLANT"), any())).thenReturn(true);

        var response = service.get(workOrder.getWorkOrderId(), receipt.getReceiptId());

        assertThat(response.outputEvidenceKnown()).isFalse();
        assertThat(response.outputUnknownReason()).isEqualTo(ManufacturingExecutionMapper.UNKNOWN_OUTPUT_REASON);
        assertThat(response.contributions()).isNull();
    }

    /** B231: a receipt without rows is reported as unknown — never as zero, never as every report. */
    @Test
    void source_ofALegacyReceipt_isUnknownNotEmpty() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        workOrder.setOperationTracking(false);
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.APPROVED, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        var source = service.source(workOrder.getWorkOrderId(), receipt.getReceiptId());

        assertThat(source.outputEvidenceKnown()).isFalse();
        assertThat(source.outputUnknownReason()).isEqualTo(ManufacturingExecutionMapper.UNKNOWN_OUTPUT_REASON);
        assertThat(source.contributions()).isNull();
        assertThat(source.materialAttribution()).isEqualTo("UNKNOWN");
        assertThat(source.materials()).isEmpty();
    }

    @Test
    void source_ofATrackedReceipt_namesItsReportsAndWorkOrderLevelMaterial() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.APPROVED, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        ProductionExecution execution = report(null, "4", Instant.parse("2026-10-20T02:00:00Z"));
        when(contributionRepository.findByReceiptReceiptIdIn(List.of(receipt.getReceiptId()))).thenReturn(List.of(
                ProductionReceiptContribution.builder().receipt(receipt).execution(execution)
                        .quantity(new BigDecimal("4")).build()));

        var source = service.source(workOrder.getWorkOrderId(), receipt.getReceiptId());

        assertThat(source.outputEvidenceKnown()).isTrue();
        assertThat(source.contributions()).extracting(contribution -> contribution.executionId())
                .containsExactly(execution.getProductionExecutionId());
        assertThat(source.materialAttribution()).isEqualTo("WORK_ORDER_LEVEL");
        verify(issueLineRepository).findPostedByWorkOrder(workOrder.getWorkOrderId());
    }

    @Test
    void source_withQualityPermissionsOnly_refusesADraft() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_QC_READ"), eq("PLANT"), any())).thenReturn(true);

        Throwable thrown = catchThrowable(() -> service.source(workOrder.getWorkOrderId(), receipt.getReceiptId()));

        assertCode(thrown, AuthErrorCode.ACCESS_DENIED);
    }


    // ---------------------------------------------------------------------------------------
    // G9c — QC by quantity (NEXT_PHASE_PLAN.md §16, B234–B237)
    // ---------------------------------------------------------------------------------------

    private ProductionReceipt approvedReceipt(WorkOrder workOrder, String quantity, InventoryLot lot) {
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal(quantity),
                ProductionReceiptStatus.APPROVED, lot);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        lenient().when(receiptRepository.saveAndFlush(any(ProductionReceipt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        return receipt;
    }

    private static ProductionQcDecisionRequest qc(String accepted, String rejected, String reason) {
        return new ProductionQcDecisionRequest(0L, 0L, new BigDecimal(accepted), new BigDecimal(rejected), reason);
    }

    private void stubSplits(InventoryLot parent) {
        lenient().when(movementService.splitLot(any(LotSplitCommand.class), anyString())).thenAnswer(invocation -> {
            LotSplitCommand command = invocation.getArgument(0);
            InventoryLot child = InventoryLot.builder()
                    .lotId(UUID.randomUUID())
                    .item(parent.getItem())
                    .lotCode(command.childLotCode())
                    .status(command.childStatus())
                    .parentLot(parent)
                    .receivedAt(Instant.now())
                    .build();
            StockMovement in = StockMovement.builder().movementId(UUID.randomUUID()).build();
            return new LotSplitResult(child, StockMovement.builder().movementId(UUID.randomUUID()).build(), in);
        });
    }

    /** R10, Q15: 3 accepted / 1 rejected of 5 on a HOLD lot ⇒ two child lots, 1 stays on the parent, totals move. */
    @Test
    void decideQuality_onTrackedOutput_splitsChildLotsAndKeepsTheRestOnHold() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot parent = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = approvedReceipt(workOrder, "5", parent);
        stubSplits(parent);

        var result = service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                qc("3", "1", "One unit out of tolerance"), "QC-1");

        ArgumentCaptor<LotSplitCommand> splits = ArgumentCaptor.forClass(LotSplitCommand.class);
        verify(movementService, times(2)).splitLot(splits.capture(), anyString());
        assertThat(splits.getAllValues()).extracting(LotSplitCommand::childLotCode).containsExactly("LOT-001-A1", "LOT-001-R1");
        assertThat(splits.getAllValues()).extracting(LotSplitCommand::childStatus)
                .containsExactly(LotStatus.AVAILABLE, LotStatus.REJECTED);
        assertThat(splits.getAllValues()).extracting(LotSplitCommand::sourceReferenceType)
                .containsOnly(LotQcOriginLookupService.LOT_SOURCE_TYPE);
        assertThat(splits.getAllValues().get(0).quantity()).isEqualByComparingTo("3");
        assertThat(splits.getAllValues().get(1).quantity()).isEqualByComparingTo("1");
        assertThat(result.receipt().qualityState()).isEqualTo("PARTIAL");
        assertThat(result.receipt().acceptedQuantity()).isEqualByComparingTo("3");
        assertThat(result.receipt().rejectedQuantity()).isEqualByComparingTo("1");
        assertThat(result.receipt().pendingQcQuantity()).isEqualByComparingTo("1");
        assertThat(result.receipt().valuationStatus()).isEqualTo("PENDING_COSTING");
        assertThat(result.qcDecision().outputLots()).extracting(lot -> lot.lotNumber())
                .containsExactly("LOT-001-A1", "LOT-001-R1");
        assertThat(result.qcDecision().outputLots()).extracting(lot -> lot.parentLotId()).containsOnly(parent.getLotId());
        assertThat(result.qcDecision().stockMovementIds()).hasSize(2);
        assertThat(parent.getStatus()).isEqualTo(LotStatus.HOLD);
        // D14: only the accepted part fulfils sales orders.
        verify(allocationService).fulfill(same(workOrder), argThat(quantity -> quantity.compareTo(new BigDecimal("3")) == 0));
        verify(movementService, never()).changeLotStatus(any(), anyString());
        assertThat(workOrder.getUpdatedAt()).isNotNull();
        assertThat(receipt.getUpdatedAt()).isNotNull();
    }

    /** D4: non-tracked output — the accepted part leaves the quality hold, the rejected part stays held. */
    @Test
    void decideQuality_onOutputWithoutALot_releasesOnlyTheAcceptedHold() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = approvedReceipt(workOrder, "6", null);

        var result = service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                qc("4", "2", "Two units scratched"), null);

        verify(movementService).releaseQualityHold(workOrder.getProductItem().getItemId(),
                workOrder.getOutputWarehouse().getWarehouseId(), new BigDecimal("4"));
        verify(movementService, never()).splitLot(any(), anyString());
        assertThat(result.receipt().qualityState()).isEqualTo("MIXED");
        assertThat(result.qcDecision().outputLots()).isEmpty();
        assertThat(result.qcDecision().qualityBucketId()).isEqualTo(receipt.getLines().get(0).getReceiptLineId());
        // MIXED is no whole-receipt result: the old summary field stays empty instead of lying.
        assertThat(receipt.getQcResult()).isNull();
        assertThat(receipt.getQcReason()).isEqualTo("Two units scratched");
    }

    @Test
    void decideQuality_bothQuantitiesZero_isAFieldErrorBeforeAnyRead() {
        Throwable thrown = catchThrowable(() -> service.decideQuality(UUID.randomUUID(), UUID.randomUUID(),
                qc("0", "0", null), null));

        assertCode(thrown, ValidationErrorCode.INVALID_INPUT);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("acceptedQuantity");
        verifyNoInteractions(receiptRepository, movementService);
    }

    @Test
    void decideQuality_rejectionWithoutAReason_isReasonRequired() {
        Throwable thrown = catchThrowable(() -> service.decideQuality(UUID.randomUUID(), UUID.randomUUID(),
                qc("0", "1", "  "), null));

        assertCode(thrown, ValidationErrorCode.APPROVAL_REASON_REQUIRED);
        verifyNoInteractions(receiptRepository, movementService);
    }

    @Test
    void decideQuality_reasonShorterThanFive_isAFieldError() {
        Throwable thrown = catchThrowable(() -> service.decideQuality(UUID.randomUUID(), UUID.randomUUID(),
                qc("0", "1", "bad"), null));

        assertCode(thrown, ValidationErrorCode.INVALID_INPUT);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("reason");
    }

    /** R09: accepted + rejected must fit what is still pending, after the earlier decisions. */
    @Test
    void decideQuality_overWhatIsPending_isRefusedOnTheAcceptedField() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = approvedReceipt(workOrder, "5", null);
        receipt.getLines().get(0).recordQualityDecision(new BigDecimal("3"), BigDecimal.ZERO);

        Throwable thrown = catchThrowable(() -> service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                qc("2", "1", "Too many units"), null));

        assertCode(thrown, BusinessErrorCode.PLANNED_QUANTITY_EXCEEDED);
        assertThat(((MultiErrorException) thrown).getFieldErrors()).containsKey("acceptedQuantity");
        verifyNoInteractions(movementService, allocationService);
    }

    @Test
    void decideQuality_onAReceiptThatIsNotApproved_isAStateConflict() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("5"),
                ProductionReceiptStatus.PENDING_APPROVAL, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                qc("1", "0", null), null));

        assertCode(thrown, BusinessErrorCode.STATE_CONFLICT);
        verifyNoInteractions(movementService);
    }

    @Test
    void decideQuality_staleReceiptVersion_isConcurrentModification() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = approvedReceipt(workOrder, "5", null);

        Throwable thrown = catchThrowable(() -> service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionQcDecisionRequest(4L, 0L, BigDecimal.ONE, BigDecimal.ZERO, null), null));

        assertCode(thrown, BusinessErrorCode.CONCURRENT_MODIFICATION);
        verifyNoInteractions(movementService);
    }

    /** Q24: an expired lot may still be rejected, never accepted. */
    @Test
    void decideQuality_expiredLot_refusesAcceptingButAllowsRejecting() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot parent = lot(workOrder.getProductItem(), LotStatus.HOLD);
        parent.setExpiresAt(Instant.now().minusSeconds(60));
        ProductionReceipt receipt = approvedReceipt(workOrder, "5", parent);
        stubSplits(parent);

        Throwable accepted = catchThrowable(() -> service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                qc("1", "0", null), null));
        assertCode(accepted, BusinessErrorCode.LOT_NOT_ELIGIBLE);
        verify(movementService, never()).splitLot(any(), anyString());

        service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(), qc("0", "5", "Expired before QC"), null);
        verify(movementService).splitLot(argThat(command -> command.childStatus() == LotStatus.REJECTED), anyString());
        verifyNoInteractions(allocationService);
        assertThat(receipt.qualityState()).isEqualTo(ProductionQualityState.REJECTED);
        assertThat(receipt.getQcResult()).isEqualTo(QualityDispositionResult.REJECTED);
    }

    @Test
    void decideQuality_lotNoLongerOnHold_isLotNotEligible() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        ProductionReceipt receipt = approvedReceipt(workOrder, "5", lot(workOrder.getProductItem(), LotStatus.AVAILABLE));

        Throwable thrown = catchThrowable(() -> service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                qc("1", "0", null), null));

        assertCode(thrown, BusinessErrorCode.LOT_NOT_ELIGIBLE);
        verifyNoInteractions(movementService);
    }

    /** D15: serial output keeps the whole-receipt endpoint. */
    @Test
    void decideQuality_onSerialOutput_isNotAllowed() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, BigDecimal.ONE);
        workOrder.getProductItem().setSerialTracked(true);
        SerialNumber serial = SerialNumber.builder().serialId(UUID.randomUUID()).item(workOrder.getProductItem())
                .serialCode("SN-9").status(SerialStatus.AVAILABLE).build();
        ProductionReceipt receipt = receiptWithApprovedSerial(workOrder, workOrder.getOutputWarehouse(), BigDecimal.ONE, serial);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));

        Throwable thrown = catchThrowable(() -> service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                qc("1", "0", null), null));

        assertCode(thrown, BusinessErrorCode.OPERATION_NOT_ALLOWED);
    }

    /** R09/Q19: the same key and body replays the first decision — no second split, no second fulfilment. */
    @Test
    void decideQuality_replayedKey_movesNothingAgain() throws Exception {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = approvedReceipt(workOrder, "5", null);
        ProductionQualityDecision earlier = ProductionQualityDecision.builder()
                .decisionId(UUID.randomUUID()).receipt(receipt).receiptLine(receipt.getLines().get(0))
                .acceptedQuantity(new BigDecimal("2")).rejectedQuantity(BigDecimal.ZERO).decidedAt(Instant.now()).build();
        WorkOrderIdempotencyRecord record = WorkOrderIdempotencyRecord.builder()
                .idempotencyKey("QC-R").command(WorkOrderCommand.RECEIPT_QC).resourceId(earlier.getDecisionId())
                .payloadHash(new IdempotencySupport(new ObjectMapper().findAndRegisterModules())
                        .payloadHash(new WorkOrderIdempotency.Fingerprint(receipt.getReceiptId(), qc("2", "0", null))))
                .build();
        when(idempotencyRecordRepository.findByIdempotencyKeyAndCommand("QC-R", WorkOrderCommand.RECEIPT_QC))
                .thenReturn(Optional.of(record));
        when(qualityDecisionRepository.findWithDetailsByDecisionId(earlier.getDecisionId())).thenReturn(Optional.of(earlier));

        var replay = service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(), qc("2", "0", null), "QC-R");

        assertThat(replay.qcDecision().qcDecisionId()).isEqualTo(earlier.getDecisionId());
        verifyNoInteractions(movementService, allocationService);
    }

    /** B205: a child code already used by another lot of the item (any case) is skipped. */
    @Test
    void decideQuality_childLotCodeSkipsASuffixAlreadyTaken() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot parent = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = approvedReceipt(workOrder, "5", parent);
        stubSplits(parent);
        when(itemLookupService.lotCodeExistsIgnoreCase(workOrder.getProductItem().getItemId(), "LOT-001-A1")).thenReturn(true);

        service.decideQuality(workOrder.getWorkOrderId(), receipt.getReceiptId(), qc("1", "0", null), null);

        verify(movementService).splitLot(argThat(command -> command.childLotCode().equals("LOT-001-A2")), anyString());
    }

    /** D2: the old whole-receipt endpoint on a receipt QC already began judges the remainder, split off. */
    @Test
    void qcDisposition_afterAPartialDecision_judgesOnlyTheRemainder() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot parent = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = approvedReceipt(workOrder, "5", parent);
        receipt.getLines().get(0).recordQualityDecision(new BigDecimal("3"), BigDecimal.ONE);
        stubSplits(parent);

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, "The rest passed"));

        verify(movementService).splitLot(argThat(command -> command.childStatus() == LotStatus.AVAILABLE
                && command.quantity().compareTo(BigDecimal.ONE) == 0), anyString());
        verify(movementService, never()).changeLotStatus(any(), anyString());
        verify(allocationService).fulfill(same(workOrder), argThat(quantity -> quantity.compareTo(BigDecimal.ONE) == 0));
        assertThat(receipt.qualityState()).isEqualTo(ProductionQualityState.MIXED);
    }

    /** D2: untouched, the old endpoint keeps changing the whole lot — and writes it into the decision ledger. */
    @Test
    void qcDisposition_untouched_recordsAWholeLotDecision() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"), true);
        InventoryLot parent = lot(workOrder.getProductItem(), LotStatus.HOLD);
        ProductionReceipt receipt = approvedReceipt(workOrder, "5", parent);

        service.qcDisposition(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                new ProductionReceiptQcDispositionRequest(QualityDispositionResult.AVAILABLE, "Whole lot passed"));

        ArgumentCaptor<ProductionQualityDecision> decision = ArgumentCaptor.forClass(ProductionQualityDecision.class);
        verify(qualityDecisionRepository).save(decision.capture());
        assertThat(decision.getValue().getAcceptedQuantity()).isEqualByComparingTo("5");
        assertThat(decision.getValue().getRejectedQuantity()).isEqualByComparingTo("0");
        assertThat(decision.getValue().getAcceptedLot()).isSameAs(parent);
        assertThat(receipt.getLines().get(0).pendingQcQuantity()).isEqualByComparingTo("0");
        verify(movementService, never()).splitLot(any(), anyString());
    }

    @Test
    void qualityDecisions_withQualityPermissionsOnly_refusesADraft() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, new BigDecimal("10"));
        ProductionReceipt receipt = receipt(workOrder, workOrder.getOutputWarehouse(), new BigDecimal("4"),
                ProductionReceiptStatus.DRAFT, null);
        when(receiptRepository.findWithLinesByReceiptId(receipt.getReceiptId())).thenReturn(Optional.of(receipt));
        lenient().when(permissionGuard.hasResourceAccess(any(), eq("PERM_PRODUCTION_QC_READ"), eq("PLANT"), any())).thenReturn(true);

        Throwable thrown = catchThrowable(() -> service.qualityDecisions(workOrder.getWorkOrderId(), receipt.getReceiptId(),
                PageRequest.of(0, 20)));

        assertCode(thrown, AuthErrorCode.ACCESS_DENIED);
        verifyNoInteractions(qualityDecisionRepository);
    }

    private ProductionReceiptPostRequest receiptRequest(Warehouse warehouse, BigDecimal quantity) {
        return new ProductionReceiptPostRequest(
                warehouse.getWarehouseId(), null, null, null, quantity, "Complete", "Receipt", 0L, TODAY, null);
    }

    private ProductionReceiptPostRequest serialReceiptRequest(Warehouse warehouse, BigDecimal quantity, String serialNumber) {
        return new ProductionReceiptPostRequest(
                warehouse.getWarehouseId(), null, null, serialNumber, quantity, "Complete", "Receipt", 0L, TODAY, null);
    }

    private ProductionReceipt pendingReceipt(WorkOrder workOrder, Warehouse warehouse, BigDecimal quantity) {
        return receipt(workOrder, warehouse, quantity, ProductionReceiptStatus.PENDING_APPROVAL, null);
    }

    /** Mirrors {@link #receipt} but for the serial-tracked path: the line carries a requested code
     *  instead of an already-resolved lot, exactly like {@code postNew} leaves it before approval. */
    private ProductionReceipt receiptWithSerial(WorkOrder workOrder,
                                                Warehouse warehouse,
                                                BigDecimal quantity,
                                                ProductionReceiptStatus status,
                                                String requestedSerialCode) {
        ProductionReceipt receipt = ProductionReceipt.builder()
                .receiptId(UUID.randomUUID())
                .workOrder(workOrder)
                .status(status)
                .idempotencyKey("KEY-PENDING-RECEIPT")
                .receivedOn(TODAY)
                .lines(new ArrayList<>())
                .build();
        receipt.setVersion(0L);
        receipt.setCreatedBy(USER);
        receipt.getLines().add(ProductionReceiptLine.builder()
                .receiptLineId(UUID.randomUUID())
                .receipt(receipt)
                .item(workOrder.getProductItem())
                .warehouse(warehouse)
                .requestedSerialCode(requestedSerialCode)
                .quantity(quantity)
                .build());
        return receipt;
    }

    /** An {@code APPROVED} receipt whose line already carries the resolved serial — the shape QC acts on. */
    private ProductionReceipt receiptWithApprovedSerial(WorkOrder workOrder,
                                                        Warehouse warehouse,
                                                        BigDecimal quantity,
                                                        SerialNumber serial) {
        ProductionReceipt receipt = ProductionReceipt.builder()
                .receiptId(UUID.randomUUID())
                .workOrder(workOrder)
                .status(ProductionReceiptStatus.APPROVED)
                .idempotencyKey("KEY-PENDING-RECEIPT")
                .receivedOn(TODAY)
                .lines(new ArrayList<>())
                .build();
        receipt.setVersion(0L);
        receipt.setCreatedBy(USER);
        receipt.getLines().add(ProductionReceiptLine.builder()
                .receiptLineId(UUID.randomUUID())
                .receipt(receipt)
                .item(workOrder.getProductItem())
                .warehouse(warehouse)
                .serial(serial)
                .quantity(quantity)
                .build());
        return receipt;
    }

    private ProductionReceipt receipt(WorkOrder workOrder,
                                      Warehouse warehouse,
                                      BigDecimal quantity,
                                      ProductionReceiptStatus status,
                                      InventoryLot lot) {
        ProductionReceipt receipt = ProductionReceipt.builder()
                .receiptId(UUID.randomUUID())
                .workOrder(workOrder)
                .status(status)
                .idempotencyKey("KEY-PENDING-RECEIPT")
                .receivedOn(TODAY)
                .lines(new ArrayList<>())
                .build();
        receipt.setVersion(0L);
        receipt.setCreatedBy(USER);
        receipt.getLines().add(ProductionReceiptLine.builder()
                .receiptLineId(UUID.randomUUID())
                .receipt(receipt)
                .item(workOrder.getProductItem())
                .warehouse(warehouse)
                .lot(lot)
                .quantity(quantity)
                .build());
        return receipt;
    }

    private InventoryLot lot(Item item, LotStatus status) {
        return InventoryLot.builder()
                .lotId(UUID.randomUUID())
                .item(item)
                .lotCode("LOT-001")
                .status(status)
                .receivedAt(Instant.now())
                .build();
    }

    private StockMovement movement(Item item, Warehouse warehouse) {
        return StockMovement.builder()
                .movementId(UUID.randomUUID())
                .item(item)
                .warehouse(warehouse)
                .movementType(MovementType.RECEIVE)
                .direction(MovementDirection.IN)
                .quantity(BigDecimal.ONE)
                .idempotencyKey("KEY")
                .createdAt(Instant.now())
                .build();
    }

    private WorkOrder workOrder(WorkOrderStatus status, BigDecimal plannedQuantity) {
        return workOrder(status, plannedQuantity, false);
    }

    private WorkOrder workOrder(WorkOrderStatus status, BigDecimal plannedQuantity, boolean lotTrackedOutput) {
        UUID companyId = UUID.randomUUID();
        Plant plant = plant(UUID.randomUUID(), companyId);
        Item product = item(UUID.randomUUID(), companyId, "FG-100", ItemType.FINISHED_GOOD);
        product.setLotTracked(lotTrackedOutput);
        Warehouse warehouse = warehouse(UUID.randomUUID(), plant);
        BomHeader bom = BomHeader.builder()
                .bomId(UUID.randomUUID())
                .company(product.getCompany())
                .parentItem(product)
                .revision("R1")
                .status(BomStatus.ACTIVE)
                .lines(new ArrayList<>())
                .build();
        WorkOrder workOrder = WorkOrder.builder()
                .workOrderId(UUID.randomUUID())
                .company(plant.getCompany())
                .plant(plant)
                .workOrderNo("WO-001")
                .productItem(product)
                .bom(bom)
                .bomRevision("R1")
                .outputWarehouse(warehouse)
                .plannedQuantity(plannedQuantity)
                .completedQuantity(BigDecimal.ZERO)
                // F5: a receipt draws from what the shop floor reported, not from the plan. The
                // fixture assumes the whole planned quantity was produced and none receipted yet.
                .actualGoodQuantity(plannedQuantity)
                .actualScrapQuantity(BigDecimal.ZERO)
                .actualReworkQuantity(BigDecimal.ZERO)
                .status(status)
                .componentLines(new ArrayList<>())
                .build();
        workOrder.setVersion(0L);
        return workOrder;
    }

    private Item item(UUID itemId, UUID companyId, String code, ItemType type) {
        return Item.builder()
                .itemId(itemId)
                .company(company(companyId))
                .code(code)
                .name(code)
                .type(type)
                .unit("EA")
                .status(ItemStatus.ACTIVE)
                .build();
    }

    private Plant plant(UUID plantId, UUID companyId) {
        return Plant.builder()
                .plantId(plantId)
                .company(company(companyId))
                .code("P1")
                .name("Plant 1")
                .status(OrganizationStatus.ACTIVE)
                .build();
    }

    private Warehouse warehouse(UUID warehouseId, Plant plant) {
        return Warehouse.builder()
                .warehouseId(warehouseId)
                .plant(plant)
                .code("WH1")
                .name("Warehouse 1")
                .type(WarehouseType.FINISHED_GOODS)
                .status(OrganizationStatus.ACTIVE)
                .build();
    }

    private Company company(UUID companyId) {
        return Company.builder()
                .companyId(companyId)
                .code("ACME")
                .name("ACME")
                .status(OrganizationStatus.ACTIVE)
                .build();
    }
}
