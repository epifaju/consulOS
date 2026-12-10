package com.consulos.document.storage;

import com.consulos.document.MinioStorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MinioAfterCommitDeletionServiceTest {

    @Mock
    private MinioStorageService minioStorageService;

    @InjectMocks
    private MinioAfterCommitDeletionService service;

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void deleteAfterCommit_withoutActiveTransaction_deletesImmediately() {
        service.deleteAfterCommit(List.of("orgs/x/a.pdf", "", "orgs/x/a.pdf", "orgs/x/b.pdf"));

        verify(minioStorageService).deleteFile("orgs/x/a.pdf");
        verify(minioStorageService).deleteFile("orgs/x/b.pdf");
    }

    @Test
    void deleteAfterCommit_withActiveTransaction_deletesOnlyAfterCommit() {
        TransactionSynchronizationManager.initSynchronization();

        service.deleteAfterCommit(List.of("orgs/x/file.pdf"));
        verify(minioStorageService, never()).deleteFile("orgs/x/file.pdf");

        for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
            sync.afterCommit();
        }

        verify(minioStorageService).deleteFile("orgs/x/file.pdf");
    }

    @Test
    void deleteAfterCommit_whenMinioFails_doesNotPropagate() {
        doThrow(new RuntimeException("minio down")).when(minioStorageService).deleteFile("orgs/x/fail.pdf");

        service.deleteAfterCommit(List.of("orgs/x/fail.pdf"));

        verify(minioStorageService).deleteFile("orgs/x/fail.pdf");
    }
}
