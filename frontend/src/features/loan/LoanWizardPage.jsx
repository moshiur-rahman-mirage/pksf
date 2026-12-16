import { useReducer, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { createLoan, submitLoan } from "@/api/loans";
import { Breadcrumbs, Button } from "@/components/ui";
import { getErrorMessage } from "@/lib/apiError";
import { toast } from "@/lib/toast";
import MemberStep from "./MemberStep";
import ProductStep from "./ProductStep";
import ReviewStep from "./ReviewStep";
import TermsStep from "./TermsStep";
import { initialWizard, validateReview, validateTerms, wizardReducer } from "./wizardState";

const STEPS = ["Member", "Product", "Amount and tenure", "Guarantor and review"];

export default function LoanWizardPage() {
    const [state, dispatch] = useReducer(wizardReducer, initialWizard);
    const [errors, setErrors] = useState({});
    const navigate = useNavigate();
    const queryClient = useQueryClient();

    const mutation = useMutation({
        mutationFn: async (submitNow) => {
            const loan = await createLoan({
                memberId: state.member.id,
                productId: state.product.id,
                amount: Number(state.amount),
                tenure: Number(state.tenure),
                purpose: state.purpose.trim(),
                guarantorName: state.guarantorName.trim(),
                guarantorPhone: state.guarantorPhone,
                ...(state.guarantorRelation.trim() ? { guarantorRelation: state.guarantorRelation.trim() } : {}),
            });
            if (!submitNow) return loan;
            try {
                return await submitLoan(loan.id);
            } catch (err) {
                // the draft exists; say so instead of pretending nothing was saved
                toast.error(`Saved as draft, but submit failed: ${getErrorMessage(err)}`);
                return loan;
            }
        },
        onSuccess: (loan) => {
            queryClient.invalidateQueries({ queryKey: ["loans"] });
            toast.success(`Application ${loan.loanNo} saved as ${loan.status}`);
            navigate(`/loans/${loan.id}`);
        },
        onError: (err) => toast.error(getErrorMessage(err)),
    });

    const set = (values) => {
        dispatch({ type: "set", values });
        setErrors((e) => {
            const next = { ...e };
            Object.keys(values).forEach((k) => delete next[k]);
            return next;
        });
    };

    function goNext() {
        if (state.step === 0 && !state.member) return setErrors({ member: "Choose a member" });
        if (state.step === 1 && !state.product) return setErrors({ product: "Choose a product" });
        if (state.step === 2) {
            const found = validateTerms(state);
            if (Object.keys(found).length) return setErrors(found);
        }
        setErrors({});
        dispatch({ type: "next" });
    }

    function finish(submitNow) {
        const found = validateReview(state);
        if (Object.keys(found).length) return setErrors(found);
        mutation.mutate(submitNow);
    }

    const last = state.step === STEPS.length - 1;

    return (
        <div className="max-w-3xl">
            <Breadcrumbs items={[{ label: "Loans", to: "/loans" }, { label: "New application" }]} />
            <h1 className="mb-4 text-2xl font-bold">New loan application</h1>

            <ol className="mb-6 flex flex-wrap gap-2 text-xs" aria-label="Steps">
                {STEPS.map((label, i) => (
                    <li
                        key={label}
                        aria-current={i === state.step ? "step" : undefined}
                        className={`rounded-full px-3 py-1 ${
                            i === state.step
                                ? "bg-slate-800 text-white"
                                : i < state.step
                                  ? "bg-green-100 text-green-800"
                                  : "bg-gray-100 text-gray-600"
                        }`}
                    >
                        {i + 1}. {label}
                    </li>
                ))}
            </ol>

            <div className="rounded bg-white p-6 shadow">
                {state.step === 0 && (
                    <>
                        <MemberStep member={state.member} onPick={(m) => { dispatch({ type: "pickMember", member: m }); setErrors({}); }} />
                        {errors.member && <p role="alert" className="mt-2 text-sm text-red-600">{errors.member}</p>}
                    </>
                )}
                {state.step === 1 && (
                    <>
                        <ProductStep product={state.product} onPick={(p) => { dispatch({ type: "pickProduct", product: p }); setErrors({}); }} />
                        {errors.product && <p role="alert" className="mt-2 text-sm text-red-600">{errors.product}</p>}
                    </>
                )}
                {state.step === 2 && (
                    <TermsStep product={state.product} amount={state.amount} tenure={state.tenure} errors={errors} onChange={set} />
                )}
                {state.step === 3 && <ReviewStep state={state} errors={errors} onChange={set} />}

                <div className="mt-6 flex justify-between gap-2">
                    {state.step === 0 ? (
                        <Link to="/loans">
                            <Button variant="secondary">Cancel</Button>
                        </Link>
                    ) : (
                        <Button variant="secondary" onClick={() => dispatch({ type: "back" })} disabled={mutation.isPending}>
                            Back
                        </Button>
                    )}

                    {last ? (
                        <div className="flex gap-2">
                            <Button variant="secondary" onClick={() => finish(false)} disabled={mutation.isPending}>
                                Save as draft
                            </Button>
                            <Button onClick={() => finish(true)} loading={mutation.isPending}>
                                Submit for approval
                            </Button>
                        </div>
                    ) : (
                        <Button onClick={goNext}>Next</Button>
                    )}
                </div>
            </div>
        </div>
    );
}
