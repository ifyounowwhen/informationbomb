-- Hesap sistemi: "User Profiles" tablosunun kuralları, yetkileri ve avatar deposu.
--
-- Mevcut tabloya, politikalara ve kayıt tetikleyicisine dokunmaz, hiçbir satırı silmez. Birden çok kez
-- çalıştırılabilir. Tek işlemdir: bir adım başarısız olursa hiçbiri uygulanmaz.

begin;

-- 1. Kullanıcı adı: 3-20 harf, rakam veya alt çizgi; büyük/küçük harf fark etmeksizin benzersiz.
create unique index if not exists user_profiles_username_key
  on public."User Profiles" (lower(username));

-- "not valid": eski satırlar denetlenmez, yeni ve değişen satırlar denetlenir.
alter table public."User Profiles" drop constraint if exists user_profiles_username_format;
alter table public."User Profiles" add constraint user_profiles_username_format
  check (username ~ '^[A-Za-z0-9_]{3,20}$') not valid;

-- Avatar ya hazır bir taştır ya da oyuncunun kendi klasöründeki bir dosyadır; dışarıya bağlantı olamaz.
alter table public."User Profiles" drop constraint if exists user_profiles_avatar_format;
alter table public."User Profiles" add constraint user_profiles_avatar_format
  check (
    "Avatar_url" is null
    or "Avatar_url" = ''
    or "Avatar_url" ~ '^piece:(PAWN|KNIGHT|BISHOP|ROOK|QUEEN|KING)$'
    or "Avatar_url" ~ ('^' || id::text || '/[0-9a-f-]{36}\.jpg$')
  ) not valid;

-- 2. Yeni profil: kayıtta seçilen ad kullanılır. Ad boş, geçersiz veya o arada alınmışsa kayıt
-- "Database error saving new user" hatasıyla düşmesin diye geçici bir ad verilir.
create or replace function public.prepare_new_profile()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  select btrim(coalesce(u.raw_user_meta_data ->> 'username', new.username)) into new.username
    from auth.users u where u.id = new.id;
  if new.username is null
    or new.username !~ '^[A-Za-z0-9_]{3,20}$'
    or exists (select 1 from public."User Profiles" p where lower(p.username) = lower(new.username))
  then
    new.username := 'oyuncu_' || substr(replace(new.id::text, '-', ''), 1, 12);
  end if;
  if new."Avatar_url" is not null then
    new."Avatar_url" := '';
  end if;
  return new;
end;
$$;

revoke execute on function public.prepare_new_profile() from public, anon, authenticated;

drop trigger if exists prepare_new_profile on public."User Profiles";
create trigger prepare_new_profile before insert on public."User Profiles"
  for each row execute function public.prepare_new_profile();

-- Kayıt tetikleyicisinden önce açılmış hesapların eksik profilleri.
insert into public."User Profiles" (id)
  select u.id from auth.users u
  where not exists (select 1 from public."User Profiles" p where p.id = u.id);

-- 3. Yetkiler. RLS satırı korur ama sütunu korumaz; bu yüzden yazılabilen sütunlar tek tek verilir.
-- Profili sunucu açar, hesabı sunucu siler: istemcinin INSERT ve DELETE yetkisi yoktur.
alter table public."User Profiles" enable row level security;
revoke all on public."User Profiles" from anon, authenticated;
grant select on public."User Profiles" to authenticated;
grant update (username, "Avatar_url") on public."User Profiles" to authenticated;
grant select, delete on public."User Profiles" to service_role;

drop policy if exists profile_read_own on public."User Profiles";
create policy profile_read_own on public."User Profiles"
  for select to authenticated using (id = (select auth.uid()));

drop policy if exists profile_update_own on public."User Profiles";
create policy profile_update_own on public."User Profiles"
  for update to authenticated using (id = (select auth.uid())) with check (id = (select auth.uid()));

-- Kısıtlayıcı politika: başka bir politika fazla geniş olsa bile kimse başkasının profilini değiştiremez.
drop policy if exists profile_update_only_own on public."User Profiles";
create policy profile_update_only_own on public."User Profiles" as restrictive
  for update to authenticated using (id = (select auth.uid())) with check (id = (select auth.uid()));

-- 4. Kayıt formundaki "bu ad alınmış mı" sorusu. Profil satırlarını açmadan yalnızca evet/hayır döner.
create or replace function public.username_available(name text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select name ~ '^[A-Za-z0-9_]{3,20}$'
    and not exists (select 1 from public."User Profiles" p where lower(p.username) = lower(name));
$$;

revoke execute on function public.username_available(text) from public;
grant execute on function public.username_available(text) to anon, authenticated;

-- 5. Avatar deposu: herkes okuyabilir, oyuncu yalnızca kendi klasörüne yazabilir.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
  values ('avatars', 'avatars', true, 1048576, array['image/jpeg'])
  on conflict (id) do update
    set public = excluded.public,
        file_size_limit = excluded.file_size_limit,
        allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists avatar_read_own on storage.objects;
create policy avatar_read_own on storage.objects for select to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

drop policy if exists avatar_insert_own on storage.objects;
create policy avatar_insert_own on storage.objects for insert to authenticated
  with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

drop policy if exists avatar_delete_own on storage.objects;
create policy avatar_delete_own on storage.objects for delete to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

commit;

notify pgrst, 'reload schema';
