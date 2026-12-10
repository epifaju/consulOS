package com.consulos.document.storage;

import com.consulos.document.MinioStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;

/**
 * Planifie la suppression d'objets MinIO après commit de la transaction courante.
 * Évite de perdre des objets si le rollback DB intervient après un delete MinIO précoce.
 * En cas d'échec after-commit : warn uniquement (pas de rollback DB).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MinioAfterCommitDeletionService {

    private final MinioStorageService minioStorageService;

    public void deleteAfterCommit(Collection<String> objectKeys) {
        List<String> keys = objectKeys.stream()
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (keys.isEmpty()) {
            return;
        }

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteAllQuietly(keys);
                }
            });
            return;
        }

        deleteAllQuietly(keys);
    }

    private void deleteAllQuietly(List<String> keys) {
        for (String key : keys) {
            try {
                minioStorageService.deleteFile(key);
            } catch (RuntimeException ex) {
                log.warn("Objet MinIO non supprimé après commit (clé masquée): {}", ex.getMessage());
            }
        }
    }
}
