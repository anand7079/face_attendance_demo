package com.mashcod.attendance.face.service;

import com.mashcod.attendance.face.config.FaceEncryptionProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FaceEncryptionServiceTest {

    private FaceEncryptionService createService(String key, String keyVersion) {
        FaceEncryptionProperties props = new FaceEncryptionProperties(key, keyVersion);
        return new FaceEncryptionService(props);
    }

    @Test
    void encryptAndDecryptRoundTrip() {
        FaceEncryptionService service = createService("test-key-1234567890123456", "v1");
        String plaintext = "[0.1, 0.2, 0.3, 0.4]";
        String ciphertext = service.encrypt(plaintext);
        assertThat(ciphertext).isNotNull();
        assertThat(ciphertext).isNotEqualTo(plaintext);
        String decrypted = service.decrypt(ciphertext);
        assertThat(decrypted).isEqualTo(plaintext);
    }

    @Test
    void encryptDifferentKeysProduceDifferentCiphertext() {
        FaceEncryptionService service1 = createService("key-aaaaaaaaaaaaaaaa", "v1");
        FaceEncryptionService service2 = createService("key-bbbbbbbbbbbbbbbb", "v1");
        String plaintext = "[0.1, 0.2]";
        String ct1 = service1.encrypt(plaintext);
        String ct2 = service2.encrypt(plaintext);
        assertThat(ct1).isNotEqualTo(ct2);
    }

    @Test
    void decryptWithWrongKeyFails() {
        FaceEncryptionService service1 = createService("key-aaaaaaaaaaaaaaaa", "v1");
        FaceEncryptionService service2 = createService("key-bbbbbbbbbbbbbbbb", "v1");
        String ciphertext = service1.encrypt("[0.1, 0.2]");
        assertThatThrownBy(() -> service2.decrypt(ciphertext))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void getKeyVersionReturnsConfiguredVersion() {
        FaceEncryptionService service = createService("test-key-1234567890123456", "v2");
        assertThat(service.getKeyVersion()).isEqualTo("v2");
    }

    @Test
    void encryptNullReturnsNull() {
        FaceEncryptionService service = createService("test-key-1234567890123456", "v1");
        assertThat(service.encrypt(null)).isNull();
    }

    @Test
    void decryptNullReturnsNull() {
        FaceEncryptionService service = createService("test-key-1234567890123456", "v1");
        assertThat(service.decrypt(null)).isNull();
    }
}
