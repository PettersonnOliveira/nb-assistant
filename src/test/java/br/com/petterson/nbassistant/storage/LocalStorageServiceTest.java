package br.com.petterson.nbassistant.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void uploadCreatesDirectoriesUnderConfiguredBaseDirectory() throws Exception {
        LocalStorageService storageService = new LocalStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "guide.pdf", "application/pdf", "test".getBytes());

        Path storedFile = Path.of(storageService.upload(file, "COMPLIANCE/document.pdf"));

        assertThat(storedFile).isEqualTo(tempDir.resolve("COMPLIANCE/document.pdf"));
        assertThat(Files.readString(storedFile)).isEqualTo("test");
    }

    @Test
    void uploadRejectsDestinationsOutsideConfiguredBaseDirectory() {
        LocalStorageService storageService = new LocalStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "guide.pdf", "application/pdf", "test".getBytes());

        assertThatThrownBy(() -> storageService.upload(file, "../../outside.pdf"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
