// Oturum açmış oyuncunun kendi hesabını siler. Kimin silineceği istekten değil, doğrulanan oturumdan
// alınır; açık kalmış bir telefon yetmesin diye şifre de yeniden sorulur.
//
// Yönetici anahtarı yalnızca burada, Supabase'in fonksiyona verdiği ortam değişkenindedir.

const url = Deno.env.get("SUPABASE_URL")!;
const adminKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;

const reply = (status: number, code: string) =>
  new Response(JSON.stringify({ code }), {
    status,
    headers: { "Content-Type": "application/json" },
  });

/** Yönetici yetkisiyle istek; başarısızsa hata fırlatır. */
async function admin(method: string, path: string, body?: unknown): Promise<Response> {
  const response = await fetch(url + path, {
    method,
    headers: {
      apikey: adminKey,
      Authorization: `Bearer ${adminKey}`,
      "Content-Type": "application/json",
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!response.ok) throw new Error(`${method} ${path.split("?")[0]}: ${response.status}`);
  return response;
}

async function deleteAvatars(userId: string) {
  const page = 100;
  while (true) {
    const list = await admin("POST", "/storage/v1/object/list/avatars", { prefix: userId, limit: page });
    const files: { name: string }[] = await list.json();
    if (files.length === 0) return;
    await admin("DELETE", "/storage/v1/object/avatars", {
      prefixes: files.map((file) => `${userId}/${file.name}`),
    });
    if (files.length < page) return;
  }
}

Deno.serve(async (request) => {
  if (request.method !== "POST") return reply(405, "method_not_allowed");

  const session = await fetch(`${url}/auth/v1/user`, {
    headers: { apikey: adminKey, Authorization: request.headers.get("Authorization") ?? "" },
  });
  if (!session.ok) return reply(401, "session_expired");
  const user: { id?: string; email?: string } = await session.json();
  if (!user.id || !user.email) return reply(401, "session_expired");

  const password = await request.json().then((body) => body?.password, () => undefined);
  if (typeof password !== "string" || password === "") return reply(400, "invalid_credentials");

  const check = await fetch(`${url}/auth/v1/token?grant_type=password`, {
    method: "POST",
    headers: { apikey: adminKey, "Content-Type": "application/json" },
    body: JSON.stringify({ email: user.email, password }),
  });
  if (check.status === 429) return reply(429, "over_request_rate_limit");
  if (check.status >= 500) return reply(502, "unexpected_failure");
  if (!check.ok) return reply(403, "invalid_credentials");

  try {
    // Hesap en son silinir: önceki bir adım başarısız olursa oyuncu yeniden deneyebilir.
    await deleteAvatars(user.id);
    await admin("DELETE", `/rest/v1/User%20Profiles?id=eq.${user.id}`);
    await admin("DELETE", `/auth/v1/admin/users/${user.id}`);
  } catch (error) {
    console.error("delete-account", error instanceof Error ? error.message : error);
    return reply(500, "unexpected_failure");
  }
  return reply(200, "deleted");
});
