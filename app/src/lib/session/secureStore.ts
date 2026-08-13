import { Platform } from "react-native";
import * as SecureStore from "expo-secure-store";

/**
 * Refresh token vive só aqui (Keychain/Keystore no nativo). Access token
 * nunca entra em SecureStore nem AsyncStorage — só em memória (ver
 * lib/session/store.ts).
 *
 * expo-secure-store não implementa web (usa Keychain/Keystore nativos, que
 * não existem em navegador). O alvo real é o app nativo; `localStorage` aqui
 * só destrava `expo start --web` para dev/demo — nunca é o caminho de produção.
 */
const REFRESH_TOKEN_KEY = "sportsapp.refreshToken";

export async function getRefreshToken(): Promise<string | null> {
  if (Platform.OS === "web") return localStorage.getItem(REFRESH_TOKEN_KEY);
  return SecureStore.getItemAsync(REFRESH_TOKEN_KEY);
}

export async function setRefreshToken(token: string): Promise<void> {
  if (Platform.OS === "web") {
    localStorage.setItem(REFRESH_TOKEN_KEY, token);
    return;
  }
  await SecureStore.setItemAsync(REFRESH_TOKEN_KEY, token);
}

export async function clearRefreshToken(): Promise<void> {
  if (Platform.OS === "web") {
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    return;
  }
  await SecureStore.deleteItemAsync(REFRESH_TOKEN_KEY);
}
