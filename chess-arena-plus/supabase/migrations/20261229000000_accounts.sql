-- Hesap sistemi: "User Profiles" tablosunun kuralları, yetkileri ve avatar deposu.
--
-- Mevcut tabloda değiştirdikleri: bir benzersiz dizin, iki CHECK kısıtı, bir BEFORE INSERT tetikleyicisi ve
-- üç politika ekler; RLS'yi açar; anon ve authenticated yetkilerini daraltır; profili olmayan
-- kullanıcılara profil satırı ekler.
--
-- Dokunmadıkları: var olan satırlar, politikalar, kısıtlar ve kayıt tetikleyicisi. İçinde DROP, DELETE ve
-- satır değiştiren UPDATE yoktur.
--
-- Tek işlemdir ve bir kez çalışır. Eklenecek adlardan biri veya "avatars" deposu zaten varsa "already
-- exists" ya da "duplicate key" hatasıyla durur ve hiçbir değişiklik kalmaz; var olanın üzerine yazmaz.

begin;

-- Tablo meşgulse canlı istekleri kuyrukta bekletmek yerine vazgeç.
set local lock_timeout = '5s';

-- 1. Kullanıcı adı: 3-20 harf, rakam veya alt çizgi; büyük/küçük harf fark etmeksizin benzersiz.
create unique index user_profiles_username_key
  on public."User Profiles" (lower(username));

-- "not valid": eski satırlar şimdi denetlenmez. Ama kurala uymayan eski bir satır sonradan değiştirilirse
-- denetlenir; o oyuncu önce kullanıcı adını düzeltmelidir.
alter table public."User Profiles" add constraint user_profiles_username_format
  check (username ~ '^[A-Za-z0-9_]{3,20}$') not valid;

-- Avatar ya hazır bir taştır ya da oyuncunun kendi klasöründeki bir dosyadır; dışarıya bağlantı olamaz.
alter table public."User Profiles" add constraint user_profiles_avatar_format
  check (
    "Avatar_url" is null
    or "Avatar_url" = ''
    or "Avatar_url" ~ '^piece:(PAWN|KNIGHT|BISHOP|ROOK|QUEEN|KING)$'
    or "Avatar_url" ~ ('^' || id::text || '/[0-9a-f-]{36}\.jpg$')
  ) not valid;

-- 2. Yeni profil: kayıtta seçilen ad kullanılır. Ad boş, geçersiz veya o arada alınmışsa kayıt
-- "Database error saving new user" hatasıyla düşmesin diye geçici bir ad verilir.
create function public.prepare_new_profile()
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

create trigger prepare_new_profile before insert on public."User Profiles"
  for each row execute function public.prepare_new_profile();

-- Kayıt tetikleyicisinden önce açılmış hesapların eksik profilleri.
insert into public."User Profiles" (id)
  select u.id from auth.users u
  where not exists (select 1 from public."User Profiles" p where p.id = u.id);

-- 3. Yetkiler. RLS satırı korur ama sütunu korumaz; bu yüzden yazılabilen sütunlar tek tek verilir.
-- Profili sunucu açar, hesabı sunucu siler: istemcinin INSERT ve DELETE yetkisi yoktur.
alter table public."User Profiles" enable row level security;
revoke all on public."User Profiles" from public, anon, authenticated;
grant select on public."User Profiles" to authenticated;
grant update (username, "Avatar_url") on public."User Profiles" to authenticated;
grant select, delete on public."User Profiles" to service_role;

create policy profile_read_own on public."User Profiles"
  for select to authenticated using (id = (select auth.uid()));

create policy profile_update_own on public."User Profiles"
  for update to authenticated using (id = (select auth.uid())) with check (id = (select auth.uid()));

-- Var olan politikalar durur ve izinler birleşir. Kısıtlayıcı politika, içlerinden biri fazla geniş olsa
-- bile kimsenin başkasının profilini değiştirememesini sağlar. Okumayı kısıtlamaz.
create policy profile_update_only_own on public."User Profiles" as restrictive
  for update to authenticated using (id = (select auth.uid())) with check (id = (select auth.uid()));

-- 4. Kayıt formundaki "bu ad alınmış mı" sorusu. Profil satırlarını açmadan yalnızca evet/hayır döner.
create function public.username_available(name text)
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

-- 5. Avatar deposu: dosyayı adresini bilen herkes açabilir; listelemek, yüklemek ve silmek yalnızca kendi
-- klasöründe mümkündür.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
  values ('avatars', 'avatars', true, 1048576, array['image/jpeg']);

create policy avatar_read_own on storage.objects for select to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

create policy avatar_insert_own on storage.objects for insert to authenticated
  with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

create policy avatar_delete_own on storage.objects for delete to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = (select auth.uid())::text);

commit;

notify pgrst, 'reload schema';
