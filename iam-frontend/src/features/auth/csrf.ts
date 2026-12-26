export type CsrfTokenPayload = {
  token: string;
  parameterName: string;
  headerName: string;
};

export async function fetchCsrfToken(): Promise<CsrfTokenPayload> {
  const response = await fetch("/csrf", {
    method: "GET",
    credentials: "same-origin",
    cache: "no-store",
    headers: { Accept: "application/json" }
  });
  if (!response.ok) {
    throw new Error(`Unable to initialize CSRF token (HTTP ${response.status})`);
  }
  const data = (await response.json()) as Partial<CsrfTokenPayload>;
  if (!data.token || !data.parameterName || !data.headerName) {
    throw new Error("Invalid CSRF token response");
  }
  return {
    token: data.token,
    parameterName: data.parameterName,
    headerName: data.headerName
  };
}
