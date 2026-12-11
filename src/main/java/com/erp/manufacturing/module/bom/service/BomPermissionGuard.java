package com.erp.manufacturing.module.bom.service;

import com.erp.manufacturing.module.organization.security.PermissionGuard;
import com.erp.manufacturing.module.bom.repository.BomHeaderRepository;
import com.erp.manufacturing.module.bom.repository.BomLineRepository;
import com.erp.manufacturing.module.inventory.service.ItemLookupService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component("bomPermissionGuard")
@RequiredArgsConstructor
public class BomPermissionGuard {

    private final BomHeaderRepository bomHeaderRepository;
    private final BomLineRepository bomLineRepository;
    private final ItemLookupService itemLookupService;
    private final PermissionGuard permissionGuard;

    @Transactional(readOnly = true)
    public boolean hasBomAccess(Authentication authentication, String permissionCode, UUID bomId) {
        if (bomId == null) {
            return false;
        }
        return bomHeaderRepository.findById(bomId)
                .map(bom -> permissionGuard.hasResourceAccess(
                        authentication,
                        permissionCode,
                        "COMPANY",
                        bom.getCompany().getCompanyId()))
                .orElse(false);
    }

    /**
     * FX-1211: READING a BOM is allowed to a user assigned to the BOM's company <em>or to one of its plants</em> — a
     * plant planner opens the BOMs its plant produces from, the same rule as items (B110), customers (B288) and
     * suppliers (B289). Writes keep {@link #hasBomAccess}.
     */
    @Transactional(readOnly = true)
    public boolean hasBomReadAccess(Authentication authentication, String permissionCode, UUID bomId) {
        if (bomId == null) {
            return false;
        }
        return bomHeaderRepository.findById(bomId)
                .map(bom -> permissionGuard.hasCompanyOrPlantAccess(
                        authentication, permissionCode, bom.getCompany().getCompanyId()))
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean hasBomLineAccess(Authentication authentication, String permissionCode, UUID lineId) {
        if (lineId == null) {
            return false;
        }
        return bomLineRepository.findById(lineId)
                .map(line -> permissionGuard.hasResourceAccess(
                        authentication,
                        permissionCode,
                        "COMPANY",
                        line.getBom().getCompany().getCompanyId()))
                .orElse(false);
    }

    /** FX-1211: reading the active BOM of an item, same company-or-plant rule as {@link #hasBomReadAccess}. */
    @Transactional(readOnly = true)
    public boolean hasItemBomReadAccess(Authentication authentication, String permissionCode, UUID itemId) {
        if (itemId == null) {
            return false;
        }
        try {
            return permissionGuard.hasCompanyOrPlantAccess(
                    authentication,
                    permissionCode,
                    itemLookupService.getItem(itemId).getCompany().getCompanyId());
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
