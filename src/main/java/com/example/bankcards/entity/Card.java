package com.example.bankcards.entity;


import com.example.bankcards.entity.enums.Status;
import com.example.bankcards.util.CardNumberCryptoConverter;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SoftDelete;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity @Getter @Setter @Builder
@NoArgsConstructor
@AllArgsConstructor
@SoftDelete(columnName = "is_deleted")
public class Card {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Convert(converter = CardNumberCryptoConverter.class)
    @Column(name = "enc_number", nullable = false)
    private String cardNumber;

    @Column(name = "last_four", length = 4, nullable = false)
    private String lastFour;
    @Column(name = "exp_date")
    private LocalDate expirationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status;

    @Column(precision = 19, scale = 2, name = "balance", nullable = false)
    private BigDecimal balance;

    @Version
    private Long version;

//  Connections
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "userid")
    private User user;
}
