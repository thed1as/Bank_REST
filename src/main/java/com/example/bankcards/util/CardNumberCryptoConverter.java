package com.example.bankcards.util;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Converter
@Component
public class CardNumberCryptoConverter implements AttributeConverter<String, String> {

    private static final String algo = "AES/CBC/PKCS5Padding";
    private static final String algo_key = "AES";
    private static final int iv_size_bites = 16;

    private final SecretKeySpec secretKeySpec;
    private final SecureRandom secureRandom;

    public CardNumberCryptoConverter(@Value("${crypto.secret-key}") String secretKey) {
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) {
            throw new IllegalArgumentException("Secret key must be 16, 24, or 32 bytes long for AES");
        }
        this.secretKeySpec = new SecretKeySpec(keyBytes, algo_key);
        this.secureRandom = new SecureRandom();
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null || attribute.isBlank()) {
            return null;
        }

        try {
            byte[] iv = new byte[iv_size_bites];
            secureRandom.nextBytes(iv);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);

            Cipher cipher = Cipher.getInstance(algo);
            cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivSpec);

            byte[] encryptedBytes = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));

            byte[] combined = new byte[iv_size_bites + encryptedBytes.length];
            System.arraycopy(iv, 0, combined, 0, iv_size_bites);
            System.arraycopy(encryptedBytes, 0, combined, iv_size_bites, encryptedBytes.length);

            return Base64.getEncoder().encodeToString(combined);

        } catch (Exception e) {
            throw new IllegalStateException("Error occurred during card number encryption", e);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }
        try {
            byte[] combined = Base64.getDecoder().decode(dbData);
            if (combined.length <= iv_size_bites) {
                throw new IllegalArgumentException("Invalid encrypted payload length in DB");
            }

            byte[] iv = new byte[iv_size_bites];
            System.arraycopy(combined, 0, iv, 0, iv_size_bites);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);

            int cipherTextLength = combined.length - iv_size_bites;
            byte[] encryptedBytes = new byte[cipherTextLength];
            System.arraycopy(combined, iv_size_bites, encryptedBytes, 0, cipherTextLength);

            Cipher cipher = Cipher.getInstance(algo);
            cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivSpec);
            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);

            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Error occurred card decryption", e);
        }
    }
}