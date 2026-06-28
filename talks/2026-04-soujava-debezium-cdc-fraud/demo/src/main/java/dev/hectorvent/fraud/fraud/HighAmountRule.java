package dev.hectorvent.fraud.fraud;

import dev.hectorvent.fraud.model.Transfer;

import java.util.Optional;

public class HighAmountRule {

    private static final double THRESHOLD_USD = 10_000.00;

    public Optional<FraudAlert> check(Transfer transfer) {
        if (transfer.amount() > THRESHOLD_USD) {
            String detail = String.format(
                    "Person #%d sent $%,.2f %s from %s — threshold is $%,.0f",
                    transfer.personId(),
                    transfer.amount(),
                    transfer.currency(),
                    transfer.location(),
                    THRESHOLD_USD);
            return Optional.of(FraudAlert.highAmount(transfer, detail));
        }
        return Optional.empty();
    }
}
