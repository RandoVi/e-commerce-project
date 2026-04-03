import React from "react";

type Props = { params: { id: string } };

export default function Head({ params }: Props) {
    const safeId = params?.id ? String(params.id) : "item";
    return (
        <>
            <title>Product Details #{safeId} — Campers Inc</title>
            <meta
                name="description"
                content="View product photos, key specifications, customer ratings, and related recommendations before adding this outdoor item to your cart."
            />
            <meta name="robots" content="index,follow" />
        </>
    );
}
