// All wizard data lives in one reducer so "Back" never loses what was typed.
export const initialWizard = {
    step: 0,
    member: null,
    product: null,
    amount: "",
    tenure: "",
    purpose: "",
    guarantorName: "",
    guarantorPhone: "",
    guarantorRelation: "",
};

export function wizardReducer(state, action) {
    switch (action.type) {
        case "set":
            return { ...state, ...action.values };
        case "pickMember":
            return { ...state, member: action.member };
        case "pickProduct":
            // new product = different limits and tenures, so the old terms no longer apply
            return {
                ...state,
                product: action.product,
                amount: "",
                tenure: String(action.product.allowedTenures?.[0] ?? ""),
            };
        case "next":
            return { ...state, step: Math.min(state.step + 1, 3) };
        case "back":
            return { ...state, step: Math.max(state.step - 1, 0) };
        default:
            return state;
    }
}

const MONEY = /^\d{1,13}(\.\d{1,2})?$/;

export function validateTerms({ product, amount, tenure }) {
    const errors = {};
    if (!MONEY.test(amount) || Number(amount) <= 0) {
        errors.amount = "Enter an amount (up to 2 decimals)";
    } else if (Number(amount) < Number(product.minAmount) || Number(amount) > Number(product.maxAmount)) {
        errors.amount = `Must be between ${product.minAmount} and ${product.maxAmount}`;
    }
    if (!tenure) errors.tenure = "Choose a tenure";
    return errors;
}

export function validateReview({ purpose, guarantorName, guarantorPhone, guarantorRelation }) {
    const errors = {};
    if (!purpose.trim()) errors.purpose = "Purpose is required";
    else if (purpose.length > 255) errors.purpose = "At most 255 characters";
    if (!guarantorName.trim()) errors.guarantorName = "Guarantor name is required";
    else if (guarantorName.length > 100) errors.guarantorName = "At most 100 characters";
    if (!/^\+?[0-9]{7,15}$/.test(guarantorPhone)) errors.guarantorPhone = "Invalid phone number (7-15 digits, optional +)";
    if (guarantorRelation.length > 50) errors.guarantorRelation = "At most 50 characters";
    return errors;
}
