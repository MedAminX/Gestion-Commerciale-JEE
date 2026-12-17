/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyUtils {

    // Monetary constants
    private static final int MONEY_SCALE = 3;

    private static final BigDecimal ONE_HUNDRED =
            new BigDecimal("100");

    // Prevent instantiation
    private MoneyUtils() {
    }

    // Calculate the amount excluding tax
    public static BigDecimal calculateHt(
            int quantity, BigDecimal unitPriceHt) {

        return unitPriceHt
                .multiply(BigDecimal.valueOf(quantity))
                .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
    }

    // Calculate the VAT amount
    public static BigDecimal calculateTva(
            BigDecimal amountHt, BigDecimal taxRate) {

        return amountHt
                .multiply(taxRate)
                .divide(ONE_HUNDRED, MONEY_SCALE,
                        RoundingMode.HALF_UP);
    }

    // Calculate the amount including tax
    public static BigDecimal calculateTtc(
            BigDecimal amountHt, BigDecimal amountTva) {

        return amountHt
                .add(amountTva)
                .setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
    }
}
