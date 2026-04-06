"use client";

/* eslint-disable react-hooks/exhaustive-deps */

import { useState, useEffect, useRef } from "react";
import Link from "next/link";
import styles from "./checkout.module.css";
import ProductImage from "../../components/ProductImage/ProductImage";
import { getCart, Cart, clearCart } from "../../services/cartService";
import { validateAddress, validateCard, submitOrder } from "../../services/checkoutService";
import { getAccount } from "../../services/accountService";
import { loadStripe } from "@stripe/stripe-js";
import { Elements, useStripe, useElements, CardElement } from "@stripe/react-stripe-js";
import { fetchWithRefresh } from "../../services/fetchWithRefresh";
import { useRouter } from "next/navigation";
import { ShippingAddress } from "../../types/types";
import React from "react";

const months = [
  { value: "01", label: "01 - January" },
  { value: "02", label: "02 - February" },
  { value: "03", label: "03 - March" },
  { value: "04", label: "04 - April" },
  { value: "05", label: "05 - May" },
  { value: "06", label: "06 - June" },
  { value: "07", label: "07 - July" },
  { value: "08", label: "08 - August" },
  { value: "09", label: "09 - September" },
  { value: "10", label: "10 - October" },
  { value: "11", label: "11 - November" },
  { value: "12", label: "12 - December" },
];

const currentYear = new Date().getFullYear();
const years = Array.from({ length: 11 }, (_, i) => {
  const year = currentYear + i;
  return { value: year.toString().slice(-2), label: year.toString() };
});

const countries = [
  { value: "EE", label: "Estonia" },
  { value: "FI", label: "Finland" },
  { value: "SE", label: "Sweden" },
  { value: "LV", label: "Latvia" },
  { value: "LT", label: "Lithuania" },
  { value: "NO", label: "Norway" },
  { value: "DE", label: "Germany" },
  { value: "US", label: "United States" },
  { value: "GB", label: "United Kingdom" },
];

interface AddressSuggestion {
  country?: string;
  county?: string;
  municipality?: string;
  locality?: string;
  street?: string;
  houseNumber?: string;
  buildingUnit?: string;
  postalCode?: string;
}

const stripePromise = loadStripe(process.env.NEXT_PUBLIC_STRIPE_PUBLISHABLE_KEY!);

interface StripePaymentFormProps {
  clientSecret: string;
  setClientSecret: (v: string) => void;
  billingAddress: ShippingAddress;
  shippingAddress: ShippingAddress;
  guestEmail: string;
  cardholderName: string;
  shouldPay: boolean;
  setShouldPay: (v: boolean) => void;
  onPaymentResult: (stripeResult: any) => void;
  onStripeReady: (ready: boolean) => void;
  onCardComplete: (complete: boolean) => void;
  processing: boolean;
  setProcessing: (v: boolean) => void;
}

function StripePaymentForm({ clientSecret, setClientSecret, billingAddress, shippingAddress, guestEmail, cardholderName, shouldPay, setShouldPay, processing, setProcessing, onPaymentResult, onStripeReady, onCardComplete }: StripePaymentFormProps) {
  const stripe = useStripe();
  const elements = useElements();
  const [cardComplete, setCardComplete] = useState(false);
  const paymentInProgressRef = useRef(false);

  useEffect(() => {
    // Only mark Stripe as ready if CardElement is mounted
    const cardElement = elements?.getElement(CardElement);
    onStripeReady(!!stripe && !!elements && !!cardElement);
  }, [stripe, elements, onStripeReady]);
  const [errorMsg, setErrorMsg] = useState<string>("");

  const handleCardChange = (event: any) => {
    const complete = event.complete && !event.error;
    setCardComplete(complete);
    onCardComplete(complete);
    console.log('[CardElement CHANGE]', { complete, error: event.error?.message });
  };

  useEffect(() => {
    let timeoutId: NodeJS.Timeout | null = null;
    const runPayment = async () => {
      console.log('[PAYMENT FLOW] runPayment called, shouldPay:', shouldPay, 'clientSecret:', clientSecret?.substring(0, 20) + '...');
      if (!shouldPay || !clientSecret || !clientSecret.match(/_secret_/)) {
        console.log('[PAYMENT FLOW] Early return - shouldPay:', shouldPay, 'clientSecret exists:', !!clientSecret, 'has _secret_:', clientSecret?.includes('_secret_'));
        return;
      }

      // Prevent duplicate payment confirmations
      if (paymentInProgressRef.current) {
        console.log('[PAYMENT FLOW] Payment already in progress, skipping');
        return;
      }
      paymentInProgressRef.current = true;
      setProcessing(true);
      setErrorMsg("");
      console.log('[PAYMENT FLOW] Starting payment process');
      console.log('[PAYMENT FLOW] Stripe ready:', !!stripe, 'Elements ready:', !!elements);
      // Timeout: reset after 8 seconds if not finished
      timeoutId = setTimeout(() => {
        console.log('[PAYMENT TIMEOUT] 8 second timeout reached, resetting state');
        paymentInProgressRef.current = false;
        setProcessing(false);
        setClientSecret(""); // Clear clientSecret to prevent re-triggering
        setErrorMsg("Payment took too long. Please try again.");
        console.error("[Stripe ERROR] Payment process timed out after 8 seconds.");
      }, 8000);
      try {
        if (!stripe || !elements) {
          console.log('[PAYMENT FLOW] Stripe or elements not ready');
          clearTimeout(timeoutId);
          paymentInProgressRef.current = false;
          setProcessing(false);
          setClientSecret(""); // Clear clientSecret to prevent re-triggering
          setErrorMsg("Stripe.js has not loaded yet.");
          console.error("[Stripe ERROR] Stripe.js or elements not loaded", { stripe, elements });
          return;
        }
        const cardElement = elements.getElement(CardElement);
        console.log('[PAYMENT FLOW] CardElement found:', !!cardElement);
        if (!cardElement || typeof cardElement.mount !== "function") {
          clearTimeout(timeoutId);
          paymentInProgressRef.current = false;
          setProcessing(false);
          setClientSecret(""); // Clear clientSecret to prevent re-triggering
          setErrorMsg("Card element not mounted or not ready.");
          console.error("[Stripe ERROR] Card element not mounted or not ready", { elements, cardElement });
          return;
        }
        console.log('[PAYMENT FLOW] About to call confirmCardPayment');
        console.log('[PAYMENT FLOW] Cardholder Name:', cardholderName);
        console.log('[PAYMENT FLOW] Guest Email:', guestEmail);
        console.log('[PAYMENT FLOW] Billing Address:', billingAddress);
        console.log('[PAYMENT FLOW] Shipping Address:', shippingAddress);
        const result = await stripe.confirmCardPayment(clientSecret, {
          payment_method: {
            card: cardElement,
            billing_details: {
              name: cardholderName,
              email: guestEmail,
              phone: billingAddress.phone,
              address: {
                line1: billingAddress.street + " " + billingAddress.houseNumber,
                line2: billingAddress.buildingUnit || undefined,
                city: billingAddress.municipality,
                state: billingAddress.county,
                postal_code: billingAddress.postalCode,
                country: billingAddress.country,
              },
            },
          },
          shipping: {
            name: shippingAddress.firstName + " " + shippingAddress.lastName,
            address: {
              line1: shippingAddress.street + " " + shippingAddress.houseNumber,
              line2: shippingAddress.buildingUnit || undefined,
              city: shippingAddress.municipality,
              state: shippingAddress.county,
              postal_code: shippingAddress.postalCode,
              country: shippingAddress.country,
            },
            phone: shippingAddress.phone,
          },
        });
        console.log('[PAYMENT FLOW] confirmCardPayment returned');
        console.log('[PAYMENT FLOW] Result error:', result.error);
        console.log('[PAYMENT FLOW] Result paymentIntent status:', result.paymentIntent?.status);
        console.log('[PAYMENT FLOW] Full result:', result);
        clearTimeout(timeoutId);
        if (result.error) {
          console.log('[PAYMENT FLOW] Payment has error:', result.error.message);
          paymentInProgressRef.current = false;
          setProcessing(false);
          setClientSecret(""); // Clear clientSecret to prevent re-triggering
          setErrorMsg(result.error.message || "Payment failed");
          console.error("[Stripe ERROR] Payment failed", result.error);
        } else if (result.paymentIntent && result.paymentIntent.status === "succeeded") {
          console.log('[PAYMENT FLOW] Payment succeeded! PaymentIntent ID:', result.paymentIntent.id);
          // Notify parent component about successful payment so it can confirm the order
          try {
            onPaymentResult(result);
            // Parent will handle backend confirmation and subsequent navigation.
          } catch (err) {
            console.log('[PAYMENT FLOW] onPaymentResult handler threw:', err);
            paymentInProgressRef.current = false;
            setProcessing(false);
            setErrorMsg("Payment succeeded, but frontend failed to handle confirmation.");
            console.error("[Stripe ERROR] onPaymentResult handler error", err);
          }
        } else {
          console.log('[PAYMENT FLOW] Payment not succeeded, status:', result.paymentIntent?.status);
          paymentInProgressRef.current = false;
          setProcessing(false);
          setClientSecret(""); // Clear clientSecret to prevent re-triggering
        }
      } catch (err) {
        console.log('[PAYMENT FLOW] Catch block in main try:', err);
        clearTimeout(timeoutId);
        paymentInProgressRef.current = false;
        setProcessing(false);
        setClientSecret(""); // Clear clientSecret to prevent re-triggering
        setErrorMsg("Stripe payment failed.");
        console.error("[Stripe ERROR] Stripe payment failed", err);
      }
    };
    console.log('[PAYMENT EFFECT] Effect triggered, running payment');
    runPayment();
    return () => {
      if (timeoutId) clearTimeout(timeoutId);
      // Reset payment flag on cleanup
      paymentInProgressRef.current = false;
    };
  }, [shouldPay, clientSecret, stripe, elements, setShouldPay, setProcessing]);

  return (
    <div className={styles.cardForm}>
      {errorMsg && <div className={`${styles.errorAlert} ${styles.alertWithMargin}`}>{errorMsg}</div>}
      <div className={styles.formGroup}>
        <label>Card Details *</label>
        <CardElement className={styles.cardElement} options={{ hidePostalCode: true }} onChange={handleCardChange} />
      </div>
    </div>
  );
}


