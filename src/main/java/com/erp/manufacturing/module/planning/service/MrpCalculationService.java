package com.erp.manufacturing.module.planning.service;

import com.erp.manufacturing.common.exception.BusinessErrorCode;
import com.erp.manufacturing.common.exception.ExceptionFactory;
import com.erp.manufacturing.module.bom.domain.BomHeader;
import com.erp.manufacturing.module.bom.domain.BomLine;
import com.erp.manufacturing.module.bom.service.BomLookupService;
import com.erp.manufacturing.module.inventory.domain.Item;
import com.erp.manufacturing.module.inventory.domain.ItemType;
import com.erp.manufacturing.module.inventory.service.InventoryAvailabilityService;
import com.erp.manufacturing.module.inventory.service.InventoryAvailabilityService.PlanningInventoryQuantity;
import com.erp.manufacturing.module.organization.domain.Warehouse;
import com.erp.manufacturing.module.planning.domain.*;
import com.erp.manufacturing.module.purchasing.service.query.PurchaseOrderSupplyService;
import com.erp.manufacturing.module.routing.service.RoutingLookupService;
import com.erp.manufacturing.module.workorder.service.query.WorkOrderSupplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MrpCalculationService {

    private final BomLookupService bomLookupService;
    private final InventoryAvailabilityService inventoryAvailabilityService;
    private final WorkOrderSupplyService workOrderSupplyService;
    private final PurchaseOrderSupplyService purchaseOrderSupplyService;
    private final RoutingLookupService routingLookupService;
    private final MrpWarehouseResolutionService warehouseResolutionService;

    /** Every quantity column is {@code NUMERIC(19,6)}; derived component demand is rounded up to it (Q28). */
    static final int QUANTITY_SCALE = 6;

    public MrpCalculationResult calculate(MrpRun run,
                                          List<PlanningDemand> demands,
                                          Collection<UUID> scopeWarehouseIds) {
        return calculate(run,
                demands.stream().map(demand -> new TopLevelDemand(demand, demand.getRequiredQuantity(), null)).toList(),
                scopeWarehouseIds,
                Map.of());
    }

    /**
     * @param topLevelDemands  the demand rows of the run, each with the quantity to plan (the
     *                         commercial run plans a sales order line's uncovered quantity, not its
     *                         ordered quantity) and an optional netting warehouse chosen for the run
     * @param itemWarehouses   per-item warehouse chosen for this run only (G6b); wins over the
     *                         item-warehouse settings at every level, master data is not touched
     */
    public MrpCalculationResult calculate(MrpRun run,
                                          List<TopLevelDemand> topLevelDemands,
                                          Collection<UUID> scopeWarehouseIds,
                                          Map<UUID, Warehouse> itemWarehouses) {
        if (topLevelDemands.isEmpty()) {
            return new MrpCalculationResult(List.of(), List.of());
        }

        List<RequirementDraft> allRequirements = new ArrayList<>();
        List<SuggestionDraft> allSuggestions = new ArrayList<>();
        MrpWarehouseResolutionService.Context topLevelWarehouses =
                prepareTopLevelWarehouses(run, topLevelDemands, itemWarehouses);
        List<RequirementSeed> currentLevel = topLevelDemands.stream()
                .map(demand -> topLevelSeed(run, demand, itemWarehouses, topLevelWarehouses))
                .toList();

        Map<ItemScopeKey, BigDecimal> consumedCoverageByItem = new HashMap<>();
        // The stock target (max of safety stock and reorder point) is the level a pool must end at,
        // not an extra demand per line: it is added to the first line of each (item, warehouse) pool
        // only. Adding it to every line bought the whole safety stock again for each demand line and
        // for each parent sharing a component (G6b, user decision, B178).
        Set<ItemScopeKey> stockTargetApplied = new HashSet<>();
        while (!currentLevel.isEmpty()) {
            Set<UUID> manufacturableItemIds = currentLevel.stream()
                    .map(RequirementSeed::item)
                    .filter(this::canHaveBom)
                    .map(Item::getItemId)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            Map<UUID, BomHeader> activeBoms = bomLookupService.findActiveBoms(
                    run.getCompany().getCompanyId(), manufacturableItemIds);
            // One query per BOM level (C14). The map replaces the old id-set lookup: the proposal
            // needs the routing code and version (spec §2.4), and keySet() answers the "does an
            // ACTIVE routing exist?" question the blocking rules ask, so asking twice would be two
            // queries for the same rows.
            Map<UUID, RoutingLookupService.RoutingSummary> activeRoutings =
                    routingLookupService.findActiveRoutingSummaries(
                            run.getCompany().getCompanyId(), manufacturableItemIds);
            LevelSupplySnapshot supplySnapshot = loadLevelSupplySnapshot(run, currentLevel, scopeWarehouseIds);
            // PF-1: the source warehouse of every component this level can expand to, read in one go (C14).
            MrpWarehouseResolutionService.Context componentWarehouses =
                    prepareComponentWarehouses(run, activeBoms.values(), itemWarehouses);

            List<RequirementSeed> nextLevel = new ArrayList<>();
            for (RequirementSeed seed : currentLevel) {
                ItemScopeKey itemScopeKey = itemScopeKey(seed);
                PlanningInventoryQuantity inventory = supplySnapshot.inventoryBySeed()
                        .getOrDefault(seed, PlanningInventoryQuantity.empty());
                BigDecimal openSupplyQuantity = supplySnapshot.openSupplyBySeed()
                        .getOrDefault(seed, BigDecimal.ZERO);

                BigDecimal stockTargetQuantity = stockTargetApplied.add(itemScopeKey)
                        ? max(inventory.safetyStockQuantity(), inventory.reorderPointQuantity())
                        : BigDecimal.ZERO;
                BigDecimal remainingCoverage = positiveDifference(
                        inventory.availableQuantity().add(openSupplyQuantity),
                        consumedCoverageByItem.getOrDefault(itemScopeKey, BigDecimal.ZERO));
                BigDecimal netRequiredQuantity = positiveDifference(
                        seed.grossRequiredQuantity().add(stockTargetQuantity),
                        remainingCoverage);
                BigDecimal consumedCoverage = seed.grossRequiredQuantity().add(stockTargetQuantity)
                        .min(remainingCoverage);
                consumedCoverageByItem.merge(itemScopeKey, consumedCoverage, BigDecimal::add);

                BomHeader activeBom = activeBoms.get(seed.item().getItemId());
                MrpRequirementStatus status = determineStatus(seed.item(), activeBom, netRequiredQuantity);
                LocalDate suggestedOrderDate = seed.dueDate().minusDays(inventory.leadTimeDays());
                PlanningSettingSource settingSource = inventory.hasItemWarehouseSetting()
                        ? PlanningSettingSource.ITEM_WAREHOUSE
                        : PlanningSettingSource.SYSTEM_DEFAULT;
                RequirementDraft requirement = new RequirementDraft(
                        seed.parent(),
                        seed.sourceDemand(),
                        seed.item(),
                        seed.warehouse(),
                        seed.level(),
                        seed.grossRequiredQuantity(),
                        inventory.availableQuantity(),
                        inventory.reservedQuantity(),
                        openSupplyQuantity,
                        stockTargetQuantity,
                        remainingCoverage,
                        netRequiredQuantity,
                        seed.dueDate(),
                        status,
                        noteFor(status, seed.item()),
                        suggestedOrderDate,
                        settingSource,
                        inventory.excludedLotCount(),
                        seed.warehouseResolutionSource(),
                        seed.warehouseBlockingMessage());
                allRequirements.add(requirement);

                if (netRequiredQuantity.compareTo(BigDecimal.ZERO) > 0
                        && (status == MrpRequirementStatus.SHORTAGE || status == MrpRequirementStatus.BOM_MISSING)) {
                    allSuggestions.add(suggestionFor(
                            requirement, activeBom, activeRoutings, settingSource));
                }

                if (netRequiredQuantity.compareTo(BigDecimal.ZERO) > 0 && activeBom != null) {
                    nextLevel.addAll(expandChildren(requirement, seed, activeBom, netRequiredQuantity,
                            suggestedOrderDate, itemWarehouses, componentWarehouses));
                }
            }
            currentLevel = nextLevel;
        }

        return new MrpCalculationResult(allRequirements, allSuggestions);
    }

    private LevelSupplySnapshot loadLevelSupplySnapshot(MrpRun run,
                                                        List<RequirementSeed> seeds,
                                                        Collection<UUID> scopeWarehouseIds) {
        Map<RequirementSeed, PlanningInventoryQuantity> inventoryBySeed = new IdentityHashMap<>();
        Map<RequirementSeed, BigDecimal> openSupplyBySeed = new IdentityHashMap<>();
        Map<WarehouseScopeKey, List<RequirementSeed>> seedsByWarehouseScope = seeds.stream()
                .filter(seed -> seed.warehouseBlockingMessage() == null)
                .collect(Collectors.groupingBy(seed -> new WarehouseScopeKey(
                        seed.warehouse() == null ? null : seed.warehouse().getWarehouseId())));

        for (Map.Entry<WarehouseScopeKey, List<RequirementSeed>> entry : seedsByWarehouseScope.entrySet()) {
            Collection<UUID> warehouseIds = entry.getKey().warehouseId() == null
                    ? scopeWarehouseIds
                    : List.of(entry.getKey().warehouseId());
            Set<UUID> itemIds = entry.getValue().stream()
                    .map(seed -> seed.item().getItemId())
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            Map<UUID, PlanningInventoryQuantity> inventoryByItem = inventoryAvailabilityService
                    .getPlanningQuantities(itemIds, warehouseIds);
            // scheduledReceipts (spec §2.1) = open work orders + open purchase orders. Both are
            // read once per warehouse scope of the level, never per seed (rule C14).
            Map<UUID, BigDecimal> openSupplyByItem = new HashMap<>(
                    workOrderSupplyService.getOpenSupplyQuantities(
                            run.getCompany().getCompanyId(),
                            run.getPlant().getPlantId(),
                            warehouseIds,
                            itemIds));
            purchaseOrderSupplyService.getOpenSupplyQuantities(
                            run.getCompany().getCompanyId(),
                            run.getPlant().getPlantId(),
                            warehouseIds,
                            itemIds)
                    .forEach((itemId, quantity) -> openSupplyByItem.merge(itemId, quantity, BigDecimal::add));
            for (RequirementSeed seed : entry.getValue()) {
                UUID itemId = seed.item().getItemId();
                inventoryBySeed.put(seed, inventoryByItem.getOrDefault(itemId, PlanningInventoryQuantity.empty()));
                openSupplyBySeed.put(seed, openSupplyByItem.getOrDefault(itemId, BigDecimal.ZERO));
            }
        }

        return new LevelSupplySnapshot(inventoryBySeed, openSupplyBySeed);
    }

    /** Items of the demands that reach the last rung of {@link #topLevelSeed} (no mapping, no demand or run warehouse). */
    private MrpWarehouseResolutionService.Context prepareTopLevelWarehouses(MrpRun run,
                                                                           List<TopLevelDemand> topLevelDemands,
                                                                           Map<UUID, Warehouse> itemWarehouses) {
        if (run.getWarehouse() != null) {
            return null;
        }
        Set<UUID> itemIds = topLevelDemands.stream()
                .filter(topLevel -> topLevel.warehouse() == null && topLevel.demand().getWarehouse() == null)
                .map(topLevel -> topLevel.demand().getItem().getItemId())
                .filter(itemId -> !itemWarehouses.containsKey(itemId))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return itemIds.isEmpty() ? null : warehouseResolutionService.prepare(run.getPlant(), itemIds);
    }

    /** Components of this level's BOMs that the run does not map (a superset of what the level expands to). */
    private MrpWarehouseResolutionService.Context prepareComponentWarehouses(MrpRun run,
                                                                            Collection<BomHeader> activeBoms,
                                                                            Map<UUID, Warehouse> itemWarehouses) {
        Set<UUID> itemIds = activeBoms.stream()
                .flatMap(bom -> bom.getLines().stream())
                .map(line -> line.getComponentItem().getItemId())
                .filter(itemId -> !itemWarehouses.containsKey(itemId))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return itemIds.isEmpty() ? null : warehouseResolutionService.prepare(run.getPlant(), itemIds);
    }

    private RequirementSeed topLevelSeed(MrpRun run, TopLevelDemand topLevel, Map<UUID, Warehouse> itemWarehouses,
                                         MrpWarehouseResolutionService.Context warehouses) {
        PlanningDemand demand = topLevel.demand();
        Warehouse mapped = topLevel.warehouse() != null
                ? topLevel.warehouse()
                : itemWarehouses.get(demand.getItem().getItemId());
        if (mapped != null) {
            return new RequirementSeed(
                    null, demand, demand.getItem(), mapped, topLevel.quantity(), demand.getDueDate(), 0,
                    new LinkedHashSet<>(Set.of(demand.getItem().getItemId())),
                    WarehouseResolutionSource.RUN_ITEM_MAPPING, null);
        }
        Warehouse warehouse = demand.getWarehouse() != null ? demand.getWarehouse() : run.getWarehouse();
        WarehouseResolutionSource source = demand.getWarehouse() != null
                ? WarehouseResolutionSource.DEMAND_WAREHOUSE
                : run.getWarehouse() != null
                    ? WarehouseResolutionSource.RUN_DEMAND_WAREHOUSE
                    : WarehouseResolutionSource.UNRESOLVED;
        PlanningMessageCode blockingMessage = null;
        if (warehouse == null) {
            MrpWarehouseResolutionService.Resolution resolution = warehouseResolutionService.resolve(
                    warehouses, demand.getItem(), MrpWarehouseResolutionService.Role.OUTPUT);
            warehouse = resolution.warehouse();
            source = resolution.source();
            blockingMessage = resolution.blockingMessage();
        }
        return new RequirementSeed(
                null, demand, demand.getItem(), warehouse, topLevel.quantity(), demand.getDueDate(), 0,
                new LinkedHashSet<>(Set.of(demand.getItem().getItemId())), source, blockingMessage);
    }

    private List<RequirementSeed> expandChildren(RequirementDraft parent,
                                                 RequirementSeed seed,
                                                 BomHeader activeBom,
                                                 BigDecimal parentNetRequiredQuantity,
                                                 LocalDate childDueDate,
                                                 Map<UUID, Warehouse> itemWarehouses,
                                                 MrpWarehouseResolutionService.Context componentWarehouses) {
        List<RequirementSeed> children = new ArrayList<>();
        for (BomLine line : activeBom.getLines()) {
            Item component = line.getComponentItem();
            if (seed.path().contains(component.getItemId())) {
                throw ExceptionFactory.businessRule(BusinessErrorCode.BOM_CIRCULAR_REFERENCE);
            }
            LinkedHashSet<UUID> childPath = new LinkedHashSet<>(seed.path());
            childPath.add(component.getItemId());
            // Rounded UP to the stored scale before it is netted (Q28, user decision, B179): the parent
            // net becomes a work order, and that work order issues components at this scale. Netting
            // the unrounded product left the child a fraction short of what the work order will
            // actually issue, and NUMERIC(19,6) then rounded the stored figure half-up on top of that.
            BigDecimal grossRequiredQuantity = parentNetRequiredQuantity
                    .multiply(line.getQuantityPer())
                    .multiply(BigDecimal.ONE.add(line.getScrapRate()))
                    .setScale(QUANTITY_SCALE, RoundingMode.CEILING);
            Warehouse childWarehouse = seed.warehouse();
            WarehouseResolutionSource resolutionSource = seed.warehouseResolutionSource();
            PlanningMessageCode blockingMessage = seed.warehouseBlockingMessage();
            Warehouse mapped = itemWarehouses.get(component.getItemId());
            if (mapped != null) {
                childWarehouse = mapped;
                resolutionSource = WarehouseResolutionSource.RUN_ITEM_MAPPING;
                blockingMessage = null;
            } else {
                MrpWarehouseResolutionService.Resolution resolution = warehouseResolutionService.resolve(
                        componentWarehouses, component, MrpWarehouseResolutionService.Role.SUPPLY);
                childWarehouse = resolution.warehouse();
                resolutionSource = resolution.source();
                blockingMessage = resolution.blockingMessage();
            }
            children.add(new RequirementSeed(
                    parent,
                    seed.sourceDemand(),
                    component,
                    childWarehouse,
                    grossRequiredQuantity,
                    childDueDate,
                    seed.level() + 1,
                    childPath,
                    resolutionSource,
                    blockingMessage));
        }
        return children;
    }

    private Collection<UUID> effectiveWarehouseIds(Warehouse warehouse, Collection<UUID> scopeWarehouseIds) {
        if (warehouse != null) {
            return List.of(warehouse.getWarehouseId());
        }
        return scopeWarehouseIds;
    }

    private ItemScopeKey itemScopeKey(RequirementSeed seed) {
        return new ItemScopeKey(seed.item().getItemId(), seed.warehouse() == null ? null : seed.warehouse().getWarehouseId());
    }

    /**
     * Builds the proposal for a shortage and classifies it (spec §2.4 / §8.1).
     *
     * <p>A manufacturable item is always a MAKE proposal, even when its BOM or routing is missing:
     * the planner has to see the blocked line to know what master data to fix. {@code BLOCKED} is
     * what stops it from becoming a work order (B58), not the absence of a proposal.
     */
    private SuggestionDraft suggestionFor(RequirementDraft requirement,
                                          BomHeader activeBom,
                                          Map<UUID, RoutingLookupService.RoutingSummary> activeRoutings,
                                          PlanningSettingSource settingSource) {
        SupplySuggestionType suggestionType = canHaveBom(requirement.item())
                ? SupplySuggestionType.WORK_ORDER
                : SupplySuggestionType.PURCHASE_REQUISITION;
        RoutingLookupService.RoutingSummary routing = activeRoutings.get(requirement.item().getItemId());

        List<PlanningMessageCode> messages = new ArrayList<>();
        messages.add(PlanningMessageCode.MATERIAL_SHORTAGE);
        if (suggestionType == SupplySuggestionType.WORK_ORDER) {
            if (activeBom == null) {
                messages.add(PlanningMessageCode.MISSING_BOM);
            }
            if (routing == null) {
                messages.add(PlanningMessageCode.MISSING_ROUTING);
            }
        }
        if (settingSource == PlanningSettingSource.SYSTEM_DEFAULT) {
            messages.add(PlanningMessageCode.SYSTEM_FALLBACK_USED);
        }
        if (requirement.warehouseBlockingMessage() != null) {
            messages.add(requirement.warehouseBlockingMessage());
        } else if ((requirement.warehouseResolutionSource() == WarehouseResolutionSource.SINGLE_ACTIVE_WAREHOUSE
                || requirement.warehouseResolutionSource() == WarehouseResolutionSource.WAREHOUSE_TYPE_FALLBACK)
                && !messages.contains(PlanningMessageCode.SYSTEM_FALLBACK_USED)) {
            messages.add(PlanningMessageCode.SYSTEM_FALLBACK_USED);
        }
        if (suggestionType == SupplySuggestionType.PURCHASE_REQUISITION) {
            messages.add(PlanningMessageCode.PURCHASING_DEFERRED);
        }

        // BUY proposals carry no routing at all, and a MAKE proposal without one is exactly the
        // BLOCKED/MISSING_ROUTING case above — null here is information, not a gap (spec §2.4).
        boolean carriesRouting = suggestionType == SupplySuggestionType.WORK_ORDER && routing != null;
        return new SuggestionDraft(
                requirement,
                suggestionType,
                exceptionStateOf(messages),
                messages,
                carriesRouting ? routing.code() : null,
                carriesRouting ? routing.version() : null);
    }

    private SupplySuggestionExceptionState exceptionStateOf(List<PlanningMessageCode> messages) {
        if (messages.contains(PlanningMessageCode.MISSING_BOM)
                || messages.contains(PlanningMessageCode.MISSING_ROUTING)
                || messages.contains(PlanningMessageCode.MISSING_WAREHOUSE_POLICY)
                || messages.contains(PlanningMessageCode.AMBIGUOUS_WAREHOUSE_POLICY)) {
            return SupplySuggestionExceptionState.BLOCKED;
        }
        if (messages.contains(PlanningMessageCode.SYSTEM_FALLBACK_USED)) {
            return SupplySuggestionExceptionState.WARNING;
        }
        return SupplySuggestionExceptionState.READY;
    }

    private MrpRequirementStatus determineStatus(Item item, BomHeader activeBom, BigDecimal netRequiredQuantity) {
        if (netRequiredQuantity.compareTo(BigDecimal.ZERO) == 0) {
            return MrpRequirementStatus.COVERED;
        }
        if (canHaveBom(item) && activeBom == null) {
            return MrpRequirementStatus.BOM_MISSING;
        }
        return MrpRequirementStatus.SHORTAGE;
    }

    private String noteFor(MrpRequirementStatus status, Item item) {
        if (status == MrpRequirementStatus.BOM_MISSING) {
            return "No active BOM found for manufacturable item " + item.getCode();
        }
        return null;
    }

    private boolean canHaveBom(Item item) {
        return item.getType() == ItemType.WIP || item.getType() == ItemType.FINISHED_GOOD;
    }

    private BigDecimal positiveDifference(BigDecimal left, BigDecimal right) {
        BigDecimal difference = left.subtract(right);
        return difference.compareTo(BigDecimal.ZERO) > 0 ? difference : BigDecimal.ZERO;
    }

    private BigDecimal max(BigDecimal left, BigDecimal right) {
        return left.compareTo(right) >= 0 ? left : right;
    }

    /**
     * One top-level row of a run: the demand, the quantity to plan for it, and an optional netting
     * warehouse chosen for the run. The standard run plans {@code requiredQuantity} as it always did.
     */
    public record TopLevelDemand(PlanningDemand demand, BigDecimal quantity, Warehouse warehouse) {}

    public record MrpCalculationResult(
            List<RequirementDraft> requirements,
            List<SuggestionDraft> suggestions
    ) {}

    public record RequirementDraft(
            RequirementDraft parent,
            PlanningDemand sourceDemand,
            Item item,
            Warehouse warehouse,
            int level,
            BigDecimal grossRequiredQuantity,
            BigDecimal availableQuantity,
            BigDecimal reservedQuantity,
            BigDecimal openSupplyQuantity,
            BigDecimal safetyStockQuantity,
            /** Coverage left for this line after earlier lines took theirs — see B77. */
            BigDecimal projectedAvailableQuantity,
            BigDecimal netRequiredQuantity,
            LocalDate dueDate,
            MrpRequirementStatus status,
            String note,
            LocalDate suggestedOrderDate,
            PlanningSettingSource settingSource,
            int excludedLotCount,
            WarehouseResolutionSource warehouseResolutionSource,
            PlanningMessageCode warehouseBlockingMessage
    ) {
        public RequirementDraft(RequirementDraft parent, PlanningDemand sourceDemand, Item item,
                                Warehouse warehouse, int level, BigDecimal grossRequiredQuantity,
                                BigDecimal availableQuantity, BigDecimal reservedQuantity,
                                BigDecimal openSupplyQuantity, BigDecimal safetyStockQuantity,
                                BigDecimal projectedAvailableQuantity, BigDecimal netRequiredQuantity,
                                LocalDate dueDate, MrpRequirementStatus status, String note,
                                LocalDate suggestedOrderDate, PlanningSettingSource settingSource,
                                int excludedLotCount) {
            this(parent, sourceDemand, item, warehouse, level, grossRequiredQuantity,
                    availableQuantity, reservedQuantity, openSupplyQuantity, safetyStockQuantity,
                    projectedAvailableQuantity, netRequiredQuantity, dueDate, status, note,
                    suggestedOrderDate, settingSource, excludedLotCount,
                    warehouse == null ? WarehouseResolutionSource.UNRESOLVED
                            : WarehouseResolutionSource.DEMAND_WAREHOUSE,
                    null);
        }
    }

    public record SuggestionDraft(
            RequirementDraft requirement,
            SupplySuggestionType suggestionType,
            SupplySuggestionExceptionState exceptionState,
            List<PlanningMessageCode> messages,
            /** Frozen routing snapshot (spec §2.4); null for BUY and for blocked MAKE proposals. */
            String sourceRoutingCode,
            String sourceRoutingVersion
    ) {}

    private record RequirementSeed(
            RequirementDraft parent,
            PlanningDemand sourceDemand,
            Item item,
            Warehouse warehouse,
            BigDecimal grossRequiredQuantity,
            LocalDate dueDate,
            int level,
            LinkedHashSet<UUID> path,
            WarehouseResolutionSource warehouseResolutionSource,
            PlanningMessageCode warehouseBlockingMessage
    ) {}

    private record WarehouseScopeKey(UUID warehouseId) {}

    private record ItemScopeKey(UUID itemId, UUID warehouseId) {}

    private record LevelSupplySnapshot(
            Map<RequirementSeed, PlanningInventoryQuantity> inventoryBySeed,
            Map<RequirementSeed, BigDecimal> openSupplyBySeed
    ) {}
}
