package com.example.bankcards.mapper;

import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.Card;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface CardMapper {

    @Mapping(target = "cardNumber", source = "lastFour", qualifiedByName = "maskCardNumber")
    @Mapping(source = "user.username", target = "ownerName")
    CardResponse toCardResponse(Card card);

    @Named("maskCardNumber")
    default String maskCardNumber(String lastNumber) {
        return "**** **** **** " + lastNumber;
    }
}
