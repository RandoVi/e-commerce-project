import { fetchWithRefresh } from "./fetchWithRefresh";



export async function validateAddress({ shippingAddress, guestEmail, setError }: any) {
  // Try to validate client-side using Maa-amet InAadress widget when available.
  // If that is not possible or inconclusive, fall back to server-side validation.
  try {
    if (typeof window !== "undefined") {
      // Ensure the InAadress script is loaded (do not import anything else).
      const ensureScriptLoaded = () =>
        new Promise<void>((resolve, reject) => {
          // Already available
          if ((window as any).InAadress) return resolve();
          // If a loader script was previously injected, wait for it
          const existing = document.querySelector('script[data-inaadress]');
          if (existing) {
            existing.addEventListener("load", () => resolve());
            existing.addEventListener("error", () => reject());
            return;
          }
          const script = document.createElement("script");
          script.src = "https://inaadress.maaamet.ee/inaadress/js/inaadress.min.js?d=20220510";
          script.async = true;
          script.setAttribute("data-inaadress", "1");
          script.onload = () => resolve();
          script.onerror = () => reject();
          document.head.appendChild(script);
        });

      try {
        await ensureScriptLoaded();
      } catch (e) {
        // If loading failed, we'll fall back to server validation below.
      }

      const InAadress = (window as any).InAadress;
      if (InAadress) {
        const containerId = "InAadressValidatorDiv";
        let container = document.getElementById(containerId);
        if (!container) {
          container = document.createElement("div");
          container.id = containerId;
          // keep visually hidden but attached so the widget can initialize
          container.style.position = "absolute";
          container.style.left = "-9999px";
          container.style.width = "600px";
          container.style.height = "450px";
          document.body.appendChild(container);
        }

        try {
          // Initialize widget the way the official example does. Keep options minimal.
          const instance = new InAadress({ container: containerId, mode: 3, ihist: "1993", appartment: 2, lang: "et" });

          // Give the widget a short moment to initialize. The widget API is synchronous
          // for getting the current selection via `getAddress()` in most integrations.
          await new Promise((r) => setTimeout(r, 250));

          let selected: any = null;
          try {
            if (typeof instance.getAddress === "function") {
              selected = instance.getAddress();
            }
          } catch (_) {
            selected = null;
          }

          // If the widget returned an address, do a simple match against the provided
          // shippingAddress fields. This is intentionally conservative: we only use
          // this for UX-help; the backend will still be called below as the final check.
          if (selected) {
            const streetMatch = !shippingAddress.street || (selected.street && selected.street.toLowerCase().includes((shippingAddress.street || "").toLowerCase()));
            const houseMatch = !shippingAddress.houseNumber || (selected.houseNumber && selected.houseNumber.toString() === (shippingAddress.houseNumber || "").toString());
            const muniMatch = !shippingAddress.municipality || (selected.municipality && selected.municipality.toLowerCase() === (shippingAddress.municipality || "").toLowerCase());
            const postalMatch = !shippingAddress.postalCode || (selected.postalCode && selected.postalCode.toString() === (shippingAddress.postalCode || "").toString());

            // If the widget suggests a close match, clear any client-side error to improve UX.
            if (streetMatch && houseMatch && muniMatch && postalMatch) {
              try { setError && setError(null); } catch (_) {}
            }
          }

          // clean up widget if it offers a destroy method
          if (typeof instance.destroy === "function") {
            try { instance.destroy(); } catch (_) {}
          }

          if (container && container.parentNode) {
            try { container.parentNode.removeChild(container); } catch (_) {}
          }
        } catch (e) {
          // If the widget initialization or validation failed, swallow and fall back.
          try {
            const el = document.getElementById("InAadressValidatorDiv");
            if (el && el.parentNode) el.parentNode.removeChild(el);
          } catch (_) {}
        }
      }
    }

    // Always perform the server-side validation as the final authoritative check.
    const response = await fetchWithRefresh(`/api/orders/validate-address`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ shippingAddress, guestEmail }),
    });
    if (!response.ok) {
      const errorData = await response.json();
      setError(errorData.message || "Invalid address");
      return false;
    }
    return true;
  } catch (err: any) {
    setError(err.message || "Address validation failed");
    return false;
  }
}

export async function validateCard({ cardNumber, expiryMonth, expiryYear, cvc, cardholderName, paymentMethod, setError }: any) {
  try {
    const response = await fetchWithRefresh(`/api/orders/validate-card`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ cardNumber, expiryMonth, expiryYear, cvc, cardholderName, paymentMethod }),
    });
    if (!response.ok) {
      const errorData = await response.json();
      setError(errorData.message || "Invalid card details");
      return false;
    }
    return true;
  } catch (err: any) {
    setError(err.message || "Card validation failed");
    return false;
  }
}

export async function submitOrder({ cartId, guestEmail, shippingAddress, billingAddress, sameAsShipping, customerNotes, paymentMethod, cardNumber, expiryMonth, expiryYear, cvc, cardholderName }: any) {
  const response = await fetchWithRefresh(`/api/orders/checkout`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      cartId,
      guestEmail,
      shippingAddress,
      billingAddress,
      sameAsShipping,
      customerNotes,
      paymentMethod,
      cardNumber,
      expiryMonth,
      expiryYear,
      cvc,
      cardholderName,
    }),
  });
  if (!response.ok) {
    const errorData = await response.json();
    throw new Error(errorData.message || "Checkout failed");
  }
  return response.json();
}

export async function fetchPaymentIntent({ cart, guestEmail, shippingAddress, billingAddress, customerNotes, paymentMethod, cardholderName }: any): Promise<string> {
  if (!cart || !guestEmail || !shippingAddress?.firstName || !shippingAddress?.lastName || !shippingAddress?.addressLine1 || !shippingAddress?.city || !shippingAddress?.state || !shippingAddress?.postalCode || !shippingAddress?.country || !shippingAddress?.phone) {
    return "";
  }
  try {
    const res = await fetchWithRefresh(`/api/orders/checkout`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        cartId: cart.id,
        guestEmail,
        shippingAddress,
        billingAddress,
        customerNotes,
        paymentMethod,
        cardholderName,
      }),
    });
    if (res.ok) {
      const data = await res.json();
      return data.clientSecret || "";
    } else {
      return "";
    }
  } catch {
    return "";
  }
}

export function handleInputChange(setter: Function, field: string, value: string) {
  setter((prev: any) => ({ ...prev, [field]: value }));
}
