package com.erp.manufacturing.module.purchasing.service;

import com.erp.manufacturing.module.organization.security.PermissionGuard;
import com.erp.manufacturing.module.inventory.service.ItemLookupService;
import com.erp.manufacturing.module.organization.domain.Company;
import com.erp.manufacturing.module.organization.domain.OrganizationStatus;
import com.erp.manufacturing.module.organization.service.OrganizationLookupService;
import com.erp.manufacturing.module.purchasing.domain.Supplier;
import com.erp.manufacturing.module.purchasing.dto.CompanySupplierCreateRequest;
import com.erp.manufacturing.module.purchasing.dto.SupplierCreateRequest;
import com.erp.manufacturing.module.purchasing.mapper.PurchasingMapper;
import com.erp.manufacturing.module.purchasing.repository.ItemSupplierRepository;
import com.erp.manufacturing.module.purchasing.repository.SupplierRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(PurchasingMethodSecurityTest.Config.class)
@DisplayName("Purchasing method security")
class PurchasingMethodSecurityTest {

    @Autowired SupplierService supplierService;
    @Autowired PermissionGuard permissionGuard;
    @Autowired SupplierRepository supplierRepository;
    @Autowired OrganizationLookupService organizationLookupService;
    @Autowired PurchasingPermissionGuard purchasingPermissionGuard;
    @Autowired ItemSupplierRepository itemSupplierRepository;

    @BeforeEach
    void setUp() {
        reset(permissionGuard, supplierRepository, organizationLookupService, purchasingPermissionGuard,
                itemSupplierRepository);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user", null, java.util.List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createSupplier_deniedWhenMissingPermission() {
        UUID companyId = UUID.randomUUID();
        when(permissionGuard.hasResourceAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq("COMPANY"), eq(companyId)))
                .thenReturn(false);

