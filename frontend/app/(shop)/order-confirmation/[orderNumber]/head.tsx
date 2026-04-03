import React from "react";

type Props = { params: { orderNumber: string } };

export default function Head({ params }: Props) {
    const orderNo = params?.orderNumber ? String(params.orderNumber) : "order";
    return (
        <>
            <title>Order Confirmation #{orderNo} — Campers Inc</title>
            <meta
                name="description"
                content="Review your confirmed order summary, status details, and estimated delivery information after checkout at Campers Inc."
            />
            <meta name="robots" content="noindex,follow" />
        </>
    );
}
