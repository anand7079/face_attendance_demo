package com.mashcod.attendance.face.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "face.encryption")
public class FaceEncryptionProperties {

    private final String key;
    private final String keyVersion;

    public FaceEncryptionProperties(String key, String keyVersion) {
        this.key = key;
        this.keyVersion = keyVersion;
    }

    public String getKey() {
        return key;
    }

    public String getKeyVersion() {
        return keyVersion;
    }
}
