package com.eatnow.backend.file.rustfsdev;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RustFsMigrationBackupServiceTest {

    @Test
    void backupCreatesTableInsertsSnapshotAndReturnsCounts() {
        RustFsMigrationMapper mapper = mock(RustFsMigrationMapper.class);
        when(mapper.insertImageUrlBackupSnapshot()).thenReturn(12);
        when(mapper.countImageUrlBackupRows()).thenReturn(29);
        RustFsMigrationBackupService service = new RustFsMigrationBackupService(mapper);

        RustFsMigrationBackupVo result = service.backup();

        assertThat(result.getBackupTableName()).isEqualTo("image_url_migration_backup");
        assertThat(result.getInsertedRows()).isEqualTo(12);
        assertThat(result.getTotalBackupRows()).isEqualTo(29);
        assertThat(result.getMessage()).contains("created");
        inOrder(mapper).verify(mapper).createImageUrlBackupTable();
        inOrder(mapper).verify(mapper).insertImageUrlBackupSnapshot();
        inOrder(mapper).verify(mapper).countImageUrlBackupRows();
    }
}