export default function CheckoutPage() {
  // State declarations
  // Load cart and autofill user data on mount
  useEffect(() => {
    async function loadCart() {
      try {
        const loadedCart = await getCart();
        setCart(loadedCart);
      } catch (err) {
        setCart(null);
        setError("Failed to load cart");
      }
      setLoading(false);
    }
    loadCart();

    // Try to load authenticated user data for autofill
    async function loadUserDataForAutofill() {
      try {
        const user = await getAccount();
        if (user && user.email) {
          // Pre-fill with authenticated user's data
          setGuestEmail(user.email);

          if (user.shippingAddress) {
            // Map shippingAddress from user data to form fields
            setShippingAddress({
              firstName: user.shippingAddress.firstName || "",
              lastName: user.shippingAddress.lastName || "",
              street: user.shippingAddress.street || "",
              houseNumber: user.shippingAddress.houseNumber || "",
              buildingUnit: user.shippingAddress.buildingUnit || "",
              municipality: user.shippingAddress.municipality || "",
              county: user.shippingAddress.county || "",
              postalCode: user.shippingAddress.postalCode || "",
              country: user.shippingAddress.country || "EE",
              phone: user.shippingAddress.phone || "",
            });

            // Default billing to shipping
            setBillingAddress({
              firstName: user.shippingAddress.firstName || "",
              lastName: user.shippingAddress.lastName || "",
              street: user.shippingAddress.street || "",
              houseNumber: user.shippingAddress.houseNumber || "",
              buildingUnit: user.shippingAddress.buildingUnit || "",
              municipality: user.shippingAddress.municipality || "",
              county: user.shippingAddress.county || "",
              postalCode: user.shippingAddress.postalCode || "",
              country: user.shippingAddress.country || "EE",
              phone: user.shippingAddress.phone || "",
            });
          }

          if (user.billingAddress && user.billingAddress.street) {
            // If explicit billing address exists, use it and uncheck sameAsShipping
            setBillingAddress({
              firstName: user.billingAddress.firstName || "",
              lastName: user.billingAddress.lastName || "",
              street: user.billingAddress.street || "",
              houseNumber: user.billingAddress.houseNumber || "",
              buildingUnit: user.billingAddress.buildingUnit || "",
              municipality: user.billingAddress.municipality || "",
              county: user.billingAddress.county || "",
              postalCode: user.billingAddress.postalCode || "",
              country: user.billingAddress.country || "EE",
              phone: user.billingAddress.phone || "",
            });
            setSameAsShipping(false);
          }

          // Extract first and last name from user.name if available
          if (user.name) {
            const nameParts = user.name.split(" ");
            const firstName = nameParts[0] || "";
            const lastName = nameParts.slice(1).join(" ");

            // Only update if not already filled from shipping address
            setShippingAddress((prev) => ({
              ...prev,
              firstName: prev.firstName || firstName,
              lastName: prev.lastName || lastName,
            }));

            setBillingAddress((prev) => ({
              ...prev,
              firstName: prev.firstName || firstName,
              lastName: prev.lastName || lastName,
            }));

            // Use name as cardholder name
            setCardholderName(user.name);
          }
        }
      } catch (err) {
        // User not authenticated - continue with guest checkout
        console.log("[Checkout] User not authenticated, proceeding with guest checkout");
      }
    }

    loadUserDataForAutofill();
  }, []);

  const [stripeReady, setStripeReady] = useState(false);
  const [cardComplete, setCardComplete] = useState(false);
  const [showConfirmDialog, setShowConfirmDialog] = useState(false);
  const [cart, setCart] = useState<Cart | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [confirmation, setConfirmation] = useState<null | { orderId: string; email: string }>(null);
  const [orderDetails, setOrderDetails] = useState<any | null>(null);
  const [orderLoading, setOrderLoading] = useState(false);
  const [shippingAddress, setShippingAddress] = useState<ShippingAddress>({
    firstName: "",
    lastName: "",
    street: "",
    houseNumber: "",
    buildingUnit: "",
    municipality: "",
    county: "",
    postalCode: "",
    country: "EE",
    phone: "",
  });
  const [billingAddress, setBillingAddress] = useState<ShippingAddress>({
    firstName: "",
    lastName: "",
    street: "",
    houseNumber: "",
    buildingUnit: "",
    municipality: "",
    county: "",
    postalCode: "",
    country: "EE",
    phone: "",
  });
  const [addressValidationError, setAddressValidationError] = useState<string | null>(null);
  const [addressSuggestions, setAddressSuggestions] = useState<AddressSuggestion[]>([]);
  const [useMaaametComponent, setUseMaaametComponent] = useState(true); // Use Maa-amet by default

  const [sameAsShipping, setSameAsShipping] = useState(true);

  const maaametContainerRef = useRef<HTMLDivElement | null>(null);
  const maaametInstanceRef = useRef<any>(null);

  useEffect(() => {
    if (!useMaaametComponent) return;

    let mounted = true;
    const initialize = async () => {
      // Script is expected to be loaded externally; only initialize when InAadress is available.
      if (!mounted) return;
      const InAadress = (window as any).InAadress;
      if (!InAadress) {
        // Initialization will be handled elsewhere when the script is loaded.
        return;
      }

      try {
        const containerEl = document.getElementById('InAadressDiv');
        // Prevent double-initialization: the external script may auto-init or React StrictMode
        if (maaametInstanceRef.current || containerEl?.dataset?.inaInitialized === '1') {
          console.log('[MAAMET] Skipping duplicate initialization for InAadressDiv');
        } else {
          maaametInstanceRef.current = new InAadress({ container: 'InAadressDiv', mode: 3, ihist: '1993', appartment: 1, lang: 'et', height: 90 });
          if (containerEl) containerEl.dataset.inaInitialized = '1';
        }

        // Per the InAadress docs, the 'addressSelected' event is dispatched on the *document*,
        // and address data is provided in e.detail (not via getAddress()).
        const handleAddressSelected = (e: Event) => {
          try {
            // e.detail contains the address object per the official documentation
            const selectedAddress = (e as CustomEvent).detail;
            if (!selectedAddress) {
              console.log('[MAAMET] No address in event detail');
              return;
            }

            console.log('[MAAMET] Address selected (e.detail):', selectedAddress);

            // Field names per the official InAadress developer manual:
            //   liikluspind  = street name
            //   aadress_nr   = house/building number
            //   kort_nr      = apartment/unit number
            //   omavalitsus  = municipality / city
            //   maakond      = county / region
            //   sihtnumber   = postal code
            const newAddress = {
              street: selectedAddress.liikluspind || '',
              houseNumber: selectedAddress.aadress_nr || '',
              buildingUnit: selectedAddress.kort_nr || '',
              municipality: selectedAddress.omavalitsus || '',
              county: selectedAddress.maakond || '',
              postalCode: selectedAddress.sihtnumber || '',
              country: 'EE',
            };

            console.log('[MAAMET] Setting shipping address:', newAddress);

            setShippingAddress((prev) => ({
              ...prev,
              street: newAddress.street || prev.street,
              houseNumber: newAddress.houseNumber || prev.houseNumber,
              buildingUnit: newAddress.buildingUnit || prev.buildingUnit,
              municipality: newAddress.municipality || prev.municipality,
              county: newAddress.county || prev.county,
              postalCode: newAddress.postalCode || prev.postalCode,
              country: newAddress.country,
              phone: prev.phone,
              firstName: prev.firstName,
              lastName: prev.lastName,
            }));

            if (sameAsShipping) {
              setBillingAddress((prev) => ({
                ...prev,
                street: newAddress.street || prev.street,
                houseNumber: newAddress.houseNumber || prev.houseNumber,
                buildingUnit: newAddress.buildingUnit || prev.buildingUnit,
                municipality: newAddress.municipality || prev.municipality,
                county: newAddress.county || prev.county,
                postalCode: newAddress.postalCode || prev.postalCode,
                country: newAddress.country,
                phone: prev.phone,
                firstName: prev.firstName,
                lastName: prev.lastName,
              }));
            }

            setAddressValidationError(null);
            setAddressSuggestions([]);
          } catch (err) {
            console.error('[MAAMET] Error processing selected address:', err);
          }
        };

        // Per the InAadress docs, the 'addressSelected' CustomEvent is fired on document
        document.addEventListener('addressSelected', handleAddressSelected);
        console.log('[MAAMET] addressSelected event listener attached to document');

        return () => {
          document.removeEventListener('addressSelected', handleAddressSelected);
          try {
            if (maaametInstanceRef.current && typeof maaametInstanceRef.current.destroy === 'function') {
              maaametInstanceRef.current.destroy();
            }
          } catch (_) { }
          try {
            const el = document.getElementById('InAadressDiv');
            if (el && el.dataset) delete (el.dataset as any).inaInitialized;
          } catch (_) { }
          maaametInstanceRef.current = null;
        };
      } catch (err) {
        console.error('Failed to initialize Maa-amet InAadress:', err);
      }
    };

    const cleanupPromise = initialize();
    return () => {
      mounted = false;
      cleanupPromise && (cleanupPromise as any).then((fn: any) => fn && fn());
    };
  }, [useMaaametComponent, sameAsShipping]);

  // Real-time field validation suggestions
  const [fieldSuggestions, setFieldSuggestions] = useState<{ [key: string]: AddressSuggestion[] }>({
    municipality: [],
    county: [],
    street: [],
  });
  const [fieldErrors, setFieldErrors] = useState<{ [key: string]: string }>({});
  const [validatingField, setValidatingField] = useState<string | null>(null);

  const [guestEmail, setGuestEmail] = useState("");
  const [customerNotes, setCustomerNotes] = useState("");
  const [paymentMethod, setPaymentMethod] = useState<"visa" | "mastercard" | "amex">("visa");
  const [cardholderName, setCardholderName] = useState("");
  const [clientSecret, setClientSecret] = useState<string>("");
  const [shouldPay, setShouldPay] = useState(false);
  const [processing, setProcessing] = useState(false);

  // Derived form readiness check
  // Note: addressValidationError does NOT disable button - user can submit even with validation errors
  // Errors are shown for feedback but don't prevent payment attempt
  // Basic existence check used to highlight fields
  const getMissingFields = () => {
    const missing: string[] = [];
    if (!guestEmail) missing.push("Email");
    if (!shippingAddress.firstName) missing.push("First Name");
    if (!shippingAddress.lastName) missing.push("Last Name");
    if (!shippingAddress.street) missing.push("Street");
    if (!shippingAddress.houseNumber) missing.push("House Number");
    if (!shippingAddress.municipality) missing.push("City/Municipality");
    if (!shippingAddress.postalCode) missing.push("Postal Code");
    if (!shippingAddress.phone) missing.push("Phone");

    if (!sameAsShipping) {
      if (!billingAddress.firstName) missing.push("Billing First Name");
      if (!billingAddress.lastName) missing.push("Billing Last Name");
      if (!billingAddress.street) missing.push("Billing Street");
      if (!billingAddress.houseNumber) missing.push("Billing House Number");
      if (!billingAddress.municipality) missing.push("Billing City");
      if (!billingAddress.postalCode) missing.push("Billing Postal Code");
      if (!billingAddress.phone) missing.push("Billing Phone");
    }

    if (!cardholderName) missing.push("Cardholder Name");
    return missing;
  };

  const validateFormats = () => {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (guestEmail && !emailRegex.test(guestEmail)) {
      return "Invalid email format. Please enter a valid email address.";
    }

    const phoneRegex = /^\+?[\d\s\-()]{7,20}$/;
    if (shippingAddress.phone && !phoneRegex.test(shippingAddress.phone)) {
      return "Invalid shipping phone format. Please enter a valid phone number (e.g., +372 555 5555).";
    }

    if (!sameAsShipping && billingAddress.phone && !phoneRegex.test(billingAddress.phone)) {
      return "Invalid billing phone format. Please enter a valid phone number.";
    }

    return null;
  };

  // Helper functions

  // Fetch order details after payment
  const handlePaymentResult = async (stripeResult: any) => {
    // Verify Stripe result contents before confirming order on backend
    setOrderLoading(true);
    setProcessing(true);

    try {
      if (!stripeResult) {
        setError("Payment result missing.");
        return;
      }

      // If Stripe returned an error, do not confirm the order
      if (stripeResult.error) {
        console.warn('[CHECKOUT] Stripe result contains error, skipping backend confirmation', stripeResult.error);
        setError(stripeResult.error.message || 'Payment failed');
        return;
      }

      const paymentIntent = stripeResult.paymentIntent;
      if (!paymentIntent) {
        setError('Payment result incomplete. No PaymentIntent present.');
        return;
      }

      if (paymentIntent.status !== 'succeeded') {
        console.warn('[CHECKOUT] PaymentIntent status is not succeeded:', paymentIntent.status);
        setError(`Payment not completed. Status: ${paymentIntent.status}`);
        return;
      }

      // At this point paymentIntent exists and status === 'succeeded' -> confirm with backend
      const confirmRes = await fetchWithRefresh(`/api/orders/confirm-payment`, {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: `paymentIntentId=${encodeURIComponent(paymentIntent.id)}`,
      });

      if (confirmRes.ok) {
        const orderData = await confirmRes.json();
        setOrderDetails(orderData);
        // Attempt to clear the cart now that payment and backend confirmation succeeded.
        try {
          await clearCart();
        } catch (err) {
          console.warn('[CHECKOUT] Failed to clear cart after payment:', err);
        }
        if (orderData && orderData.orderNumber) {
          setConfirmation({ orderId: orderData.orderNumber, email: orderData.customerEmail || guestEmail });
          window.location.href = `/order-confirmation/${orderData.orderNumber}`;
        } else {
          setError('Payment succeeded, but order confirmation failed.');
        }
      } else {
        const errPayload = await confirmRes.json().catch(() => null);
        setError(errPayload?.error || 'Payment succeeded, but order confirmation failed.');
      }
    } catch (err) {
      setError('Payment succeeded, but could not confirm order.');
      console.error('[CHECKOUT] confirm-payment error', err);
    } finally {
      setOrderLoading(false);
      setProcessing(false);
    }
  };

  const handleInputChange = (setter: Function, field: string, value: string) => {
    setter((prev: any) => ({ ...prev, [field]: value }));
  };

  // Debounce timer refs for each field
  const debounceTimers = useRef<{ [key: string]: NodeJS.Timeout }>({});

  // Real-time field validation with suggestions
  // Parse backend error message to identify which field has the problem
  const parseErrorField = (errorMessage: string): string | null => {
    if (!errorMessage) return null;

    const msg = errorMessage.toLowerCase();

    // Map error messages to field names
    if (msg.includes("street") || msg.includes("tänav")) return "street";
    if (msg.includes("house number") || msg.includes("maja") || msg.includes("number")) return "houseNumber";
    if (msg.includes("municipality") || msg.includes("linn") || msg.includes("vald")) return "municipality";
    if (msg.includes("postal code") || msg.includes("postiindeks")) return "postalCode";
    if (msg.includes("county") || msg.includes("maakond")) return "county";
    if (msg.includes("building unit") || msg.includes("korteri")) return "buildingUnit";
    if (msg.includes("locality") || msg.includes("alev") || msg.includes("küla")) return "locality";

    return null;
  };

  // Enhanced validation that shows suggestions for City, County, and Postal Code
  // Street and House Number are not validated or suggested
  const validateAddressField = async (fieldName: string, fieldValue: string) => {
    // Only validate City (municipality), County, and Postal Code
    const suggestableFields = ["municipality", "county", "postalCode"];

    if (!suggestableFields.includes(fieldName)) {
      // Skip validation for street and house number
      return;
    }

    // Clear suggestions if empty
    if (!fieldValue) {
      setFieldSuggestions((prev) => ({ ...prev, [fieldName]: [] }));
      setFieldErrors((prev) => {
        const updated = { ...prev };
        delete updated[fieldName];
        return updated;
      });
      setValidatingField(null);
      return;
    }

    setValidatingField(fieldName);

    try {
      // Build payload for suggestions - include only municipailty, county, and postal code
      const validationPayload = {
        country: shippingAddress.country || "EE",
        county: fieldName === "county" ? fieldValue : shippingAddress.county,
        municipality: fieldName === "municipality" ? fieldValue : shippingAddress.municipality,
        postalCode: fieldName === "postalCode" ? fieldValue : shippingAddress.postalCode,
      };

      console.log(`[REAL-TIME VALIDATION] Fetching suggestions for ${fieldName}:`, fieldValue);

      const res = await fetchWithRefresh(`/api/address/validate`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(validationPayload),
      });

      // Handle non-OK responses
      if (!res.ok) {
        console.error(`[REAL-TIME VALIDATION] API error: ${res.status} ${res.statusText}`);
        setFieldSuggestions((prev) => ({ ...prev, [fieldName]: [] }));
        setFieldErrors((prev) => ({
          ...prev,
          [fieldName]: `Unable to validate address (Server error: ${res.status})`,
        }));
        return;
      }

      const result = await res.json();

      // Always show suggestions for these fields
      if (result.suggestions && result.suggestions.length > 0) {
        setFieldSuggestions((prev) => ({
          ...prev,
          [fieldName]: result.suggestions.slice(0, 5),
        }));
        console.log(`[REAL-TIME VALIDATION] Found ${result.suggestions.length} suggestions for ${fieldName}`);
      } else {
        setFieldSuggestions((prev) => ({ ...prev, [fieldName]: [] }));
      }

      // Only show validation error if validation fails
      if (!result.valid) {
        const errorField = parseErrorField(result.message) || fieldName;
        console.log(`[REAL-TIME VALIDATION] Validation failed. Error: "${result.message}" -> Field: ${errorField}`);

        setFieldErrors((prev) => ({
          ...prev,
          [errorField]: result.message || `Invalid ${errorField}`,
        }));

        // Scroll to the error field
        setTimeout(() => {
          const fieldIdMap: { [key: string]: string } = {
            municipality: "shippingMunicipality",
            county: "shippingCounty",
            postalCode: "shippingPostalCode",
          };
          const elementId = fieldIdMap[errorField];
          const errorElement = document.getElementById(elementId);
          if (errorElement) {
            errorElement.scrollIntoView({ behavior: "smooth", block: "center" });
            errorElement.focus();
          }
        }, 100);
      } else {
        // On success, clear all address-related errors for these fields
        setFieldErrors((prev) => {
          const updated = { ...prev };
          delete updated.municipality;
          delete updated.postalCode;
          delete updated.county;
          return updated;
        });
      }
    } catch (err) {
      console.log(`[REAL-TIME VALIDATION] Error fetching suggestions for ${fieldName}:`, err);
      setFieldSuggestions((prev) => ({ ...prev, [fieldName]: [] }));
    } finally {
      setValidatingField(null);
    }
  };

  // Debounced field validation handler
  const handleFieldValidation = (fieldName: string, fieldValue: string) => {
    // Clear previous timer for this field
    if (debounceTimers.current[fieldName]) {
      clearTimeout(debounceTimers.current[fieldName]);
    }

    // Set new debounced timer (400ms delay)
    debounceTimers.current[fieldName] = setTimeout(() => {
      validateAddressField(fieldName, fieldValue);
    }, 400);
  };

  // Cleanup debounce timers on unmount
  useEffect(() => {
    return () => {
      Object.values(debounceTimers.current).forEach((timer) => clearTimeout(timer));
    };
  }, []);

  // Map frontend address format to backend ShippingAddress format
  const formatAddressForBackend = (frontendAddress: ShippingAddress) => {
    return {
      firstName: frontendAddress.firstName,
      lastName: frontendAddress.lastName,
      addressLine1: `${frontendAddress.street} ${frontendAddress.houseNumber}`.trim(),
      addressLine2: frontendAddress.buildingUnit || "",
      city: frontendAddress.municipality,
      state: frontendAddress.county,
      postalCode: frontendAddress.postalCode,
      country: frontendAddress.country,
      phone: frontendAddress.phone,
    };
  };

  const validateShippingAddress = async (): Promise<boolean> => {
    console.log('[ADDRESS VALIDATION] Validating shipping address:', shippingAddress);
    try {
      const res = await fetchWithRefresh(`/api/address/validate`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          country: shippingAddress.country || "EE",
          county: shippingAddress.county,
          municipality: shippingAddress.municipality,
          street: shippingAddress.street,
          houseNumber: shippingAddress.houseNumber,
          buildingUnit: shippingAddress.buildingUnit || undefined,
          postalCode: shippingAddress.postalCode,
        }),
      });

      // Handle non-OK responses
      if (!res.ok) {
        console.error(`[ADDRESS VALIDATION] API error: ${res.status} ${res.statusText}`);
        setAddressValidationError(`Unable to validate address (Server error: ${res.status})`);
        setAddressSuggestions([]);
        return false;
      }

      const validationResult = await res.json();
      console.log('[ADDRESS VALIDATION] Result:', validationResult);

      if (validationResult.valid) {
        setAddressValidationError(null);
        setAddressSuggestions([]);
        return true;
      } else {
        // Address is invalid - show error and suggestions
        const errorMsg = validationResult.message || "Invalid address";
        setAddressValidationError(errorMsg);
        setAddressSuggestions(validationResult.suggestions || []);
        console.log('[ADDRESS VALIDATION] Error:', errorMsg, 'Suggestions:', validationResult.suggestions);
        return false;
      }
    } catch (err: any) {
      console.log('[ADDRESS VALIDATION] Exception:', err);
      setAddressValidationError(err.message || "Address validation failed");
      setAddressSuggestions([]);
      return false;
    }
  };

  const fetchPaymentIntent = async () => {
    console.log('[CHECKOUT FETCH] fetchPaymentIntent called');
    // Log all fields before sending to backend
    console.log('[CHECKOUT FETCH] Checkout fields:', {
      cart,
      guestEmail,
      shippingAddress,
      billingAddress: sameAsShipping ? shippingAddress : billingAddress,
      customerNotes,
      paymentMethod,
      cardholderName,
    });
    if (!cart || !guestEmail || !shippingAddress.firstName || !shippingAddress.lastName || !shippingAddress.street || !shippingAddress.houseNumber || !shippingAddress.municipality || !shippingAddress.postalCode || !shippingAddress.country || !shippingAddress.phone) {
      console.log('[CHECKOUT FETCH] Validation failed - missing required fields');
      setError("Please fill in all required address fields");
      setClientSecret("");
      setProcessing(false);
      return;
    }

    // Validate address before proceeding
    const isAddressValid = await validateShippingAddress();
    if (!isAddressValid) {
      console.log('[CHECKOUT FETCH] Address validation failed');
      setClientSecret("");
      setProcessing(false);
      return;
    }

    console.log('[CHECKOUT FETCH] All validations passed, sending to backend');
    try {
      // Map frontend address format to backend format
      const backendShippingAddress = formatAddressForBackend(shippingAddress);
      const backendBillingAddress = formatAddressForBackend(sameAsShipping ? shippingAddress : billingAddress);

      const payloadObj = {
        cartId: cart.id,
        guestEmail,
        shippingAddress: backendShippingAddress,
        billingAddress: backendBillingAddress,
        customerNotes,
        paymentMethod,
        cardholderName,
      };
      console.log('[CHECKOUT FETCH] Sending payload:', payloadObj);
      const res = await fetchWithRefresh(`/api/orders/checkout`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payloadObj),
      });
      console.log('[CHECKOUT FETCH] Backend response status:', res.status, 'ok:', res.ok);
      if (res.ok) {
        const data = await res.json();
        console.log('[CHECKOUT FETCH] Full backend response:', data);
        console.log('[CHECKOUT FETCH] Received clientSecret:', data.clientSecret?.substring(0, 20) + '...');
        setClientSecret(data.clientSecret || "");
        setProcessing(false);
      } else {
        console.log('[CHECKOUT FETCH] Backend response not ok');
        const errorData = await res.json();
        setError(errorData.message || "Checkout failed");
        setClientSecret("");
        setProcessing(false);
      }
    } catch (err: any) {
      console.log('[CHECKOUT FETCH] Error fetching payment intent:', err);
      setError(err.message || "Checkout failed");
      setClientSecret("");
      setProcessing(false);
    }
  };

  const handleUnifiedCheckout = async (e: React.SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (processing) return;

    const missing = getMissingFields();
    if (missing.length > 0) {
      setError(`Please fill in all required fields: ${missing.join(", ")}`);
      return;
    }

    const formatError = validateFormats();
    if (formatError) {
      setError(formatError);
      return;
    }

    if (!stripeReady) {
      setError("Payment system is still loading. Please wait a moment.");
      return;
    }

    if (!cardComplete) {
      setError("Please enter your card details correctly.");
      return;
    }

    // Show confirmation dialog - user must confirm payment
    setShowConfirmDialog(true);
  };

  const handleConfirmAndPay = async () => {
    console.log('[CHECKOUT FLOW] handleConfirmAndPay called');
    setShowConfirmDialog(false);
    if (processing || !cart) {
      console.log('[CHECKOUT FLOW] Early return - processing:', processing, 'cart:', !!cart);
      return;
    }
    console.log('[CHECKOUT FLOW] Calling fetchPaymentIntent');
    setProcessing(true);
    setError(null);
    await fetchPaymentIntent();
  };

  const handleCancelConfirm = () => {
    console.log('[CHECKOUT FLOW] Cancelling confirmation dialog');
    setShowConfirmDialog(false);
  };

  // Trigger payment only when clientSecret, stripeReady, cardComplete are ready and not processing
  useEffect(() => {
    console.log('[PAYMENT TRIGGER CHECK]', { processing, stripeReady, cardComplete, clientSecret });
    if (!processing && stripeReady && cardComplete && clientSecret && clientSecret.match(/_secret_/)) {
      console.log('[PAYMENT TRIGGER] Setting shouldPay to true');
      setShouldPay(true);
    }
  }, [processing, stripeReady, cardComplete, clientSecret]);

  // Derived values for summary (move to just before return)
  const shipping = cart ? 9.99 : 0;
  const tax = cart ? cart.subtotal * 0.08 : 0;
  const total = cart ? cart.subtotal + shipping + tax : 0;

  return (
    <div className={styles.container} role="main">
      <h1 className={styles.pageTitle}>Checkout</h1>
      {showConfirmDialog && (
        <div className={styles.modalOverlay}>
          <div className={styles.modalContent}>
            <h3>Confirm Purchase</h3>
            <p>Your order total is <strong>${total.toFixed(2)}</strong></p>
            <p>Click "Confirm & Pay" to proceed with payment, or "Cancel" to review your order.</p>
            <div className={styles.modalButtonContainer}>
              <button
                onClick={handleCancelConfirm}
                className={styles.modalCancelButton}
              >
                Cancel
              </button>
              <button
                onClick={handleConfirmAndPay}
                className={styles.modalConfirmButton}
              >
                Confirm & Pay
              </button>
            </div>
          </div>
        </div>
      )}
      <div className={styles.checkoutContent}>
        <div className={styles.formSection}>
          {error && <div className={styles.errorAlert} role="alert" aria-live="polite">{error}</div>}
          {!confirmation ? (
            <Elements stripe={stripePromise}>
              <form onSubmit={handleUnifiedCheckout} className={styles.form}>
                <h2>Contact Information</h2>
                <div className={styles.formGroup}>
                  <label htmlFor="guestEmail">Email *</label>
                  <input type="email" id="guestEmail" required value={guestEmail} onChange={e => setGuestEmail(e.target.value)} autoComplete="email" />
                </div>

                {/* Maa-amet Address Component (inlined) */}
                <div className={styles.maaametSection}>
                  <div
                    ref={maaametContainerRef}
                    id="InAadressDiv"
                    className={styles.maaametAddressInputContainer}
                  />
                  <p className={styles.maaametInfo}>
                    💡 The address above is validated against the official Estonian address registry (Maa-amet).
                  </p>
                </div>

                <h2>Shipping Address</h2>

                {/* Name Fields */}
                <div className={styles.formRow}>
                  <div className={styles.formGroup}>
                    <label htmlFor="shippingFirstName">First Name *</label>
                    <input type="text" id="shippingFirstName" required value={shippingAddress.firstName} onChange={e => handleInputChange(setShippingAddress, "firstName", e.target.value)} />
                  </div>
                  <div className={styles.formGroup}>
                    <label htmlFor="shippingLastName">Last Name *</label>
                    <input type="text" id="shippingLastName" required value={shippingAddress.lastName} onChange={e => handleInputChange(setShippingAddress, "lastName", e.target.value)} />
                  </div>
                </div>

                {addressValidationError && (
                  <div className={`${styles.errorAlert} ${styles.errorAlertWithMargin}`} role="alert">
                    <strong>Address Error:</strong> {addressValidationError}
                    {addressSuggestions && addressSuggestions.length > 0 && (
                      <div className={styles.errorMessageDiv}>
                        <p><strong>Did you mean:</strong></p>
                        <ul className={styles.errorMessageList}>
                          {addressSuggestions.map((suggestion, idx) => (
                            <li key={idx} className={styles.errorMessageItem}>
                              <button
                                type="button"
                                onClick={() => {
                                  setShippingAddress({
                                    ...shippingAddress,
                                    street: suggestion.street || shippingAddress.street,
                                    municipality: suggestion.municipality || shippingAddress.municipality,
                                    county: suggestion.county || shippingAddress.county,
                                    houseNumber: suggestion.houseNumber || shippingAddress.houseNumber,
                                    postalCode: suggestion.postalCode || shippingAddress.postalCode,
                                  });
                                  setAddressValidationError(null);
                                  setAddressSuggestions([]);
                                }}
                                className={styles.suggestionLink}
                              >
                                {suggestion.street} {suggestion.houseNumber}, {suggestion.locality || suggestion.municipality}, {suggestion.county}, {suggestion.postalCode}
                              </button>
                            </li>
                          ))}
                        </ul>
                      </div>
                    )}
                  </div>
                )}

                <div className={styles.formRow}>
                  <div className={`${styles.formGroup} ${styles.formGroupWithSuggestions} ${fieldErrors.street ? styles.fieldErrorContainer : ''} ${styles.formGroupRelative}`}>
                    <label htmlFor="shippingStreet">Street Name *</label>
                    <input
                      type="text"
                      id="shippingStreet"
                      required
                      value={shippingAddress.street}
                      onChange={e => {
                        handleInputChange(setShippingAddress, "street", e.target.value);
                      }}
                      autoComplete="street-address"
                      placeholder="e.g., Pikk, Viru, Karu"
                      className={`${fieldErrors.street ? styles.fieldError : ''} ${fieldErrors.street ? styles.inputErrorStyle : styles.inputDefaultStyle}`}
                    />
                    {fieldErrors.street && (
                      <div className={styles.fieldErrorMessage}>
                        <span className={styles.fieldErrorIcon}>⚠</span>
                        {fieldErrors.street}
                      </div>
                    )}
                    {fieldSuggestions.street && fieldSuggestions.street.length > 0 && (
                      <div className={styles.suggestionDropdown}>
                        {fieldSuggestions.street.map((suggestion, idx) => (
                          <button
                            key={idx}
                            type="button"
                            onClick={() => {
                              setShippingAddress(prev => ({
                                ...prev,
                                street: suggestion.street || prev.street,
                              }));
                              setFieldSuggestions(prev => ({ ...prev, street: [] }));
                              setFieldErrors(prev => {
                                const updated = { ...prev };
                                delete updated.street;
                                return updated;
                              });
                            }}
                            className={styles.suggestionBtn}
                          >
                            {suggestion.street}
                          </button>
                        ))}
                      </div>
                    )}
                  </div>
                  <div className={`${styles.formGroup} ${fieldErrors.houseNumber ? styles.fieldErrorContainer : ''}`}>
                    <label htmlFor="shippingHouseNumber">House Number *</label>
                    <input
                      type="text"
                      id="shippingHouseNumber"
                      required
                      value={shippingAddress.houseNumber}
                      onChange={e => {
                        handleInputChange(setShippingAddress, "houseNumber", e.target.value);
                      }}
                      autoComplete="street-address"
                      placeholder="e.g., 64, 64a, 64/1"
                      className={`${fieldErrors.houseNumber ? styles.fieldError : ''} ${fieldErrors.houseNumber ? styles.inputErrorStyle : styles.inputErrorDefault}`}
                    />
                    {fieldErrors.houseNumber && (
                      <div className={styles.fieldErrorMessage}>
                        <span className={styles.fieldErrorIcon}>⚠</span>
                        {fieldErrors.houseNumber}
                      </div>
                    )}
                  </div>
                </div>
                <div className={styles.formGroup}>
                  <label htmlFor="shippingBuildingUnit">Building Unit (Apt/Suite)</label>
                  <input type="text" id="shippingBuildingUnit" value={shippingAddress.buildingUnit} onChange={e => handleInputChange(setShippingAddress, "buildingUnit", e.target.value)} placeholder="e.g., 42, 3-5, etc. (optional)" />
                </div>

                <div className={styles.addressDetailsBox}>
                  <div className={styles.formRow}>
                    <div className={`${styles.formGroup} ${styles.formGroupWithSuggestions} ${fieldErrors.postalCode ? styles.fieldErrorContainer : ''}`}>
                      <label htmlFor="shippingPostalCode">Postal Code *</label>
                      <input
                        type="text"
                        id="shippingPostalCode"
                        required
                        value={shippingAddress.postalCode}
                        onChange={e => {
                          handleInputChange(setShippingAddress, "postalCode", e.target.value);
                          handleFieldValidation("postalCode", e.target.value);
                        }}
                        onBlur={e => handleFieldValidation("postalCode", e.target.value)}
                        autoComplete="postal-code"
                        placeholder="e.g., 10133 (5 digits)"
                        maxLength={5}
                        className={fieldErrors.postalCode ? styles.fieldError : ''}
                        style={fieldErrors.postalCode ? { borderColor: '#dc3545', backgroundColor: '#fff5f5' } : {}}
                      />
                      {fieldErrors.postalCode && (
                        <div className={styles.fieldErrorMessage}>
                          <span className={styles.fieldErrorIcon}>⚠</span>
                          {fieldErrors.postalCode}
                        </div>
                      )}
                      {fieldSuggestions.postalCode && fieldSuggestions.postalCode.length > 0 && (
                        <div className={styles.suggestionDropdown}>
                          {fieldSuggestions.postalCode.map((suggestion, idx) => (
                            <button
                              key={idx}
                              type="button"
                              onClick={() => {
                                const newPostalCode = suggestion.postalCode || shippingAddress.postalCode;

                                setShippingAddress(prev => ({
                                  ...prev,
                                  postalCode: newPostalCode,
                                }));
                                setFieldSuggestions(prev => ({ ...prev, postalCode: [] }));
                                setFieldErrors(prev => {
                                  const updated = { ...prev };
                                  delete updated.postalCode;
                                  return updated;
                                });

                                // Validate immediately after autofill
                                setTimeout(() => {
                                  validateAddressField("postalCode", newPostalCode);
                                }, 0);
                              }}
                              className={styles.suggestionBtn}
                            >
                              {suggestion.postalCode}
                            </button>
                          ))}
                        </div>
                      )}
                    </div>
                    <div className={`${styles.formGroup} ${styles.formGroupWithSuggestions} ${fieldErrors.municipality ? styles.fieldErrorContainer : ''}`}>
                      <label htmlFor="shippingMunicipality">Municipality / City *</label>
                      <input
                        type="text"
                        id="shippingMunicipality"
                        required
                        value={shippingAddress.municipality}
                        onChange={e => {
                          handleInputChange(setShippingAddress, "municipality", e.target.value);
                          handleFieldValidation("municipality", e.target.value);
                        }}
                        autoComplete="address-level2"
                        placeholder="Type city name (e.g., Tallinn, Tartu)..."
                        className={fieldErrors.municipality ? styles.fieldError : ''}
                        style={fieldErrors.municipality ? { borderColor: '#dc3545', backgroundColor: '#fff5f5' } : {}}
                      />
                      {fieldErrors.municipality && (
                        <div className={styles.fieldErrorMessage}>
                          <span className={styles.fieldErrorIcon}>⚠</span>
                          {fieldErrors.municipality}
                        </div>
                      )}
                      {fieldSuggestions.municipality && fieldSuggestions.municipality.length > 0 && (
                        <div className={styles.suggestionDropdown}>
                          {fieldSuggestions.municipality.map((suggestion, idx) => (
                            <button
                              key={idx}
                              type="button"
                              onClick={() => {
                                const newMunicipality = suggestion.municipality || shippingAddress.municipality;
                                const newCounty = suggestion.county || shippingAddress.county;

                                setShippingAddress(prev => ({
                                  ...prev,
                                  municipality: newMunicipality,
                                  county: newCounty,
                                }));
                                setFieldSuggestions(prev => ({ ...prev, municipality: [] }));
                                setFieldErrors(prev => {
                                  const updated = { ...prev };
                                  delete updated.municipality;
                                  return updated;
                                });

                                // Validate immediately after autofill
                                setTimeout(() => {
                                  validateAddressField("municipality", newMunicipality);
                                }, 0);
                              }}
                              className={styles.suggestionBtn}
                            >
                              {suggestion.municipality}{suggestion.county ? ` (${suggestion.county})` : ''}
                            </button>
                          ))}
                        </div>
                      )}
                    </div>
                    <div className={`${styles.formGroup} ${styles.formGroupWithSuggestions} ${fieldErrors.county ? styles.fieldErrorContainer : ''}`}>
                      <label htmlFor="shippingCounty">County / Region</label>
                      <input
                        type="text"
                        id="shippingCounty"
                        value={shippingAddress.county}
                        onChange={e => {
                          handleInputChange(setShippingAddress, "county", e.target.value);
                          handleFieldValidation("county", e.target.value);
                        }}
                        autoComplete="address-level1"
                        placeholder="Type county name (optional)..."
                        className={fieldErrors.county ? styles.fieldError : ''}
                        style={fieldErrors.county ? { borderColor: '#dc3545', backgroundColor: '#fff5f5' } : {}}
                      />
                      {fieldErrors.county && (
                        <div className={styles.fieldErrorMessage}>
                          <span className={styles.fieldErrorIcon}>⚠</span>
                          {fieldErrors.county}
                        </div>
                      )}
                      {fieldSuggestions.county && fieldSuggestions.county.length > 0 && (
                        <div className={styles.suggestionDropdown}>
                          {fieldSuggestions.county.map((suggestion, idx) => (
                            <button
                              key={idx}
                              type="button"
                              onClick={() => {
                                const newCounty = suggestion.county || shippingAddress.county;

                                setShippingAddress(prev => ({
                                  ...prev,
                                  county: newCounty,
                                }));
                                setFieldSuggestions(prev => ({ ...prev, county: [] }));
                                setFieldErrors(prev => {
                                  const updated = { ...prev };
                                  delete updated.county;
                                  return updated;
                                });

                                // Validate immediately after autofill
                                setTimeout(() => {
                                  validateAddressField("county", newCounty);
                                }, 0);
                              }}
                              className={styles.suggestionBtn}
                            >
                              {suggestion.county}
                            </button>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>
                  <div className={styles.formRow}>
                    <div className={styles.formGroup}>
                      <label htmlFor="shippingCountry">Country *</label>
                      <select id="shippingCountry" required value={shippingAddress.country} onChange={e => handleInputChange(setShippingAddress, "country", e.target.value)}>
                        {countries.map(c => (
                          <option key={c.value} value={c.value}>{c.label}</option>
                        ))}
                      </select>
                    </div>
                  </div>
                </div>
                {/* End of Address Details Section */}

                <div className={styles.formGroup}>
                  <label htmlFor="shippingPhone">Phone Number *</label>
                  <input type="tel" id="shippingPhone" required value={shippingAddress.phone} onChange={e => handleInputChange(setShippingAddress, "phone", e.target.value)} autoComplete="tel" />
                </div>
                <div className={styles.checkboxGroup}>
                  <input type="checkbox" id="sameAsShipping" checked={sameAsShipping} onChange={e => setSameAsShipping(e.target.checked)} />
                  <label htmlFor="sameAsShipping">Billing address same as shipping</label>
                </div>
                {!sameAsShipping && (
                  <>
                    <h2>Billing Address</h2>
                    <div className={styles.formRow}>
                      <div className={styles.formGroup}>
                        <label htmlFor="billingFirstName">First Name *</label>
                        <input type="text" id="billingFirstName" required value={billingAddress.firstName} onChange={e => handleInputChange(setBillingAddress, "firstName", e.target.value)} />
                      </div>
                      <div className={styles.formGroup}>
                        <label htmlFor="billingLastName">Last Name *</label>
                        <input type="text" id="billingLastName" required value={billingAddress.lastName} onChange={e => handleInputChange(setBillingAddress, "lastName", e.target.value)} />
                      </div>
                    </div>
                    <div className={styles.formRow}>
                      <div className={`${styles.formGroup} ${styles.formGroupRelative}`}>
                        <label htmlFor="billingStreet">Street Name *</label>
                        <input
                          type="text"
                          id="billingStreet"
                          required
                          value={billingAddress.street}
                          onChange={e => handleInputChange(setBillingAddress, "street", e.target.value)}
                          autoComplete="street-address"
                        />
                      </div>
                      <div className={styles.formGroup}>
                        <label htmlFor="billingHouseNumber">House Number *</label>
                        <input type="text" id="billingHouseNumber" required value={billingAddress.houseNumber} onChange={e => handleInputChange(setBillingAddress, "houseNumber", e.target.value)} autoComplete="street-address" />
                      </div>
                    </div>
                    <div className={styles.formGroup}>
                      <label htmlFor="billingBuildingUnit">Building Unit (Apt/Suite)</label>
                      <input type="text" id="billingBuildingUnit" value={billingAddress.buildingUnit} onChange={e => handleInputChange(setBillingAddress, "buildingUnit", e.target.value)} />
                    </div>
                    <div className={styles.formRow}>
                      <div className={`${styles.formGroup} ${styles.formGroupRelative}`}>
                        <label htmlFor="billingMunicipality">Municipality / City *</label>
                        <input
                          type="text"
                          id="billingMunicipality"
                          required
                          value={billingAddress.municipality}
                          onChange={e => handleInputChange(setBillingAddress, "municipality", e.target.value)}
                          autoComplete="address-level2"
                        />
                      </div>
                      <div className={`${styles.formGroup} ${styles.formGroupRelative}`}>
                        <label htmlFor="billingCounty">County / Region *</label>
                        <input
                          type="text"
                          id="billingCounty"
                          required
                          value={billingAddress.county}
                          onChange={e => handleInputChange(setBillingAddress, "county", e.target.value)}
                          autoComplete="address-level1"
                        />
                      </div>
                      <div className={styles.formGroup}>
                        <label htmlFor="billingPostalCode">Postal Code *</label>
                        <input type="text" id="billingPostalCode" required value={billingAddress.postalCode} onChange={e => handleInputChange(setBillingAddress, "postalCode", e.target.value)} autoComplete="postal-code" />
                      </div>
                    </div>
                    {/* Country field removed for Estonian-only addresses */}
                    <div className={styles.formRow}>
                      <div className={styles.formGroup}>
                        <label htmlFor="billingCountry">Country *</label>
                        <select id="billingCountry" required value={billingAddress.country} onChange={e => handleInputChange(setBillingAddress, "country", e.target.value)}>
                          {countries.map(c => (
                            <option key={c.value} value={c.value}>{c.label}</option>
                          ))}
                        </select>
                      </div>
                      <div className={styles.formGroup}>
                        <label htmlFor="billingPhone">Phone Number *</label>
                        <input type="tel" id="billingPhone" required value={billingAddress.phone} onChange={e => handleInputChange(setBillingAddress, "phone", e.target.value)} autoComplete="tel" />
                      </div>
                    </div>
                  </>
                )}
                <div className={styles.formGroup}>
                  <label htmlFor="customerNotes">Customer Notes (optional)</label>
                  <textarea
                    id="customerNotes"
                    value={customerNotes}
                    onChange={e => setCustomerNotes(e.target.value)}
                    rows={3}
                    placeholder="Add any extra details or instructions for your order..."
                    className={styles.textareaVertical}
                  />
                </div>
                <h2>Payment Information</h2>
                <fieldset className={styles.paymentMethodFieldset}>
                  <legend className={styles.fieldsetLegend}>Select Card Type *</legend>
                  <div className={styles.paymentMethods}>
                    <label className={`${styles.paymentOption} ${paymentMethod === "visa" ? styles.selected : ""}`} htmlFor="visa">
                      <input type="radio" id="visa" name="paymentMethod" value="visa" checked={paymentMethod === "visa"} onChange={() => setPaymentMethod("visa")} className={styles.radioInput} />
                      <div className={styles.cardBrand}><span>Visa</span></div>
                    </label>
                    <label className={`${styles.paymentOption} ${paymentMethod === "mastercard" ? styles.selected : ""}`} htmlFor="mastercard">
                      <input type="radio" id="mastercard" name="paymentMethod" value="mastercard" checked={paymentMethod === "mastercard"} onChange={() => setPaymentMethod("mastercard")} className={styles.radioInput} />
                      <div className={styles.cardBrand}><span>Mastercard</span></div>
                    </label>
                    <label className={`${styles.paymentOption} ${paymentMethod === "amex" ? styles.selected : ""}`} htmlFor="amex">
                      <input type="radio" id="amex" name="paymentMethod" value="amex" checked={paymentMethod === "amex"} onChange={() => setPaymentMethod("amex")} className={styles.radioInput} />
                      <div className={styles.cardBrand}><span>American Express</span></div>
                    </label>
                  </div>
                </fieldset>
                <div className={styles.cardForm}>
                  <div className={styles.formGroup}>
                    <label htmlFor="cardholderName">Cardholder Name *</label>
                    <input type="text" id="cardholderName" required value={cardholderName} onChange={e => setCardholderName(e.target.value)} autoComplete="cc-name" />
                  </div>
                  <StripePaymentForm
                    clientSecret={clientSecret}
                    setClientSecret={setClientSecret}
                    billingAddress={sameAsShipping ? shippingAddress : billingAddress}
                    shippingAddress={shippingAddress}
                    guestEmail={guestEmail}
                    cardholderName={cardholderName}
                    shouldPay={shouldPay}
                    setShouldPay={setShouldPay}
                    processing={processing}
                    setProcessing={setProcessing}
                    onPaymentResult={handlePaymentResult}
                    onStripeReady={setStripeReady}
                    onCardComplete={setCardComplete}
                  />
                  <button
                    type="submit"
                    className={styles.checkoutBtn}
                    disabled={processing}
                  >
                    {processing ? "Processing..." : "Place Order & Pay"}
                  </button>
                </div>
              </form>
            </Elements>
          ) : (
            <div className={styles.confirmation}>
              <div className={styles.successIcon}>
                <svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
                  <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14" />
                  <polyline points="22 4 12 14.01 9 11.01" />
                </svg>
              </div>
              <h2>Order Confirmed!</h2>
              <p>Thank you for your purchase. We&apos;ve sent a confirmation email to {confirmation.email}</p>
              <p className={styles.orderNumber}>Order #: {confirmation.orderId}</p>
              {orderLoading && <div>Loading order summary...</div>}
              {orderDetails && (
                <div className={styles.orderSummaryDetails}>
                  <h3>Order Summary</h3>
                  <div className={styles.cartItems}>
                    {orderDetails.items && orderDetails.items.map((item: any) => (
                      <div key={item.id} className={styles.cartItem}>
                        {item.imageUrl && (
                          <ProductImage src={item.imageUrl} alt={item.productName} width={60} height={60} loading="eager" className={styles.itemImage} />
                        )}
                        <div className={styles.itemInfo}>
                          <span className={styles.itemName}>{item.productName}</span>
                          <span className={styles.itemQuantity}>Quantity: {item.quantity}</span>
                          <span className={styles.itemPrice}>${(item.unitPrice * item.quantity).toFixed(2)}</span>
                        </div>
                      </div>
                    ))}
                  </div>
                  <div className={styles.summaryTotal}><span>Total</span><span>${orderDetails.totalAmount?.toFixed(2)}</span></div>
                  <div className={styles.shippingInfo}>
                    <h4>Shipping To</h4>
                    <p>
                      {orderDetails.shippingAddress?.addressLine1}<br />
                      {orderDetails.shippingAddress?.city}, {orderDetails.shippingAddress?.state} {orderDetails.shippingAddress?.postalCode}<br />
                      {orderDetails.shippingAddress?.country}
                    </p>
                  </div>
                </div>
              )}
              <Link href="/shop" className={styles.primaryBtn}>Continue Shopping</Link>
            </div>
          )}
        </div>
        {/* Hide order summary sidebar after confirmation, show only in form mode */}
        {!confirmation && (
          <aside className={styles.orderSummary} aria-label="Order summary">
            <h2>Order Summary</h2>
            {cart && cart.items && cart.items.length > 0 ? (
              <>
                <div className={styles.cartItems}>
                  {cart.items.map((item) => (
                    <div key={item.id} className={styles.cartItem}>
                      <div className={styles.itemImageContainer}>
                        {item.imageUrl && (
                          <ProductImage src={item.imageUrl} alt={item.productName} width={60} height={60} loading="eager" className={styles.itemImage} />
                        )}
                      </div>
                      <div className={styles.itemInfo}>
                        <span className={styles.itemName}>{item.productName}</span>
                        <span className={styles.itemQuantity}>Qty: {item.quantity}</span>
                        <span className={styles.itemPrice}>${(item.unitPrice * item.quantity).toFixed(2)}</span>
                      </div>
                    </div>
                  ))}
                </div>
              </>
            ) : (
              <div className={styles.emptyCart}>
                <p>Your cart is empty</p>
                <Link href="/shop" className={styles.primaryBtn}>Continue Shopping</Link>
              </div>
            )}
            <hr className={styles.divider} />
            <div className={styles.summaryRow}><span>Subtotal</span><span>${cart?.subtotal?.toFixed(2) ?? '0.00'}</span></div>
            <div className={styles.summaryRow}><span>Shipping</span><span>${(typeof shipping !== 'undefined' ? shipping.toFixed(2) : '0.00')}</span></div>
            <div className={styles.summaryRow}><span>Tax (8%)</span><span>${(typeof tax !== 'undefined' ? tax.toFixed(2) : '0.00')}</span></div>
            <hr className={styles.divider} />
            <div className={styles.summaryTotal}><span>Total</span><span>${(typeof total !== 'undefined' ? total.toFixed(2) : '0.00')}</span></div>
          </aside>
        )}
        {/* Show orderDetails summary after confirmation */}
        {confirmation && orderDetails && (
          <aside className={styles.orderSummary} aria-label="Order summary">
            <h2>Order Summary</h2>
            <div className={styles.cartItems}>
              {orderDetails.items?.map((item: any) => (
                <div key={item.id} className={styles.cartItem}>
                  {item.imageUrl && (
                    <ProductImage src={item.imageUrl} alt={item.productName} width={60} height={60} loading="eager" className={styles.itemImage} />
                  )}
                  <div className={styles.itemInfo}>
                    <span className={styles.itemName}>{item.productName}</span>
                    <span className={styles.itemQuantity}>Qty: {item.quantity}</span>
                    <span className={styles.itemPrice}>${(item.unitPrice * item.quantity).toFixed(2)}</span>
                  </div>
                </div>
              ))}
            </div>
            <hr className={styles.divider} />
            <div className={styles.summaryRow}><span>Subtotal</span><span>${orderDetails.subtotal?.toFixed(2) ?? '0.00'}</span></div>
            <div className={styles.summaryRow}><span>Shipping</span><span>${orderDetails.shippingAmount?.toFixed(2) ?? '0.00'}</span></div>
            <div className={styles.summaryRow}><span>Tax (8%)</span><span>${orderDetails.taxAmount?.toFixed(2) ?? '0.00'}</span></div>
            <hr className={styles.divider} />
            <div className={styles.summaryTotal}><span>Total</span><span>${orderDetails.totalAmount?.toFixed(2) ?? '0.00'}</span></div>
          </aside>
        )}
      </div>
    </div >
  );
}
