package com.erp.manufacturing.module.purchasing.service;

import com.erp.manufacturing.module.inventory.domain.Item;
import com.erp.manufacturing.module.inventory.service.ItemLookupService;
import com.erp.manufacturing.module.organization.domain.Company;
import com.erp.manufacturing.module.organization.domain.OrganizationStatus;
import com.erp.manufacturing.module.organization.security.PermissionGuard;
import com.erp.manufacturing.module.purchasing.domain.Supplier;
import com.erp.manufacturing.module.purchasing.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * FX-1207: supplier READS resolve to the owning company and accept a grant on the company OR one of its plants
 * (like items B110, customers B288); supplier WRITES keep the company-only rule.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("PurchasingPermissionGuard — supplier read scope")
class PurchasingPermissionGuardTest {

    @Mock PermissionGuard permissionGuard;
    @Mock ItemLookupService itemLookupService;
    @Mock SupplierRepository supplierRepository;
    @Mock ItemSupplierRepository itemSupplierRepository;
    @Mock PurchaseRequisitionRepository purchaseRequisitionRepository;
    @Mock PurchaseOrderRepository purchaseOrderRepository;
    @Mock GoodsReceiptRepository goodsReceiptRepository;

    PurchasingPermissionGuard guard;
    final Authentication authentication = new UsernamePasswordAuthenticationToken("buyer", null, List.of());
    final Company company = Company.builder().companyId(UUID.randomUUID()).code("ACME").name("ACME")
            .status(OrganizationStatus.ACTIVE).build();

    @BeforeEach
    void setUp() {
        guard = new PurchasingPermissionGuard(permissionGuard, itemLookupService, supplierRepository,
                itemSupplierRepository, purchaseRequisitionRepository, purchaseOrderRepository, goodsReceiptRepository);
    }

    @Test
    void hasSupplierReadAccess_acceptsTheCompanyOrOneOfItsPlants_notTheCompanyOnlyRule() {
        Supplier supplier = Supplier.builder().supplierId(UUID.randomUUID()).company(company).code("SUP")
                .name("Supplier").build();
        when(supplierRepository.findWithCompanyBySupplierId(supplier.getSupplierId())).thenReturn(Optional.of(supplier));
        when(permissionGuard.hasCompanyOrPlantAccess(authentication, "PERM_SUPPLIER_READ", company.getCompanyId()))
                .thenReturn(true);

        assertThat(guard.hasSupplierReadAccess(authentication, "PERM_SUPPLIER_READ", supplier.getSupplierId())).isTrue();
        verify(permissionGuard).hasCompanyOrPlantAccess(authentication, "PERM_SUPPLIER_READ", company.getCompanyId());
        verify(permissionGuard, never()).hasResourceAccess(any(), any(), any(), any());
    }

    @Test
    void hasSupplierReadAccess_unknownOrNullSupplierIsDenied() {
        UUID supplierId = UUID.randomUUID();
        when(supplierRepository.findWithCompanyBySupplierId(supplierId)).thenReturn(Optional.empty());

        assertThat(guard.hasSupplierReadAccess(authentication, "PERM_SUPPLIER_READ", supplierId)).isFalse();
        assertThat(guard.hasSupplierReadAccess(authentication, "PERM_SUPPLIER_READ", null)).isFalse();
        verifyNoInteractions(permissionGuard);
    }

    @Test
    void hasItemSuppliersReadAccess_resolvesTheItemToItsCompany_companyOrPlantRule() {
        Item item = Item.builder().itemId(UUID.randomUUID()).company(company).build();
        when(itemLookupService.getItem(item.getItemId())).thenReturn(item);
        when(permissionGuard.hasCompanyOrPlantAccess(authentication, "PERM_SUPPLIER_READ", company.getCompanyId()))
                .thenReturn(false);

        assertThat(guard.hasItemSuppliersReadAccess(authentication, "PERM_SUPPLIER_READ", item.getItemId())).isFalse();
        verify(permissionGuard).hasCompanyOrPlantAccess(authentication, "PERM_SUPPLIER_READ", company.getCompanyId());
        verify(permissionGuard, never()).hasResourceAccess(any(), any(), any(), any());
        assertThat(guard.hasItemSuppliersReadAccess(authentication, "PERM_SUPPLIER_READ", null)).isFalse();
    }

    /** Writes are unchanged: a supplier is still MANAGED on its company only. */
    @Test
    void hasSupplierAccess_keepsTheCompanyOnlyRule() {
        Supplier supplier = Supplier.builder().supplierId(UUID.randomUUID()).company(company).code("SUP")
                .name("Supplier").build();
        when(supplierRepository.findWithCompanyBySupplierId(supplier.getSupplierId())).thenReturn(Optional.of(supplier));

        guard.hasSupplierAccess(authentication, "PERM_SUPPLIER_MANAGE", supplier.getSupplierId());

        verify(permissionGuard).hasResourceAccess(authentication, "PERM_SUPPLIER_MANAGE", "COMPANY", company.getCompanyId());
        verify(permissionGuard, never()).hasCompanyOrPlantAccess(any(), any(), any());
    }
}
