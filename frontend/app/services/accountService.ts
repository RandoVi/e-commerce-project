// Account Service - Handles user/account API calls
import { User, ShippingAddress, TwoFactorStatus } from "../types/types";
import { fetchWithRefresh } from "./fetchWithRefresh";

// Transform flat UserProfileDTO from backend to nested User structure
function mapUserProfileDTOToUser(dto: any): User {
  return {
    id: dto.id || 0,
    email: dto.email,
    authType: dto.authType,
    name: dto.firstName && dto.lastName ? `${dto.firstName} ${dto.lastName}` : dto.firstName || dto.lastName || "",
    shippingAddress: {
      firstName: dto.firstName || "",
      lastName: dto.lastName || "",
      street: dto.street || "",
      houseNumber: dto.houseNumber || "",
      buildingUnit: dto.buildingUnit || "",
      municipality: dto.municipality || "",
      county: dto.county || "",
      postalCode: dto.postalCode || "",
      country: dto.country || "EE",
      phone: dto.phone || "",
    },
    billingAddress: {
      firstName: dto.billingFirstName || "",
      lastName: dto.billingLastName || "",
      street: dto.billingStreet || "",
      houseNumber: dto.billingHouseNumber || "",
      buildingUnit: dto.billingBuildingUnit || "",
      municipality: dto.billingMunicipality || "",
      county: dto.billingCounty || "",
      postalCode: dto.billingPostalCode || "",
      country: dto.billingCountry || "EE",
      phone: dto.billingPhone || "",
    },
    emailVerified: dto.emailVerified || false,
  };
}

export async function getAccount(): Promise<User> {
  const res = await fetchWithRefresh(`/api/account/me`, {
    method: "GET",
  });
  if (!res.ok) throw new Error("Failed to fetch account");
  const dto = await res.json();
  return mapUserProfileDTOToUser(dto);
}

export async function updateAccount(updates: Partial<User>): Promise<User> {
  // Transform updates from nested User structure to flat UserProfileDTO structure
  const payload: any = {};
  if (updates.email !== undefined) payload.email = updates.email;
  if (updates.name !== undefined) {
    const [firstName, ...lastNameParts] = updates.name.split(" ");
    payload.firstName = firstName;
    payload.lastName = lastNameParts.join(" ");
  }

  if (updates.shippingAddress) {
    payload.firstName = updates.shippingAddress.firstName;
    payload.lastName = updates.shippingAddress.lastName;
    payload.street = updates.shippingAddress.street;
    payload.houseNumber = updates.shippingAddress.houseNumber;
    payload.buildingUnit = updates.shippingAddress.buildingUnit;
    payload.municipality = updates.shippingAddress.municipality;
    payload.county = updates.shippingAddress.county;
    payload.postalCode = updates.shippingAddress.postalCode;
    payload.country = updates.shippingAddress.country;
    payload.phone = updates.shippingAddress.phone;
  }

  if (updates.billingAddress) {
    payload.billingFirstName = updates.billingAddress.firstName;
    payload.billingLastName = updates.billingAddress.lastName;
    payload.billingStreet = updates.billingAddress.street;
    payload.billingHouseNumber = updates.billingAddress.houseNumber;
    payload.billingBuildingUnit = updates.billingAddress.buildingUnit;
    payload.billingMunicipality = updates.billingAddress.municipality;
    payload.billingCounty = updates.billingAddress.county;
    payload.billingPostalCode = updates.billingAddress.postalCode;
    payload.billingCountry = updates.billingAddress.country;
    payload.billingPhone = updates.billingAddress.phone;
  }

  const res = await fetchWithRefresh(`/api/account/me`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  if (!res.ok) throw new Error("Failed to update account");
  const dto = await res.json();
  return mapUserProfileDTOToUser(dto);
}

export async function updateShippingAddress(address: ShippingAddress): Promise<User> {
  // Transform ShippingAddress to the format expected by backend
  const payload = {
    firstName: address.firstName,
    lastName: address.lastName,
    street: address.street,
    houseNumber: address.houseNumber,
    buildingUnit: address.buildingUnit,
    municipality: address.municipality,
    county: address.county,
    postalCode: address.postalCode,
    country: address.country,
    phone: address.phone,
  };

  const res = await fetchWithRefresh(`/api/account/shipping-address`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  if (!res.ok) throw new Error("Failed to update shipping address");
  const dto = await res.json();
  return mapUserProfileDTOToUser(dto);
}

export async function getTwoFactorStatus(): Promise<TwoFactorStatus> {
  const res = await fetchWithRefresh(`/api/2fa/status`, {
    method: "GET",
    credentials: "include",
  });
  if (!res.ok) throw new Error("Failed to fetch 2FA status");
  return res.json();
}

export async function enableTwoFactor(password: string): Promise<any> {
  const res = await fetchWithRefresh(`/api/2fa/setup`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ password }),
    credentials: "include",
  });
  if (!res.ok) throw new Error("Failed to enable 2FA");
  return res.json();
}

export async function disableTwoFactor(password: string): Promise<any> {
  const res = await fetchWithRefresh(`/api/2fa/disable`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ password }),
    credentials: "include",
  });
  if (!res.ok) throw new Error("Failed to disable 2FA");
  return res.json();
}

export async function resendVerificationEmail(email: string): Promise<void> {
    const res = await fetchWithRefresh(`/api/auth/email-verification/resend?email=${encodeURIComponent(email)}`, {
      method: "POST",
    });
  if (!res.ok) throw new Error("Failed to resend verification email");
}
