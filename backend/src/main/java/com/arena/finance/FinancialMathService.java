package com.arena.finance;

import com.arena.common.dto.OfferDTO.RoyaltyScenario;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** All money math uses BigDecimal, scale 2, HALF_UP. */
@Service
public class FinancialMathService {

    public static final BigDecimal MIN_EQUITY = new BigDecimal("0.1");
    public static final BigDecimal MAX_EQUITY = new BigDecimal("100");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final RoundingMode RM = RoundingMode.HALF_UP;
    private static final int[] SHARE_SCENARIOS = {5, 10, 15};

    /** Post-money valuation: offerAmount / (equityPercent / 100). */
    public BigDecimal impliedValuation(BigDecimal amount, BigDecimal equityPercent) {
        return amount.multiply(HUNDRED).divide(equityPercent, 2, RM);
    }

    public BigDecimal preMoneyValuation(BigDecimal amount, BigDecimal equityPercent) {
        return impliedValuation(amount, equityPercent).subtract(amount).setScale(2, RM);
    }

    /** Founder keeps (100 - equity)%; the investor's equity is the dilution. */
    public BigDecimal founderRetainedPercent(BigDecimal equityPercent) {
        return HUNDRED.subtract(equityPercent).setScale(2, RM);
    }

    /** Total royalty repayment: offerAmount * royaltyMultiple. */
    public BigDecimal royaltyTotal(BigDecimal amount, BigDecimal royaltyMultiple) {
        if (royaltyMultiple == null) {
            return BigDecimal.ZERO.setScale(2, RM);
        }
        return amount.multiply(royaltyMultiple).setScale(2, RM);
    }

    /** Revenue-deduction scenarios: how long to repay if X% of annual revenue goes to royalty. */
    public List<RoyaltyScenario> royaltyScenarios(BigDecimal royaltyTotal, BigDecimal annualRevenue) {
        List<RoyaltyScenario> out = new ArrayList<>();
        if (royaltyTotal == null || royaltyTotal.signum() <= 0) {
            return out;
        }
        for (int pct : SHARE_SCENARIOS) {
            BigDecimal share = new BigDecimal(pct).setScale(2, RM);
            BigDecimal deduction = annualRevenue == null ? BigDecimal.ZERO
                    : annualRevenue.multiply(share).divide(HUNDRED, 2, RM);
            BigDecimal years = deduction.signum() > 0 ? royaltyTotal.divide(deduction, 2, RM) : null;
            out.add(new RoyaltyScenario(share, deduction, years));
        }
        return out;
    }

    public void validateEquity(BigDecimal equity) {
        if (equity == null || equity.compareTo(MIN_EQUITY) < 0 || equity.compareTo(MAX_EQUITY) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Equity must be between 0.1% and 100%");
        }
    }

    public void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be greater than 0");
        }
    }

    public void validateRoyalty(BigDecimal royalty) {
        if (royalty != null && royalty.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Royalty multiple cannot be negative");
        }
    }
}
