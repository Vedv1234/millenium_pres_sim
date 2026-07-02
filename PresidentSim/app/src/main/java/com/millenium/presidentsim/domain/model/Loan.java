package com.millenium.presidentsim.domain.model;

/**
 * National loan. Principal is borrowed in $10M tranches. Each month we deduct
 * principal/termMonths + interest on the remaining balance. When remainingPrincipal
 * reaches 0 the loan is removed.
 */
public class Loan {
    public String id;
    public long originalPrincipal;
    public long remainingPrincipal;
    public int annualInterestBps;   // basis points; 500 = 5.00 %
    public int termMonths;
    public int startedMonth;

    public Loan() {}
}
