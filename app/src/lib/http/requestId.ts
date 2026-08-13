/**
 * Correlação client -> Sentry -> log do servidor (ver docs/FRONTEND_PLAN.md).
 * Não precisa ser criptograficamente forte, só único o bastante por request.
 */
export function generateRequestId(): string {
  const hex = () => Math.floor(Math.random() * 16).toString(16);
  const template = "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx";
  return template.replace(/[xy]/g, (c) => {
    if (c === "y") {
      const v = (Math.floor(Math.random() * 16) & 0x3) | 0x8;
      return v.toString(16);
    }
    return hex();
  });
}
