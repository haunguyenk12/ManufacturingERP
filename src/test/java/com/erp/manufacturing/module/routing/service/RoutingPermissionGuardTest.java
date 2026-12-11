package com.erp.manufacturing.module.routing.service;

import com.erp.manufacturing.module.organization.domain.Company;
import com.erp.manufacturing.module.organization.security.PermissionGuard;
import com.erp.manufacturing.module.routing.domain.RoutingHeader;
import com.erp.manufacturing.module.routing.repository.RoutingHeaderRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** FX-1211: routing READS accept a grant on the company OR one of its plants; WRITES keep the company-only rule. */
@DisplayName("RoutingPermissionGuard — routing read scope")
class RoutingPermissionGuardTest {

    private final RoutingHeaderRepository routingHeaderRepository = mock(RoutingHeaderRepository.class);
    private final PermissionGuard permissionGuard = mock(PermissionGuard.class);
    private final RoutingPermissionGuard guard = new RoutingPermissionGuard(routingHeaderRepository, permissionGuard);
    private final Authentication authentication = new UsernamePasswordAuthenticationToken("planner", null, List.of());

    private final UUID routingId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();

    @Test
    void hasRoutingReadAccess_acceptsTheCompanyOrOneOfItsPlants_notTheCompanyOnlyRule() {
        givenRouting();
        when(permissionGuard.hasCompanyOrPlantAccess(authentication, "PERM_ROUTING_READ", companyId)).thenReturn(true);

        assertThat(guard.hasRoutingReadAccess(authentication, "PERM_ROUTING_READ", routingId)).isTrue();
        verify(permissionGuard, never()).hasResourceAccess(any(), any(), any(), any());
    }

    @Test
    void hasRoutingReadAccess_unknownOrNullRoutingIsDenied() {
        when(routingHeaderRepository.findById(routingId)).thenReturn(Optional.empty());

        assertThat(guard.hasRoutingReadAccess(authentication, "PERM_ROUTING_READ", routingId)).isFalse();
        assertThat(guard.hasRoutingReadAccess(authentication, "PERM_ROUTING_READ", null)).isFalse();
        verifyNoInteractions(permissionGuard);
    }

    @Test
    void hasRoutingAccess_usedByWrites_keepsTheCompanyOnlyRule() {
        givenRouting();
        when(permissionGuard.hasResourceAccess(authentication, "PERM_ROUTING_MANAGE", "COMPANY", companyId))
                .thenReturn(true);

        assertThat(guard.hasRoutingAccess(authentication, "PERM_ROUTING_MANAGE", routingId)).isTrue();
        verify(permissionGuard, never()).hasCompanyOrPlantAccess(any(), any(), any());
    }

    private void givenRouting() {
        when(routingHeaderRepository.findById(routingId)).thenReturn(Optional.of(RoutingHeader.builder()
                .routingId(routingId).company(Company.builder().companyId(companyId).build()).build()));
    }
}
