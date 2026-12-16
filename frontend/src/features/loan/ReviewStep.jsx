import { FormField, Input } from "@/components/ui";
import { formatMoney } from "@/lib/format";

export default function ReviewStep({ state, errors, onChange }) {
    const { member, product, amount, tenure, purpose, guarantorName, guarantorPhone, guarantorRelation } = state;

    return (
        <div className="space-y-6">
            <div className="grid gap-4 sm:grid-cols-2">
                <FormField label="Purpose of the loan" required error={errors.purpose}>
                    <Input value={purpose} onChange={(e) => onChange({ purpose: e.target.value })} />
                </FormField>
                <FormField label="Guarantor name" required error={errors.guarantorName}>
                    <Input value={guarantorName} onChange={(e) => onChange({ guarantorName: e.target.value })} />
                </FormField>
                <FormField label="Guarantor phone" required error={errors.guarantorPhone}>
                    <Input type="tel" value={guarantorPhone} onChange={(e) => onChange({ guarantorPhone: e.target.value })} />
                </FormField>
                <FormField label="Relation to member" error={errors.guarantorRelation}>
                    <Input value={guarantorRelation} onChange={(e) => onChange({ guarantorRelation: e.target.value })} />
                </FormField>
            </div>

            <dl className="grid gap-3 rounded border border-gray-200 bg-gray-50 p-4 text-sm sm:grid-cols-2">
                <div>
                    <dt className="text-xs uppercase text-gray-500">Member</dt>
                    <dd>
                        {member.nameEn} ({member.memberNo})
                    </dd>
                </div>
                <div>
                    <dt className="text-xs uppercase text-gray-500">Product</dt>
                    <dd>
                        {product.name} · {product.ratePa}% {product.interestMethod}
                    </dd>
                </div>
                <div>
                    <dt className="text-xs uppercase text-gray-500">Amount</dt>
                    <dd>{formatMoney(amount)}</dd>
                </div>
                <div>
                    <dt className="text-xs uppercase text-gray-500">Tenure</dt>
                    <dd>
                        {tenure} {product.frequency === "WEEKLY" ? "weeks" : "months"}
                    </dd>
                </div>
            </dl>
        </div>
    );
}
