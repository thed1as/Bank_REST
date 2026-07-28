package com.example.bankcards.util;

import java.security.SecureRandom;

public class CardNumberGenerator {
    private static final SecureRandom random = new SecureRandom();
    private static final String default_bin = "400000";

    public static String generateCardNumber() {
        StringBuilder sb = new StringBuilder(default_bin);

        for(int i = 0; i < 9; i++) {
            sb.append(random.nextInt(10));
        }

        int checkDigit = calculateLunCheckDigit(sb.toString());
        sb.append(checkDigit);

        return sb.toString();
    }

    private static int calculateLunCheckDigit(String number) {
        int sum = 0;
        boolean alternate = true;

        for(int i = number.length() - 1; i >= 0; i--) {
            int n = Integer.parseInt(number.substring(i, i + 1));
            if(alternate) {
                n*=2;
                if(n>9){
                    n-=9;
                }
            }
            sum += n;
            alternate = !alternate;
        }

        return (10 - (sum % 10)) % 10;
    }


}
