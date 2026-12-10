package com.consulos.rbac;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * Ancien overlay matrice unique sur {@code AdminRoleService.list()}.
 * Hypothèse a : la DB est la source prioritaire des permissions — passthrough.
 */
@Aspect
@Component
public class AdminRolePermissionsOverlayAspect {

    @Around("execution(* com.consulos.administration.AdminRoleService.list(..))")
    public Object overlayUnifiedPermissions(ProceedingJoinPoint joinPoint) throws Throwable {
        return joinPoint.proceed();
    }
}
