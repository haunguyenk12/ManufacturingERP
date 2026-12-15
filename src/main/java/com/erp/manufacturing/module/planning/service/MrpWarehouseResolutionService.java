package com.erp.manufacturing.module.planning.service;

import com.erp.manufacturing.module.organization.service.OrganizationLookupService;
import com.erp.manufacturing.module.inventory.service.ItemLookupService;
import com.erp.manufacturing.module.inventory.domain.Item;
import com.erp.manufacturing.module.inventory.domain.ItemType;
import com.erp.manufacturing.module.inventory.domain.ItemWarehouseSetting;
import com.erp.manufacturing.module.organization.domain.Plant;
import com.erp.manufacturing.module.organization.domain.Warehouse;
import com.erp.manufacturing.module.organization.domain.WarehouseType;
import com.erp.manufacturing.module.planning.domain.PlanningMessageCode;
import com.erp.manufacturing.module.planning.domain.WarehouseResolutionSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Deterministic DEC-03 warehouse policy. It never selects an arbitrary first row. */
@Service
@RequiredArgsConstructor
public class MrpWarehouseResolutionService {

    public enum Role { SUPPLY, OUTPUT }

    private final OrganizationLookupService organizationLookupService;
    private final ItemLookupService itemLookupService;

    /**
     * PF-1: reads what {@link #resolve(Context, Item, Role)} needs for many items in two queries — the plant's
     * warehouses (first, so the settings' warehouse associations come from the persistence context) and the
     * item–warehouse settings of every item. MRP prepares one context per BOM level; resolving per component
     * cost two queries each, and every query auto-flushed a persistence context that grows through the run.
     */
    public Context prepare(Plant plant, Collection<UUID> itemIds) {
        List<Warehouse> activeWarehouses = organizationLookupService.findWarehousesInPlant(plant.getPlantId()).stream()
                .filter(Warehouse::isActive)
                .toList();
        if (activeWarehouses.size() == 1 || itemIds.isEmpty()) {
            return new Context(activeWarehouses, Map.of());
        }
        Map<UUID, List<ItemWarehouseSetting>> settingsByItem = itemLookupService
                .findActiveWarehouseSettingsInPlant(itemIds, plant.getPlantId())
                .stream()
                .collect(Collectors.groupingBy(setting -> setting.getItem().getItemId()));
        return new Context(activeWarehouses, settingsByItem);
    }

    /** One item on its own (two queries). The MRP run uses {@link #prepare} and the context form. */
    public Resolution resolve(Plant plant, Item item, Role role) {
        return resolve(prepare(plant, List.of(item.getItemId())), item, role);
    }

    /** The DEC-03 ladder on data already read: no query. An item outside the context counts as having no setting. */
    public Resolution resolve(Context context, Item item, Role role) {
        List<Warehouse> activeWarehouses = context.activeWarehouses();
        if (activeWarehouses.size() == 1) {
            return Resolution.resolved(activeWarehouses.get(0), WarehouseResolutionSource.SINGLE_ACTIVE_WAREHOUSE);
        }

        List<ItemWarehouseSetting> settings = context.settingsByItem()
                .getOrDefault(item.getItemId(), List.of())
                .stream()
                .filter(setting -> setting.getWarehouse().isActive())
                .toList();
        List<ItemWarehouseSetting> defaults = settings.stream()
                .filter(setting -> role == Role.SUPPLY ? setting.isDefaultSupply() : setting.isDefaultOutput())
                .toList();
        if (defaults.size() == 1) {
            return Resolution.resolved(defaults.get(0).getWarehouse(), WarehouseResolutionSource.ITEM_WAREHOUSE_DEFAULT);
        }
        if (defaults.size() > 1 || settings.size() > 1) {
            return Resolution.blocked(PlanningMessageCode.AMBIGUOUS_WAREHOUSE_POLICY);
        }
        if (settings.size() == 1) {
            return Resolution.resolved(settings.get(0).getWarehouse(), WarehouseResolutionSource.ITEM_WAREHOUSE_ONLY);
        }

        WarehouseType expectedType = expectedType(item.getType());
        List<Warehouse> typeMatches = activeWarehouses.stream()
                .filter(warehouse -> warehouse.getType() == expectedType)
                .toList();
        if (typeMatches.size() == 1) {
            return Resolution.resolved(typeMatches.get(0), WarehouseResolutionSource.WAREHOUSE_TYPE_FALLBACK);
        }
        if (typeMatches.size() > 1) {
            return Resolution.blocked(PlanningMessageCode.AMBIGUOUS_WAREHOUSE_POLICY);
        }
        return Resolution.blocked(PlanningMessageCode.MISSING_WAREHOUSE_POLICY);
    }

    private WarehouseType expectedType(ItemType itemType) {
        return switch (itemType) {
            case RAW_MATERIAL, CONSUMABLE -> WarehouseType.RAW_MATERIAL;
            case WIP -> WarehouseType.WIP;
            case FINISHED_GOOD -> WarehouseType.FINISHED_GOODS;
            case SERVICE -> WarehouseType.GENERAL;
        };
    }

    /** The plant's ACTIVE warehouses and the ACTIVE item–warehouse settings of the prepared items. */
    public record Context(List<Warehouse> activeWarehouses, Map<UUID, List<ItemWarehouseSetting>> settingsByItem) {
    }

    public record Resolution(Warehouse warehouse,
                             WarehouseResolutionSource source,
                             PlanningMessageCode blockingMessage) {
        static Resolution resolved(Warehouse warehouse, WarehouseResolutionSource source) {
            return new Resolution(warehouse, source, null);
        }

        static Resolution blocked(PlanningMessageCode message) {
            return new Resolution(null, WarehouseResolutionSource.UNRESOLVED, message);
        }

        public boolean isBlocked() {
            return blockingMessage != null;
        }

        public boolean usedFallback() {
            return source == WarehouseResolutionSource.SINGLE_ACTIVE_WAREHOUSE
                    || source == WarehouseResolutionSource.WAREHOUSE_TYPE_FALLBACK;
        }
    }
}
