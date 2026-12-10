package com.consulos.usager.rgpd.anonymisation;

import com.consulos.common.BusinessException;
import com.consulos.usager.UsagerEntity;
import com.consulos.usager.UsagerRepository;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Bloque update et soft-delete sur un usager déjà anonymisé (droit à l'oubli).
 */
@Aspect
@Component
@RequiredArgsConstructor
public class UsagerAnonymisationImmutabilityAspect {

    private final UsagerRepository usagerRepository;

    @Around("execution(* com.consulos.usager.UsagerService.update(..))"
            + " || execution(* com.consulos.usager.UsagerService.softDelete(..))")
    public Object guardAnonymisedUsager(ProceedingJoinPoint joinPoint) throws Throwable {
        Object[] args = joinPoint.getArgs();
        UUID usagerId = (UUID) args[0];
        UUID organisationId = (UUID) args[args.length - 1];

        UsagerEntity entity = usagerRepository.findById(usagerId)
                .orElseThrow(() -> new BusinessException(
                        "USAGER_NOT_FOUND", "Usager introuvable", HttpStatus.NOT_FOUND));

        if (!organisationId.equals(entity.getOrganisationId())) {
            throw new BusinessException("USAGER_NOT_FOUND", "Usager introuvable", HttpStatus.NOT_FOUND);
        }

        if (entity.getAnonymiseAt() != null) {
            throw new BusinessException(
                    "USAGER_ANONYMISE_IMMUTABLE",
                    "Usager anonymisé : modification interdite",
                    HttpStatus.CONFLICT
            );
        }

        return joinPoint.proceed();
    }
}
