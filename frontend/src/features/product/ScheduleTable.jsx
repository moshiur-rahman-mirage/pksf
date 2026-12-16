import { formatDate, formatMoney } from "@/lib/format";

// preview: PreviewResponse from POST /loan-products/{id}/preview. Money is only displayed, never calculated here.
export default function ScheduleTable({ preview }) {
    return (
        <div>
            <dl className="mb-3 grid grid-cols-3 gap-3 text-sm">
                <div>
                    <dt className="text-xs uppercase text-gray-500">Total interest</dt>
                    <dd className="font-medium">{formatMoney(preview.totalInterest)}</dd>
                </div>
                <div>
                    <dt className="text-xs uppercase text-gray-500">Total payable</dt>
                    <dd className="font-medium">{formatMoney(preview.totalPayable)}</dd>
                </div>
                <div>
                    <dt className="text-xs uppercase text-gray-500">Processing fee</dt>
                    <dd className="font-medium">{formatMoney(preview.processingFee)}</dd>
                </div>
            </dl>

            <div className="overflow-x-auto rounded border border-gray-200 bg-white">
                <table className="w-full text-right text-sm">
                    <thead className="bg-gray-50 text-xs uppercase text-gray-600">
                        <tr>
                            <th className="px-3 py-2 text-left">No.</th>
                            <th className="px-3 py-2 text-left">Due</th>
                            <th className="px-3 py-2">Principal</th>
                            <th className="px-3 py-2">Interest</th>
                            <th className="px-3 py-2">Total</th>
                            <th className="px-3 py-2">Outstanding</th>
                        </tr>
                    </thead>
                    <tbody>
                        {preview.installments.map((i) => (
                            <tr key={i.no} className="border-t border-gray-100">
                                <td className="px-3 py-2 text-left">{i.no}</td>
                                <td className="px-3 py-2 text-left">{formatDate(i.dueDate)}</td>
                                <td className="px-3 py-2">{formatMoney(i.principal)}</td>
                                <td className="px-3 py-2">{formatMoney(i.interest)}</td>
                                <td className="px-3 py-2">{formatMoney(i.total)}</td>
                                <td className="px-3 py-2">{formatMoney(i.outstanding)}</td>
                            </tr>
                        ))}
                    </tbody>
                    <tfoot className="border-t-2 border-gray-300 bg-gray-50 font-medium">
                        <tr>
                            <td className="px-3 py-2 text-left" colSpan={2}>
                                Totals
                            </td>
                            <td className="px-3 py-2">{formatMoney(preview.amount)}</td>
                            <td className="px-3 py-2">{formatMoney(preview.totalInterest)}</td>
                            <td className="px-3 py-2">{formatMoney(preview.totalPayable)}</td>
                            <td className="px-3 py-2" />
                        </tr>
                    </tfoot>
                </table>
            </div>
        </div>
    );
}
