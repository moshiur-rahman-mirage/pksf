export const PAYMENT_METHODS = ["CASH", "BANK", "MFS"];

export function validatePayment({ amount }, outstanding) {
    const errors = {};
    if (!/^\d{1,13}(\.\d{1,2})?$/.test(amount) || Number(amount) <= 0) {
        errors.amount = "Enter an amount greater than 0 (up to 2 decimals)";
    } else if (outstanding != null && Number(amount) > Number(outstanding)) {
        errors.amount = `Cannot be more than the outstanding balance (${outstanding})`;
    }
    return errors;
}
