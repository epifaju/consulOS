import { useEffect, useMemo, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { toast } from '@/hooks/use-toast'
import { useAdminRoles, useUpdateRole } from '@/hooks/useAdmin'
import { resolveApiErrorMessage } from '@/lib/apiErrors'
import { roleUpdateRequestSchema, type Role } from '@/types/admin'
import { RBAC_PERMISSION_CATALOG } from '@/utils/rbacMatrix'

interface RoleDraft {
  libelle: string
  permissions: string[]
}

function toDraft(role: Role): RoleDraft {
  return {
    libelle: role.libelle,
    permissions: [...role.permissions],
  }
}

export function RolesPage() {
  const { t } = useTranslation('admin')
  const rolesQuery = useAdminRoles()
  const updateRole = useUpdateRole()
  const [drafts, setDrafts] = useState<Record<string, RoleDraft>>({})

  useEffect(() => {
    if (!rolesQuery.data) {
      return
    }
    const next: Record<string, RoleDraft> = {}
    for (const role of rolesQuery.data) {
      next[role.id] = toDraft(role)
    }
    setDrafts(next)
  }, [rolesQuery.data])

  const permissionCatalog = useMemo(() => {
    const fromRoles = (rolesQuery.data ?? []).flatMap((role) => role.permissions)
    return Array.from(new Set([...RBAC_PERMISSION_CATALOG, ...fromRoles])).sort()
  }, [rolesQuery.data])

  const updateLibelle = (roleId: string, libelle: string) => {
    setDrafts((prev) => {
      const current = prev[roleId]
      if (!current) {
        return prev
      }
      return { ...prev, [roleId]: { ...current, libelle } }
    })
  }

  const togglePermission = (roleId: string, permission: string) => {
    setDrafts((prev) => {
      const current = prev[roleId]
      if (!current) {
        return prev
      }
      const permissions = current.permissions.includes(permission)
        ? current.permissions.filter((item) => item !== permission)
        : [...current.permissions, permission]
      return { ...prev, [roleId]: { ...current, permissions } }
    })
  }

  const handleSave = (role: Role) => {
    const draft = drafts[role.id]
    if (!draft) {
      return
    }
    const parsed = roleUpdateRequestSchema.safeParse({
      libelle: draft.libelle.trim(),
      permissions: draft.permissions,
    })
    if (!parsed.success) {
      toast({
        variant: 'destructive',
        title: t('roles.invalidPermission'),
      })
      return
    }
    updateRole.mutate(
      { id: role.id, dto: parsed.data },
      {
        onSuccess: () => {
          toast({ title: t('roles.saved') })
        },
        onError: (error) => {
          toast({
            variant: 'destructive',
            title: resolveApiErrorMessage(error) || t('roles.forbidden'),
          })
        },
      },
    )
  }

  return (
    <div className="space-y-4">
      <div className="space-y-1">
        <h2 className="text-lg font-semibold">{t('roles.title')}</h2>
        <p className="text-muted-foreground text-sm">{t('roles.edit')}</p>
      </div>
      <div className="grid gap-4 lg:grid-cols-2">
        {(rolesQuery.data ?? []).map((role) => {
          const draft = drafts[role.id] ?? toDraft(role)
          return (
            <Card key={role.id}>
              <CardHeader className="space-y-3">
                <CardTitle className="text-base">{role.libelle}</CardTitle>
                <div className="space-y-1">
                  <Label htmlFor={`role-code-${role.id}`}>{t('roles.code')}</Label>
                  <Input
                    id={`role-code-${role.id}`}
                    value={role.code}
                    readOnly
                    className="font-mono text-xs"
                  />
                  <p className="text-muted-foreground text-xs">{t('roles.codeFrozen')}</p>
                </div>
                <div className="space-y-1">
                  <Label htmlFor={`role-libelle-${role.id}`}>{t('roles.libelle')}</Label>
                  <Input
                    id={`role-libelle-${role.id}`}
                    value={draft.libelle}
                    onChange={(event) => updateLibelle(role.id, event.target.value)}
                  />
                </div>
              </CardHeader>
              <CardContent className="space-y-3">
                <p className="text-sm font-medium">{t('roles.permissions')}</p>
                <div className="max-h-56 space-y-2 overflow-y-auto rounded border p-2">
                  {permissionCatalog.map((permission) => {
                    const checked = draft.permissions.includes(permission)
                    const checkboxId = `role-${role.id}-${permission}`
                    return (
                      <label
                        key={permission}
                        htmlFor={checkboxId}
                        className="flex cursor-pointer items-start gap-2 text-xs"
                      >
                        <input
                          id={checkboxId}
                          type="checkbox"
                          className="mt-0.5 h-4 w-4 accent-primary"
                          checked={checked}
                          onChange={() => togglePermission(role.id, permission)}
                        />
                        <span className="font-mono">{permission}</span>
                      </label>
                    )
                  })}
                </div>
                <Button
                  type="button"
                  size="sm"
                  className="bg-primary"
                  disabled={updateRole.isPending}
                  onClick={() => handleSave(role)}
                >
                  {updateRole.isPending ? t('roles.savePending') : t('roles.save')}
                </Button>
              </CardContent>
            </Card>
          )
        })}
      </div>
    </div>
  )
}

export default RolesPage
