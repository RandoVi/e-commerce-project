package kood.eshop.orders.entity;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Convert;
import kood.config.EncryptedStringConverter;
import java.io.Serializable;

/**
 * Embeddable address record for shipping and billing information
 * All fields are encrypted at rest using AES-256 encryption
 */
@Embeddable
public record ShippingAddress(
                @Convert(converter = EncryptedStringConverter.class) String firstName,

                @Convert(converter = EncryptedStringConverter.class) String lastName,

                @Convert(converter = EncryptedStringConverter.class) String addressLine1,

                @Convert(converter = EncryptedStringConverter.class) String addressLine2,

                @Convert(converter = EncryptedStringConverter.class) String city,

                @Convert(converter = EncryptedStringConverter.class) String state,

                @Convert(converter = EncryptedStringConverter.class) String postalCode,

                @Convert(converter = EncryptedStringConverter.class) String country,

                @Convert(converter = EncryptedStringConverter.class) String phone) implements Serializable {
}
