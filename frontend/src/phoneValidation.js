const ALLOWED_PHONE_PATTERN = /^\+?[0-9(][0-9\s\-().]*$/;

export function validateOptionalPhone(rawPhone) {
  if (rawPhone == null || rawPhone.trim() === "") {
    return { valid: true, value: "" };
  }
  const trimmed = rawPhone.trim();
  if (!ALLOWED_PHONE_PATTERN.test(trimmed)) {
    return {
      valid: false,
      error: "Phone number may only contain digits, spaces, dashes, parentheses, and an optional leading +.",
    };
  }
  const digits = trimmed.replace(/\D/g, "");
  if (digits.length < 7 || digits.length > 15) {
    return {
      valid: false,
      error: "Phone number must contain between 7 and 15 digits.",
    };
  }
  return { valid: true, value: trimmed };
}