        assertThatThrownBy(() -> supplierService.create(new SupplierCreateRequest(
                companyId, "SUP", "Supplier", null, null, null, null, null, null)))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(supplierRepository);
        verify(permissionGuard).hasResourceAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq("COMPANY"), eq(companyId));
    }

    /** FX-1207: reading one supplier goes through the company-or-plant read guard, not the company-only one. */
    @Test
    void getSupplier_deniedWhenSupplierReadMissing() {
        UUID supplierId = UUID.randomUUID();
        when(purchasingPermissionGuard.hasSupplierReadAccess(any(), eq("PERM_SUPPLIER_READ"), eq(supplierId)))
                .thenReturn(false);

        assertThatThrownBy(() -> supplierService.get(supplierId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(supplierRepository);
        verify(purchasingPermissionGuard).hasSupplierReadAccess(any(), eq("PERM_SUPPLIER_READ"), eq(supplierId));
        verify(purchasingPermissionGuard, never()).hasSupplierAccess(any(), any(), any());
    }

    @Test
    void getSupplier_allowedForAPlantScopedReader() {
        Supplier supplier = supplier();
        UUID supplierId = supplier.getSupplierId();
        when(purchasingPermissionGuard.hasSupplierReadAccess(any(), eq("PERM_SUPPLIER_READ"), eq(supplierId)))
                .thenReturn(true);
        when(supplierRepository.findWithCompanyBySupplierId(supplierId)).thenReturn(java.util.Optional.of(supplier));

        assertThatCode(() -> supplierService.get(supplierId)).doesNotThrowAnyException();
    }

    /** FX-1207: the catalogue asks for the company OR one of its plants (like items B110, customers B288). */
    @Test
    void listSuppliers_deniedWhenSupplierReadMissingOnTheCompanyAndItsPlants() {
        UUID companyId = UUID.randomUUID();
        when(permissionGuard.hasCompanyOrPlantAccess(any(), eq("PERM_SUPPLIER_READ"), eq(companyId)))
                .thenReturn(false);

        assertThatThrownBy(() -> supplierService.list(companyId, null, null, PageRequest.of(0, 20)))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(supplierRepository, organizationLookupService);
        verify(permissionGuard).hasCompanyOrPlantAccess(any(), eq("PERM_SUPPLIER_READ"), eq(companyId));
        verify(permissionGuard, never()).hasResourceAccess(any(), any(), any(), any());
    }

    @Test
    void listSuppliers_allowedForAPlantScopedReader_ofTheCompany() {
        UUID companyId = UUID.randomUUID();
        when(permissionGuard.hasCompanyOrPlantAccess(any(), eq("PERM_SUPPLIER_READ"), eq(companyId)))
                .thenReturn(true);
        when(supplierRepository.search(eq(companyId), isNull(), isNull(), any())).thenReturn(Page.empty());

        assertThatCode(() -> supplierService.list(companyId, null, null, PageRequest.of(0, 20)))
                .doesNotThrowAnyException();
    }

    @Test
    void listItemSuppliers_deniedWhenSupplierReadMissingOnTheItemsCompanyAndItsPlants() {
        UUID itemId = UUID.randomUUID();
        when(purchasingPermissionGuard.hasItemSuppliersReadAccess(any(), eq("PERM_SUPPLIER_READ"), eq(itemId)))
                .thenReturn(false);

        assertThatThrownBy(() -> supplierService.listItemSuppliers(itemId, PageRequest.of(0, 20)))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(itemSupplierRepository);
        verify(purchasingPermissionGuard).hasItemSuppliersReadAccess(any(), eq("PERM_SUPPLIER_READ"), eq(itemId));
        verify(purchasingPermissionGuard, never()).hasItemAccess(any(), any(), any());
    }

    @Test
    void listItemSuppliers_allowedForAPlantScopedReader() {
        UUID itemId = UUID.randomUUID();
        when(purchasingPermissionGuard.hasItemSuppliersReadAccess(any(), eq("PERM_SUPPLIER_READ"), eq(itemId)))
                .thenReturn(true);
        when(itemSupplierRepository.findByItemItemId(eq(itemId), any())).thenReturn(Page.empty());

        assertThatCode(() -> supplierService.listItemSuppliers(itemId, PageRequest.of(0, 20)))
                .doesNotThrowAnyException();
    }

    private static Supplier supplier() {
        Company company = Company.builder().companyId(UUID.randomUUID()).code("ACME").name("ACME")
                .status(OrganizationStatus.ACTIVE).build();
        return Supplier.builder().supplierId(UUID.randomUUID()).company(company).code("SUP").name("Supplier").build();
    }

    @Test
    void createSupplier_allowedWhenPermissionPresent() {
        UUID companyId = UUID.randomUUID();
        Company company = Company.builder()
                .companyId(companyId)
                .code("ACME")
                .name("ACME")
                .status(OrganizationStatus.ACTIVE)
                .build();
        when(permissionGuard.hasResourceAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq("COMPANY"), eq(companyId)))
                .thenReturn(true);
        when(organizationLookupService.getActiveCompany(companyId)).thenReturn(company);
        when(supplierRepository.existsByCompanyCompanyIdAndCode(companyId, "SUP")).thenReturn(false);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatCode(() -> supplierService.create(new SupplierCreateRequest(
                companyId, "SUP", "Supplier", null, null, null, null, null, null)))
                .doesNotThrowAnyException();
    }

    /**
     * G2-2: the company-path create carries its own guard. Both the deny branch and the allow branch
     * pin the exact permission string and the path company id.
     */
    @Test
    void createForCompany_deniedWhenSupplierManageMissingOnThePathCompany() {
        UUID companyId = UUID.randomUUID();
        when(permissionGuard.hasResourceAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq("COMPANY"), eq(companyId)))
                .thenReturn(false);

        assertThatThrownBy(() -> supplierService.createForCompany(companyId, new CompanySupplierCreateRequest(
                "SUP", "Supplier", null, null, null, null, null, null)))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(supplierRepository, organizationLookupService);
        verify(permissionGuard).hasResourceAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq("COMPANY"), eq(companyId));
    }

    @Test
    void createForCompany_allowedWhenSupplierManagePresentOnThePathCompany() {
        UUID companyId = UUID.randomUUID();
        Company company = Company.builder().companyId(companyId).code("ACME").name("ACME")
                .status(OrganizationStatus.ACTIVE).build();
        when(permissionGuard.hasResourceAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq("COMPANY"), eq(companyId)))
                .thenReturn(true);
        when(organizationLookupService.getActiveCompany(companyId)).thenReturn(company);
        when(supplierRepository.existsByCompanyCompanyIdAndCode(companyId, "SUP")).thenReturn(false);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatCode(() -> supplierService.createForCompany(companyId, new CompanySupplierCreateRequest(
                "SUP", "Supplier", null, null, null, null, null, null)))
                .doesNotThrowAnyException();
        verify(permissionGuard).hasResourceAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq("COMPANY"), eq(companyId));
    }

    @Test
    void activate_deniedWhenSupplierManageMissingOnTheRecord() {
        UUID supplierId = UUID.randomUUID();
        when(purchasingPermissionGuard.hasSupplierAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq(supplierId)))
                .thenReturn(false);

        assertThatThrownBy(() -> supplierService.activate(supplierId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(supplierRepository);
        verify(purchasingPermissionGuard).hasSupplierAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq(supplierId));
    }

    @Test
    void activate_allowedWhenSupplierManagePresentOnTheRecord() {
        UUID supplierId = UUID.randomUUID();
        Company company = Company.builder().companyId(UUID.randomUUID()).code("ACME").name("ACME")
                .status(OrganizationStatus.ACTIVE).build();
        Supplier supplier = Supplier.builder().supplierId(supplierId).company(company).code("SUP").name("Supplier")
                .build();
        when(purchasingPermissionGuard.hasSupplierAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq(supplierId)))
                .thenReturn(true);
        when(supplierRepository.findWithCompanyBySupplierId(supplierId)).thenReturn(java.util.Optional.of(supplier));
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatCode(() -> supplierService.activate(supplierId)).doesNotThrowAnyException();
        verify(purchasingPermissionGuard).hasSupplierAccess(any(), eq("PERM_SUPPLIER_MANAGE"), eq(supplierId));
    }

    @Configuration
    @EnableMethodSecurity
    static class Config {

        @Bean
        SupplierService supplierService(SupplierRepository supplierRepository,
                                        ItemSupplierRepository itemSupplierRepository,
                                        OrganizationLookupService organizationLookupService,
                                        ItemLookupService itemLookupService,
                                        PurchasingMapper mapper) {
            return new SupplierService(
                    supplierRepository,
                    itemSupplierRepository,
                    organizationLookupService,
                    itemLookupService,
                    mapper);
        }

        @Bean(name = "permissionGuard")
        PermissionGuard permissionGuard() {
            return mock(PermissionGuard.class);
        }

        @Bean(name = "purchasingPermissionGuard")
        PurchasingPermissionGuard purchasingPermissionGuard() {
            return mock(PurchasingPermissionGuard.class);
        }

        @Bean
        SupplierRepository supplierRepository() {
            return mock(SupplierRepository.class);
        }

        @Bean
        ItemSupplierRepository itemSupplierRepository() {
            return mock(ItemSupplierRepository.class);
        }

        @Bean
        OrganizationLookupService organizationLookupService() {
            return mock(OrganizationLookupService.class);
        }

        @Bean
        ItemLookupService itemLookupService() {
            return mock(ItemLookupService.class);
        }

        @Bean
        PurchasingMapper purchasingMapper() {
            return new PurchasingMapper();
        }
    }
}
