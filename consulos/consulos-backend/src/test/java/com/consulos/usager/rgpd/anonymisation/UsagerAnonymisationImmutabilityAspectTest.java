package com.consulos.usager.rgpd.anonymisation;

import com.consulos.common.BusinessException;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import com.consulos.usager.dto.UsagerUpdateDTO;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsagerAnonymisationImmutabilityAspectTest {

    @Mock
    private UsagerRepository usagerRepository;
    @Mock
    private ProceedingJoinPoint joinPoint;

    @InjectMocks
    private UsagerAnonymisationImmutabilityAspect aspect;

    private UUID usagerId;
    private UUID organisationId;
    private UsagerEntity usager;

    @BeforeEach
    void setUp() {
        usagerId = UUID.randomUUID();
        organisationId = UUID.randomUUID();
        usager = new UsagerEntity();
        usager.setId(usagerId);
        usager.setOrganisationId(organisationId);
        usager.setActif(false);
    }

    @Test
    void update_whenAnonymised_throwsImmutable() throws Throwable {
        usager.setAnonymiseAt(OffsetDateTime.now());
        when(joinPoint.getArgs()).thenReturn(new Object[]{usagerId, emptyUpdate(), organisationId});
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        assertThatThrownBy(() -> aspect.guardAnonymisedUsager(joinPoint))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("USAGER_ANONYMISE_IMMUTABLE");
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                });

        verify(joinPoint, never()).proceed();
    }

    @Test
    void softDelete_whenAnonymised_throwsImmutable() throws Throwable {
        usager.setAnonymiseAt(OffsetDateTime.now());
        when(joinPoint.getArgs()).thenReturn(new Object[]{usagerId, organisationId});
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        assertThatThrownBy(() -> aspect.guardAnonymisedUsager(joinPoint))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getErrorCode()).isEqualTo("USAGER_ANONYMISE_IMMUTABLE");
                });

        verify(joinPoint, never()).proceed();
    }

    @Test
    void update_whenNotAnonymised_proceeds() throws Throwable {
        when(joinPoint.getArgs()).thenReturn(new Object[]{usagerId, emptyUpdate(), organisationId});
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));
        when(joinPoint.proceed()).thenReturn("ok");

        Object result = aspect.guardAnonymisedUsager(joinPoint);

        assertThat(result).isEqualTo("ok");
        verify(joinPoint).proceed();
    }

    @Test
    void update_crossTenant_throwsNotFound() throws Throwable {
        when(joinPoint.getArgs()).thenReturn(new Object[]{usagerId, emptyUpdate(), UUID.randomUUID()});
        when(usagerRepository.findById(usagerId)).thenReturn(Optional.of(usager));

        assertThatThrownBy(() -> aspect.guardAnonymisedUsager(joinPoint))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("USAGER_NOT_FOUND"));

        verify(joinPoint, never()).proceed();
    }

    private static UsagerUpdateDTO emptyUpdate() {
        return new UsagerUpdateDTO(
                null, null, null, null, null, null, null, null, null, null, null
        );
    }
}
