package dev.hectorvent.fraud.fraud;

import dev.hectorvent.fraud.model.Transfer;

import java.util.Optional;

/**
 * Flags any single transfer whose amount exceeds the configured threshold.
 * Stateless — no knowledge of prior transfers needed.
 */
public class HighAmountRule {

    private static final double THRESHOLD_USD = 10_000.00;

    public Optional<FraudAlert> check(Transfer transfer) {
        if (transfer.amount() > THRESHOLD_USD) {
            String detail = String.format(
                    "Account %-15s sent $%,.2f %s from %s — threshold is $%,.0f",
                    transfer.accountId(),
                    transfer.amount(),
                    transfer.currency(),
                    transfer.location(),
                    THRESHOLD_USD);
            return Optional.of(new FraudAlert(FraudAlert.Type.HIGH_AMOUNT, transfer, detail));
        }
        return Optional.empty();
    }
}
